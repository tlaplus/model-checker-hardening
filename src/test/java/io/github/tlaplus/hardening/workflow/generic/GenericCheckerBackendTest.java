package io.github.tlaplus.hardening.workflow.generic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import io.github.tlaplus.hardening.checker.CheckerFailureCode;
import io.github.tlaplus.hardening.checker.ExplorationCount;
import io.github.tlaplus.hardening.checker.ExplorationPhase;
import io.github.tlaplus.hardening.config.CheckerStageConfig;
import io.github.tlaplus.hardening.config.GenericCapabilities;
import io.github.tlaplus.hardening.config.GenericCheckerConfig;
import io.github.tlaplus.hardening.config.GenericCompatibility;
import io.github.tlaplus.hardening.config.GenericErrors;
import io.github.tlaplus.hardening.corpus.CorpusStage;
import io.github.tlaplus.hardening.workflow.worker.CheckRequest;
import io.github.tlaplus.hardening.workflow.worker.MemoryScopeTest;
import io.github.tlaplus.hardening.workflow.worker.StageOutcome;
import io.github.tlaplus.hardening.workflow.worker.StandardModuleResources;
import io.github.tlaplus.hardening.workflow.worker.ToolInput;
import io.github.tlaplus.hardening.workflow.worker.ToolResult;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Runs the backend with shell scripts that stand in for a compatible checker. The scripts run without
 * a memory limit, as on hosts without a systemd user manager, except where a test needs one.
 */
class GenericCheckerBackendTest {
    private static final ToolInput INPUT = new ToolInput("---- MODULE FuzzInput ----\n====\n", CheckRequest.invariant(1));
    /** {@code max_heap_mb = 0}: no memory scope (ADR 0033 §9). */
    private static final int UNLIMITED = 0;

    @TempDir Path directory;

    @Test
    void classifiesTheExitStatus() throws Exception {
        assertEquals(StageOutcome.PASS, check("exit 0").outcome());
        assertEquals(StageOutcome.COUNTEREXAMPLE, check("exit 12").outcome());
        assertEquals(Optional.of(CheckerFailureCode.PARSE), check("exit 150").failureCode());
        var crash = check("echo boom; exit 3");
        assertEquals(StageOutcome.CRASH, crash.outcome());
        assertTrue(crash.diagnostic().contains("Stub exited with status 3"), crash.diagnostic());
        assertTrue(crash.diagnostic().contains("boom"), crash.diagnostic());
    }

    /** A pass of a TLC-compatible tool records the distinct states of its completed search (ADR 0033 §5). */
    @Test
    void recordsTheDistinctStatesOfAPass() throws Exception {
        var statistics = "echo '9 states generated, 4 distinct states found, 0 states left on queue.'";

        var pass = check(statistics + "; exit 0");
        var metrics = pass.metrics().orElseThrow();
        assertEquals(Optional.of(ExplorationPhase.COMPLETE), metrics.phase());
        assertEquals(OptionalLong.of(4), metrics.count(ExplorationCount.DISTINCT_STATES));
        assertEquals(Optional.empty(), check(statistics + "; exit 12").metrics());
        assertEquals(Optional.empty(), check("exit 0").metrics());
    }

    /** A tool that ends at once keeps its output: the capture is drained before it is read. */
    @Test
    void keepsTheOutputOfAToolThatEndsAtOnce() throws Exception {
        var worker = backend(stub("echo boom; exit 255"), 10).startWorker();
        for (var run = 0; run < 20; run++) {
            var result = worker.check(INPUT);
            assertTrue(result.diagnostic().contains("boom"), "run " + run + ": " + result.diagnostic());
        }
    }

    /** The working directory holds the module, its configuration and the bundled modules, and is removed after. */
    @Test
    void writesTheInputFilesAndRemovesTheWorkingDirectory() throws Exception {
        var result = check("""
                test -f "$1" && test -f "$2" && test -f "$(dirname "$1")/Apalache.tla" \
                  && test -f "$(dirname "$1")/Variants.tla" && grep -q 'INVARIANT Inv' "$2" || exit 1
                exit 0""");

        assertEquals(StageOutcome.PASS, result.outcome(), result.diagnostic());
        try (var left = Files.list(directory.resolve("scratch"))) {
            assertEquals(List.of(), left.toList());
        }
    }

    /** A tool without the Apalache capability gets no bundled modules (ADR 0033 §8). */
    @Test
    void writesNoBundledModulesForAToolWithoutTheApalacheCapability() throws Exception {
        var script = stub("""
                test -f "$1" && test ! -e "$(dirname "$1")/Apalache.tla" \
                  && test ! -e "$(dirname "$1")/Variants.tla" || exit 1
                exit 0""");
        var checker = new GenericCheckerConfig("Stub", GenericCompatibility.TLC, script, List.of("{module}", "{config}"),
                new GenericCapabilities(GenericErrors.EXACT, true, false));
        var backend = new GenericCheckerBackend(CorpusStage.GENERIC,
                new CheckerStageConfig(CheckerStageConfig.DEFAULT_MAXIMUM_ENTRIES, 10, UNLIMITED, 1), checker,
                directory.resolve("scratch"));

        var result = backend.startWorker().check(INPUT);

        assertEquals(StageOutcome.PASS, result.outcome(), result.diagnostic());
    }

    /**
     * A generated module instantiates library modules by name, which TLC resolves from its class
     * path, so they are copied beside it. A standard module of the distribution is left to the tool,
     * and a bundled module is never replaced.
     */
    @Test
    void copiesTheLibraryModulesBesideTheModule() throws Exception {
        var library = Files.createDirectory(directory.resolve("library"));
        Files.writeString(library.resolve("RecursionTLC.tla"), "---- MODULE RecursionTLC ----\n====\n");
        Files.writeString(library.resolve("Integers.tla"), "user override\n");
        Files.writeString(library.resolve("Apalache.tla"), "user override\n");
        var modules = GenericLibraryModules.of(List.of(library), distribution("Integers.tla"));
        var worker = backend(stub("""
                dir="$(dirname "$1")"
                test -f "$dir/RecursionTLC.tla" && test ! -e "$dir/Integers.tla" || exit 1
                grep -q 'MODULE Apalache' "$dir/Apalache.tla" || exit 1
                exit 0"""), modules).startWorker();

        for (var run = 0; run < 2; run++) {
            var result = worker.check(INPUT);
            assertEquals(StageOutcome.PASS, result.outcome(), "run " + run + ": " + result.diagnostic());
        }
    }

    /** Apalache's JSON IR is self-contained, so a tool that reads it gets no library modules. */
    @Test
    void writesNoLibraryModulesForAToolThatReadsTheIr() throws Exception {
        var library = Files.createDirectory(directory.resolve("library"));
        Files.writeString(library.resolve("RecursionTLC.tla"), "---- MODULE RecursionTLC ----\n====\n");
        var script = stub("""
                test -f "$1" && test ! -e "$(dirname "$1")/RecursionTLC.tla" || exit 1
                exit 0""");
        var checker = new GenericCheckerConfig("Stub", GenericCompatibility.TLC, script, List.of("{ir}", "{config}"));
        var backend = new GenericCheckerBackend(CorpusStage.GENERIC,
                new CheckerStageConfig(CheckerStageConfig.DEFAULT_MAXIMUM_ENTRIES, 10, UNLIMITED, 1), checker,
                new GenericCheckerBackend.Resources(directory.resolve("scratch"), 1,
                        GenericLibraryModules.of(List.of(library), distribution("Integers.tla"))));

        var result = backend.startWorker().check(INPUT);

        assertEquals(StageOutcome.PASS, result.outcome(), result.diagnostic());
    }

    /** Compared by exit status alone, an error of any status fails and a fatal signal crashes. */
    @Test
    void classifiesOnlyZeroAndNonzeroInTheNonzeroMode() throws Exception {
        var checker = new GenericCheckerConfig("Stub", GenericCompatibility.TLC, stub("exit 1"),
                List.of("{module}", "{config}"), new GenericCapabilities(GenericErrors.NONZERO, true, true));
        var backend = new GenericCheckerBackend(CorpusStage.GENERIC,
                new CheckerStageConfig(CheckerStageConfig.DEFAULT_MAXIMUM_ENTRIES, 10, UNLIMITED, 1), checker,
                directory.resolve("scratch"));

        assertEquals(StageOutcome.FAIL, backend.startWorker().check(INPUT).outcome());
    }

    /** A tool over its memory limit is killed, and the diagnostic names the limit (ADR 0033 §9). */
    @Test
    void reportsAToolOverItsMemoryLimitAsACrash() throws Exception {
        assumeTrue(MemoryScopeTest.available(directory), "no systemd user manager");
        var checker = new GenericCheckerConfig("Stub", GenericCompatibility.TLC,
                stub(MemoryScopeTest.ALLOCATE_512_MB), List.of("{module}", "{config}"));
        var backend = new GenericCheckerBackend(CorpusStage.GENERIC,
                new CheckerStageConfig(CheckerStageConfig.DEFAULT_MAXIMUM_ENTRIES, 30, 64, 1), checker,
                directory.resolve("scratch"));

        var result = backend.startWorker().check(INPUT);

        assertEquals(StageOutcome.CRASH, result.outcome(), result.diagnostic());
        assertTrue(result.diagnostic().startsWith("Stub exited with status 137: status 137 is SIGKILL, which the"
                + " memory limit of 64 MB sends"), result.diagnostic());
    }

    @Test
    void reportsATimeoutAsACrash() throws Exception {
        var result = backend(stub("echo started; sleep 30"), 1).startWorker().check(INPUT);

        assertEquals(StageOutcome.CRASH, result.outcome());
        assertTrue(result.diagnostic().startsWith("Stub timed out after PT1S"), result.diagnostic());
    }

    @Test
    void reportsAMissingExecutableAsACrash() throws Exception {
        var result = backend(directory.resolve("absent"), 10).startWorker().check(INPUT);

        assertEquals(StageOutcome.CRASH, result.outcome());
        assertTrue(result.diagnostic().contains("Stub could not be run"), result.diagnostic());
    }

    private ToolResult check(String script) throws Exception {
        return backend(stub(script), 10).startWorker().check(INPUT);
    }

    private GenericCheckerBackend backend(Path executable, int timeoutSeconds) {
        var checker = new GenericCheckerConfig("Stub", GenericCompatibility.TLC, executable,
                List.of("{module}", "{config}"));
        return new GenericCheckerBackend(CorpusStage.GENERIC,
                new CheckerStageConfig(CheckerStageConfig.DEFAULT_MAXIMUM_ENTRIES, timeoutSeconds, UNLIMITED, 1), checker,
                directory.resolve("scratch"));
    }

    private GenericCheckerBackend backend(Path executable, GenericLibraryModules modules) {
        var checker = new GenericCheckerConfig("Stub", GenericCompatibility.TLC, executable,
                List.of("{module}", "{config}"));
        return new GenericCheckerBackend(CorpusStage.GENERIC,
                new CheckerStageConfig(CheckerStageConfig.DEFAULT_MAXIMUM_ENTRIES, 10, UNLIMITED, 1), checker,
                new GenericCheckerBackend.Resources(directory.resolve("scratch"), 1, modules));
    }

    /** A JAR that holds the given standard modules, as a tool distribution does. */
    private Path distribution(String... standardModules) throws Exception {
        var jar = Files.createTempFile(directory, "distribution-", ".jar");
        try (OutputStream file = Files.newOutputStream(jar); var zip = new ZipOutputStream(file)) {
            for (var name : standardModules) {
                zip.putNextEntry(new ZipEntry(StandardModuleResources.PREFIX + name));
                zip.write("standard\n".getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return jar;
    }

    private Path stub(String body) throws Exception {
        var script = Files.writeString(Files.createTempFile(directory, "stub-", ".sh"), "#!/bin/sh\n" + body + "\n");
        assertTrue(script.toFile().setExecutable(true));
        return script;
    }
}
