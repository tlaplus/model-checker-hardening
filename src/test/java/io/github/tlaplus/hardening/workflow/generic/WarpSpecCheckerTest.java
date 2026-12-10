package io.github.tlaplus.hardening.workflow.generic;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import io.github.tlaplus.hardening.checker.ExplorationCount;
import io.github.tlaplus.hardening.config.CheckerStageConfig;
import io.github.tlaplus.hardening.config.TomlConfig;
import io.github.tlaplus.hardening.corpus.CorpusStage;
import io.github.tlaplus.hardening.workflow.worker.CheckKind;
import io.github.tlaplus.hardening.workflow.worker.CheckRequest;
import io.github.tlaplus.hardening.workflow.worker.StageOutcome;
import io.github.tlaplus.hardening.workflow.worker.ToolInput;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.OptionalLong;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WarpSpecCheckerTest {
    private static final String MODULE = """
            ---- MODULE FuzzInput ----
            EXTENDS Integers
            VARIABLE x
            Init == x = 0
            Next == x < 3 /\\ x' = x + 1
            Spec == Init /\\ [][Next]_x %s
            Inv == x < %d
            Prop == <>(x = 3)
            ====
            """;

    @TempDir Path directory;

    @Test void cpuVerdictsAndFairness() throws Exception { check(false); }
    @Test void gpuSafetyVerdicts() throws Exception {
        assumeTrue(Boolean.getBoolean("warpspec.gpu"), "enable with -Dwarpspec.gpu=true on an NVIDIA host");
        check(true);
    }

    private void check(boolean gpu) throws Exception {
        var checker = TomlConfig.readGeneric(Path.of("generic", gpu ? "warpspec-gpu.toml" : "warpspec.toml"));
        assumeTrue(Files.isExecutable(checker.executable()), "make warpspec-build has not staged WarpSpec");
        for (int workers : gpu ? new int[]{1} : new int[]{1, 2}) {
            // Cold runner compilation is included in the timeout; no systemd dependency in tests.
            var backend = new GenericCheckerBackend(CorpusStage.GENERIC,
                    new CheckerStageConfig(10, 300, 0, workers), checker,
                    new GenericCheckerBackend.Resources(directory, 2, GenericLibraryModules.none()));
            var pass = backend.startWorker().check(input("", 5, CheckKind.INVARIANT));
            assertEquals(StageOutcome.PASS, pass.outcome(), pass.diagnostic());
            assertEquals(OptionalLong.of(4), pass.metrics().orElseThrow().count(ExplorationCount.DISTINCT_STATES));
            var fail = backend.startWorker().check(input("", 2, CheckKind.INVARIANT));
            assertEquals(StageOutcome.COUNTEREXAMPLE, fail.outcome(), fail.diagnostic());
            if (!gpu) {
                for (var fairness : new String[]{"/\\ WF_x(Next)", "/\\ SF_x(Next)"}) {
                    var fair = backend.startWorker().check(input(fairness, 5, CheckKind.INVARIANT_AND_PROPERTY));
                    assertEquals(StageOutcome.PASS, fair.outcome(), fair.diagnostic());
                }
                var unfair = backend.startWorker().check(input("", 5, CheckKind.INVARIANT_AND_PROPERTY));
                assertEquals(StageOutcome.COUNTEREXAMPLE, unfair.outcome(), unfair.diagnostic());
            }
        }
    }

    private static ToolInput input(String fairness, int bound, CheckKind kind) {
        return new ToolInput(MODULE.formatted(fairness, bound), new CheckRequest(3, kind));
    }
}
