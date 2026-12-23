package io.github.tlaplus.hardening.workflow.suite;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.tlaplus.hardening.checker.CheckerFailure;
import io.github.tlaplus.hardening.checker.CheckerFailureCode;
import io.github.tlaplus.hardening.checker.ExplorationCount;
import io.github.tlaplus.hardening.checker.ExplorationMetrics;
import io.github.tlaplus.hardening.checker.ExplorationPhase;
import io.github.tlaplus.hardening.common.ExprCounts;
import io.github.tlaplus.hardening.corpus.CorpusVerdict;
import io.github.tlaplus.hardening.corpus.StageRecord;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

class SuiteFeatureTest {
    private static final Instant TIME = Instant.parse("2026-12-23T10:00:00Z");
    private static final ExprCounts COUNTS =
            new ExprCounts(9, new TreeMap<>(Map.of("C", 1L, "A", 2L, "B", 1L)), new TreeMap<>());

    @Test
    void anExploredModuleShowsItsPairsUnderItsVerdict() {
        for (var verdict : List.of(CorpusVerdict.PASS, CorpusVerdict.COUNTEREXAMPLE)) {
            assertEquals(
                    Set.of(new SuiteFeature.Pair(verdict, "A", "B"), new SuiteFeature.Pair(verdict, "A", "C"),
                            new SuiteFeature.Pair(verdict, "B", "C")),
                    SuiteFeature.of(record(verdict, ExplorationPhase.EXPLORE, 1), COUNTS));
        }
    }

    @Test
    void aModuleWhoseDataNeverChangesShowsNothing() {
        assertEquals(Set.of(), SuiteFeature.of(record(CorpusVerdict.PASS, ExplorationPhase.COMPLETE, 0), COUNTS));
        assertEquals(Set.of(),
                SuiteFeature.of(record(CorpusVerdict.COUNTEREXAMPLE, ExplorationPhase.EXPLORE, 0), COUNTS));
    }

    @Test
    void aViolationInAnInitialStateShowsEachConstruct() {
        assertEquals(
                Set.of(new SuiteFeature.InitialViolation("A"), new SuiteFeature.InitialViolation("B"),
                        new SuiteFeature.InitialViolation("C")),
                SuiteFeature.of(record(CorpusVerdict.COUNTEREXAMPLE, ExplorationPhase.INIT, 0), COUNTS));
    }

    @Test
    void anErrorShowsItselfAndEachConstruct() {
        var error = new ErrorKind(CheckerFailureCode.SPEC_EVAL, "Attempted to access index N of tuple",
                ExplorationPhase.EXPLORE);

        assertEquals(
                Set.of(new SuiteFeature.Failure(error), new SuiteFeature.FailureWith(error, "A"),
                        new SuiteFeature.FailureWith(error, "B"), new SuiteFeature.FailureWith(error, "C")),
                SuiteFeature.of(failure("Attempted to access index 12 of tuple"), COUNTS));
    }

    @Test
    void aCrashOrARecordWithoutMetricsShowsNothing() {
        assertEquals(Set.of(), SuiteFeature.of(new StageRecord(CorpusVerdict.CRASH, TIME, TIME), COUNTS));
        assertEquals(Set.of(), SuiteFeature.of(new StageRecord(CorpusVerdict.PASS, TIME, TIME), COUNTS));
    }

    /** Only what the generators choose is abstracted; TLA+'s own names tell errors apart. */
    @Test
    void abstractsNumbersAndGeneratedNames() {
        assertEquals("the identifier x is undefined", message("the identifier var12 is undefined"));
        assertEquals("the identifier x is undefined", message("the identifier step is undefined"));
        assertEquals("compare the set {N, N}", message("compare the set {-1, 25}:"));
        assertEquals("N^N is undefined", message("0^0 is undefined."));
        assertEquals("a variable contains Nat", message("a variable contains Nat"));
        assertEquals("a value of the", message("a value of the…"));
    }

    /** The first reason of a test is the plainest one: an error precedes its combinations. */
    @Test
    void anErrorPrecedesItsCombinationsWithConstructs() {
        var error = ErrorKind.of(new CheckerFailure(CheckerFailureCode.PARSE), ExplorationPhase.INIT);

        assertEquals(-1, Integer.signum(SuiteFeature.ORDER.compare(
                new SuiteFeature.Failure(error), new SuiteFeature.FailureWith(error, "A"))));
        assertEquals("test on which TLC reports an error of kind parse before the first step",
                new SuiteFeature.Failure(error).describe());
    }

    private static String message(String detail) {
        return ErrorKind.of(new CheckerFailure(CheckerFailureCode.SPEC_EVAL, Optional.of(detail)),
                ExplorationPhase.INIT).message();
    }

    private static StageRecord failure(String detail) {
        return new StageRecord(CorpusVerdict.FAIL, TIME, TIME,
                Optional.of(new CheckerFailure(CheckerFailureCode.SPEC_EVAL, Optional.of(detail))),
                Optional.of(ExplorationMetrics.builder().phase(ExplorationPhase.EXPLORE).build()));
    }

    private static StageRecord record(CorpusVerdict verdict, ExplorationPhase phase, long dataActions) {
        return new StageRecord(verdict, TIME, TIME, Optional.empty(), Optional.of(ExplorationMetrics.builder()
                .phase(phase).count(ExplorationCount.DATA_ACTIONS, dataActions).build()));
    }
}
