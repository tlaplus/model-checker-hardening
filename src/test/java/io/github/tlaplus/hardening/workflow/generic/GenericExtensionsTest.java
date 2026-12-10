package io.github.tlaplus.hardening.workflow.generic;

import static org.junit.jupiter.api.Assertions.*;

import io.github.tlaplus.hardening.config.ConfigException;
import io.github.tlaplus.hardening.config.FuzzTlaConfig;
import io.github.tlaplus.hardening.config.GenericCapabilities;
import io.github.tlaplus.hardening.config.GenericCheckerConfig;
import io.github.tlaplus.hardening.config.GenericCommand;
import io.github.tlaplus.hardening.config.GenericCompatibility;
import io.github.tlaplus.hardening.config.GenericErrors;
import io.github.tlaplus.hardening.config.GenericParallelism;
import io.github.tlaplus.hardening.config.GenericPlaceholder;
import io.github.tlaplus.hardening.config.CheckerStageConfig;
import io.github.tlaplus.hardening.config.TomlConfig;
import io.github.tlaplus.hardening.config.ToolsConfig;
import io.github.tlaplus.hardening.corpus.CorpusStage;
import io.github.tlaplus.hardening.gen.ExpressionCategory;
import io.github.tlaplus.hardening.workflow.WorkflowException;
import io.github.tlaplus.hardening.workflow.library.LibraryInstall;
import io.github.tlaplus.hardening.workflow.worker.CheckKind;
import io.github.tlaplus.hardening.workflow.worker.CheckRequest;
import io.github.tlaplus.hardening.workflow.worker.StageOutcome;
import io.github.tlaplus.hardening.workflow.worker.ToolInput;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GenericExtensionsTest {
    @TempDir Path directory;

    private GenericCheckerConfig checker(GenericParallelism parallelism, boolean properties) throws Exception {
        var executable = Files.writeString(directory.resolve("tool"), """
                #!/bin/sh
                test "$1" = 4 || exit 1
                grep -q '^CHECK_DEADLOCK FALSE$' "$2" || exit 1
                exec "$(dirname "$0")/helper"
                """);
        Files.setPosixFilePermissions(executable, PosixFilePermissions.fromString("rwxr-xr-x"));
        var helper = Files.writeString(directory.resolve("helper"), "#!/bin/sh\necho '5 states generated, 4 distinct states found, 0 states left on queue.'\n");
        Files.setPosixFilePermissions(helper, PosixFilePermissions.fromString("rwxr-xr-x"));
        return new GenericCheckerConfig("Stub", GenericCompatibility.TLC,
                new GenericCommand(executable, List.of("{workers}", "{config}"), List.of(helper), parallelism),
                new GenericCapabilities(GenericErrors.EXACT, true, false, properties), List.of("CHECK_DEADLOCK FALSE"));
    }

    private GenericCheckerBackend backend(GenericCheckerConfig checker) {
        return new GenericCheckerBackend(CorpusStage.GENERIC, new CheckerStageConfig(10, 10, 0, 4),
                checker, new GenericCheckerBackend.Resources(directory.resolve("scratch"), 12, GenericLibraryModules.none()));
    }

    @Test void installsPortableCompanionsAndAccountsForThreads() throws Exception {
        var checker = checker(GenericParallelism.THREADS, true);
        var config = FuzzTlaConfig.defaults().withTools(ToolsConfig.none().withGeneric(checker));
        var plan = LibraryInstall.plan(config);
        var corpus = Files.createDirectory(directory.resolve("corpus"));
        LibraryInstall.copy(plan, corpus);
        Files.delete(checker.executable());
        Files.delete(checker.command().files().getFirst());
        var installed = plan.config().tools().generic().orElseThrow().mapPaths(corpus::resolve);
        var backend = backend(installed);
        assertEquals(3, backend.workerCount());
        assertEquals(4, backend.cpuPermits());
        assertTrue(Files.isExecutable(installed.command().files().getFirst()));
        assertEquals(StageOutcome.PASS, backend.startWorker().check(
                new ToolInput("---- MODULE FuzzInput ----\n====", CheckRequest.invariant(3))).outcome());
        var processes = backend(checker(GenericParallelism.PROCESSES, true));
        assertEquals(4, processes.workerCount());
        assertEquals(1, processes.cpuPermits());
        assertEquals("1", new GenericInvocation(directory, CheckRequest.invariant(1), processes.cpuPermits())
                .values().get(GenericPlaceholder.WORKERS));
    }

    @Test void roundTripsExtensionsAndRestrictsSafetyInputs() throws Exception {
        var checker = checker(GenericParallelism.THREADS, false);
        var defaults = FuzzTlaConfig.defaults();
        var text = TomlConfig.render(defaults.withTools(ToolsConfig.none().withGeneric(checker)))
                .replace("checkers = [\"tlc\", \"apalache\"]", "checkers = [\"tlc\", \"generic\"]");
        var file = Files.writeString(directory.resolve("config.toml"), text);
        var read = TomlConfig.read(file);
        assertEquals(checker, read.tools().generic().orElseThrow());
        assertTrue(read.generator().ignoredCategories().containsAll(List.of(ExpressionCategory.TEMPORAL, ExpressionCategory.FAIRNESS)));
        assertEquals(0, read.generator().modules().maximumFairnessConditions());
        assertFalse(read.generator().graphs().properties());
        assertThrows(WorkflowException.class, () -> backend(checker).startWorker().check(
                new ToolInput("", new CheckRequest(1, CheckKind.INVARIANT_AND_PROPERTY))));
        assertThrows(WorkflowException.class, () -> backend(checker).startWorker().check(
                new ToolInput("", new CheckRequest(1, CheckKind.RELATION))));
        Files.writeString(file, text.replace("technique = \"pbt\"", "technique = \"mt\""));
        assertThrows(ConfigException.class, () -> TomlConfig.read(file));
    }

    @Test void appendsConfigurationToEveryPropertyRun() throws Exception {
        var checker = checker(GenericParallelism.THREADS, true);
        var log = directory.resolve("runs");
        Files.writeString(checker.executable(), "#!/bin/sh\ngrep -q '^CHECK_DEADLOCK FALSE$' \"$2\" || exit 1\n"
                + "cat \"$2\" >> '" + log + "'\n");
        var result = backend(checker).startWorker().check(new ToolInput("", new CheckRequest(1, CheckKind.RELATION_AND_PROPERTIES)));
        assertEquals(StageOutcome.PASS, result.outcome());
        var configurations = Files.readString(log);
        assertEquals(3, configurations.lines().filter(line -> line.equals("CHECK_DEADLOCK FALSE")).count());
        assertTrue(configurations.contains("PROPERTY PropC"));
    }

    /** Concurrent invocations get their own {cache} slot; a later one reuses the lowest. */
    @Test void givesConcurrentInvocationsDistinctPersistentCaches() throws Exception {
        var log = directory.resolve("caches");
        Files.createFile(log);
        // Each run records its cache directory and waits for the other, so the two overlap.
        var executable = Files.writeString(directory.resolve("cached"), """
                #!/bin/sh
                test -d "$1" || exit 1
                echo "$1" >> '%s'
                i=0
                while [ "$(wc -l < '%s')" -lt 2 ] && [ $i -lt 100 ]; do sleep 0.05; i=$((i+1)); done
                """.formatted(log, log));
        Files.setPosixFilePermissions(executable, PosixFilePermissions.fromString("rwxr-xr-x"));
        var root = directory.resolve("cache-root");
        var checker = new GenericCheckerConfig("Stub", GenericCompatibility.TLC,
                new GenericCommand(executable, List.of("{cache}"), List.of(), GenericParallelism.PROCESSES),
                GenericCapabilities.FULL, List.of()).withCacheDirectory(root);
        var backend = backend(checker);
        var input = new ToolInput("", CheckRequest.invariant(1));
        var first = CompletableFuture.supplyAsync(() -> check(backend, input));
        var second = CompletableFuture.supplyAsync(() -> check(backend, input));
        assertEquals(StageOutcome.PASS, first.get(10, TimeUnit.SECONDS));
        assertEquals(StageOutcome.PASS, second.get(10, TimeUnit.SECONDS));
        assertEquals(List.of(root.resolve("slot-0").toString(), root.resolve("slot-1").toString()),
                Files.readAllLines(log).stream().sorted().toList());
        assertEquals(StageOutcome.PASS, backend.startWorker().check(input).outcome());
        assertEquals(root.resolve("slot-0").toString(), Files.readAllLines(log).getLast());
    }

    private static StageOutcome check(GenericCheckerBackend backend, ToolInput input) {
        try {
            return backend.startWorker().check(input).outcome();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    @Test void roundTripsCacheDirectoryRelativeToTheConfiguration() throws Exception {
        var checker = checker(GenericParallelism.THREADS, true);
        var text = TomlConfig.render(FuzzTlaConfig.defaults().withTools(ToolsConfig.none().withGeneric(checker)))
                .replace("checkers = [\"tlc\", \"apalache\"]", "checkers = [\"tlc\", \"generic\"]");
        var file = directory.resolve("config.toml");
        Files.writeString(file, text.replace("# cache_dir = \".cache\"", "cache_dir = \".cache\""));
        assertEquals(checker.withCacheDirectory(directory.resolve(".cache")), TomlConfig.read(file).tools().generic().orElseThrow());
        var absolute = checker.withCacheDirectory(directory.resolve("elsewhere"));
        Files.writeString(file, TomlConfig.render(FuzzTlaConfig.defaults().withTools(ToolsConfig.none().withGeneric(absolute)))
                .replace("checkers = [\"tlc\", \"apalache\"]", "checkers = [\"tlc\", \"generic\"]"));
        assertEquals(absolute, TomlConfig.read(file).tools().generic().orElseThrow());
        // init installs the executable and companions; the cache root is not installed.
        assertEquals(absolute.command().cacheDirectory(), absolute.mapPaths(path -> Path.of("tools")).command().cacheDirectory());
    }

    @Test void rejectsBadCompanionsAndConfigLines() throws Exception {
        var checker = checker(GenericParallelism.THREADS, true);
        var jarNamed = Files.writeString(directory.resolve("apalache.jar"), "");
        for (var files : List.of(List.of(directory.resolve("missing")), List.of(directory), List.of(jarNamed),
                List.of(checker.executable()), List.of(checker.command().files().getFirst(), checker.command().files().getFirst()))) {
            var invalid = new GenericCheckerConfig(checker.name(), checker.compatibility(),
                    new GenericCommand(checker.executable(), checker.arguments(), files, GenericParallelism.THREADS),
                    checker.capabilities(), checker.configLines());
            assertThrows(WorkflowException.class, () -> LibraryInstall.plan(
                    FuzzTlaConfig.defaults().withTools(ToolsConfig.none().withGeneric(invalid))));
        }
        for (var line : List.of("", " ", "CHECK_DEADLOCK FALSE\nPROPERTY X", "X\rY")) {
            assertThrows(IllegalArgumentException.class, () -> new GenericCheckerConfig(checker.name(),
                    checker.compatibility(), checker.command(), checker.capabilities(), List.of(line)));
        }
    }
}
