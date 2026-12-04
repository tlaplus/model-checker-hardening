package io.github.tlaplus.hardening.workflow.generic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tlaplus.hardening.config.CheckerStageConfig;
import io.github.tlaplus.hardening.config.GenericCapabilities;
import io.github.tlaplus.hardening.config.GenericCheckerConfig;
import io.github.tlaplus.hardening.config.GenericCommand;
import io.github.tlaplus.hardening.config.GenericCompatibility;
import io.github.tlaplus.hardening.config.GenericParallelism;
import io.github.tlaplus.hardening.config.GenericPhases;
import io.github.tlaplus.hardening.corpus.CorpusStage;
import io.github.tlaplus.hardening.workflow.worker.CheckRequest;
import io.github.tlaplus.hardening.workflow.worker.StageOutcome;
import io.github.tlaplus.hardening.workflow.worker.ToolInput;
import io.github.tlaplus.hardening.workflow.worker.ToolResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The prepare and run phases of a generic tool (ADR 0033, revision of 2026-12-04). */
class GenericPhasesBackendTest {
    private static final int WORKERS = 4;

    @TempDir Path directory;

    /**
     * A stub whose first argument names the phase. The prepare records how many prepares are active
     * and leaves a file in {dir} and {cache}; the run needs both files and fails if another run is
     * active. A module that contains FAIL fails the prepare with TLC's evaluation error, 75, and one
     * that contains SLOW outlasts the timeout.
     */
    private GenericCheckerConfig checker(Optional<Integer> runWorkers) throws Exception {
        var active = Files.createDirectories(directory.resolve("active"));
        var executable = Files.writeString(directory.resolve("tool"), """
                #!/bin/sh
                phase=$1 dir=$2 cache=$3 log='%1$s'
                if [ "$phase" = prepare ]; then
                    grep -q SLOW "$dir/FuzzInput.tla" && sleep 5
                    grep -q FAIL "$dir/FuzzInput.tla" && { echo 'evaluation error'; exit 75; }
                    touch '%2$s'/prepare-$$
                    echo "prepares $(ls '%2$s' | grep -c prepare-)" >> "$log"
                    sleep 0.3
                    rm '%2$s'/prepare-$$
                    touch "$dir/prepared" "$cache/prepared-$$"
                    echo "$cache/prepared-$$" > "$dir/token"
                    exit 0
                fi
                test -f "$dir/prepared" && test -f "$(cat "$dir/token")" || exit 1
                mkdir '%2$s'/run 2>/dev/null || { echo collision >> "$log"; exit 1; }
                echo run >> "$log"
                sleep 0.1
                rmdir '%2$s'/run
                """.formatted(directory.resolve("log"), active));
        Files.setPosixFilePermissions(executable, PosixFilePermissions.fromString("rwxr-xr-x"));
        var phases = new GenericPhases(List.of("prepare", "{dir}", "{cache}"), List.of("run", "{dir}", "{cache}"), runWorkers);
        return new GenericCheckerConfig("Stub", GenericCompatibility.TLC,
                new GenericCommand(executable, phases, List.of(), GenericParallelism.PROCESSES, Optional.empty()),
                GenericCapabilities.FULL, List.of()).withCacheDirectory(directory.resolve("cache"));
    }

    private GenericCheckerBackend backend(GenericCheckerConfig checker, int timeoutSeconds) {
        return new GenericCheckerBackend(CorpusStage.GENERIC, new CheckerStageConfig(10, timeoutSeconds, 0, WORKERS),
                checker, directory.resolve("scratch"));
    }

    private static ToolResult check(GenericCheckerBackend backend, String module) throws Exception {
        return backend.startWorker().check(new ToolInput(module, CheckRequest.invariant(1)));
    }

    private List<String> log() throws Exception {
        var log = directory.resolve("log");
        return Files.exists(log) ? Files.readAllLines(log) : List.of();
    }

    /** Prepares overlap, runs do not, and every run sees the directory and cache slot of its prepare. */
    @Test void preparesConcurrentlyAndRunsOneAtATime() throws Exception {
        var backend = backend(checker(Optional.of(1)), 10);
        var executor = Executors.newFixedThreadPool(WORKERS);
        try {
            var futures = new ArrayList<Future<ToolResult>>();
            for (var index = 0; index < 2 * WORKERS; index++) {
                futures.add(executor.submit((Callable<ToolResult>) () -> check(backend, "MODULE")));
            }
            for (var future : futures) {
                assertEquals(StageOutcome.PASS, future.get(30, TimeUnit.SECONDS).outcome());
            }
        } finally {
            executor.shutdownNow();
        }
        var log = log();
        assertFalse(log.contains("collision"), log.toString());
        assertEquals(2 * WORKERS, log.stream().filter("run"::equals).count(), log.toString());
        assertTrue(log.stream().anyMatch(line -> line.startsWith("prepares ") && !line.equals("prepares 1")),
                "no two prepares overlapped: " + log);
    }

    /** A prepare that exits nonzero is the result, classified as a run's, and no run starts. */
    @Test void classifiesAFailedPrepareWithoutRunning() throws Exception {
        var result = check(backend(checker(Optional.of(1)), 10), "FAIL");
        assertEquals(StageOutcome.FAIL, result.outcome(), result.diagnostic());
        assertTrue(result.diagnostic().startsWith("Stub prepare exited with status 75"), result.diagnostic());
        assertTrue(log().isEmpty(), log().toString());
    }

    /** A prepare that outlasts the stage's timeout is a crash that names the phase. */
    @Test void reportsAPrepareTimeout() throws Exception {
        var result = check(backend(checker(Optional.empty()), 1), "SLOW");
        assertEquals(StageOutcome.CRASH, result.outcome(), result.diagnostic());
        assertTrue(result.diagnostic().startsWith("Stub prepare timed out after PT1S"), result.diagnostic());
        assertTrue(log().isEmpty(), log().toString());
    }
}
