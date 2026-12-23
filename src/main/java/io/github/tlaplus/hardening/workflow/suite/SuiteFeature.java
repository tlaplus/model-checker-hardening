package io.github.tlaplus.hardening.workflow.suite;

import io.github.tlaplus.hardening.checker.ExplorationCount;
import io.github.tlaplus.hardening.checker.ExplorationPhase;
import io.github.tlaplus.hardening.common.ArchRole;
import io.github.tlaplus.hardening.common.ExprCounts;
import io.github.tlaplus.hardening.common.Key;
import io.github.tlaplus.hardening.common.Preconditions;
import io.github.tlaplus.hardening.common.Role;
import io.github.tlaplus.hardening.corpus.CorpusVerdict;
import io.github.tlaplus.hardening.corpus.StageRecord;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * What a test shows: an outcome of TLC together with constructs of the evaluated code (ADR 0037
 * §2). A feature for which a test is a smallest witness is a reason to have the test in the suite.
 */
@ArchRole(Role.MODEL)
@Key
sealed interface SuiteFeature {
    /** Orders features by their description; an error comes before its combinations with constructs. */
    Comparator<SuiteFeature> ORDER = Comparator.comparing(SuiteFeature::describe);

    /** Completes the sentence "Smallest ...", differently for every feature. */
    String describe();

    /** Returns the fields that represent this feature in {@code test.yaml}. */
    Map<String, Object> fields();

    /** Two constructs in a module that TLC explored, with the verdict it reached. */
    record Pair(CorpusVerdict verdict, String first, String second) implements SuiteFeature {
        public Pair {
            Objects.requireNonNull(verdict, "verdict");
            Preconditions.require(first.compareTo(second) < 0, "the constructs of a pair must be distinct and sorted");
        }

        @Override
        public String describe() {
            var test = verdict == CorpusVerdict.PASS ? "passing test" : "test with a counterexample";
            return test + " that combines " + first + " with " + second;
        }

        @Override
        public Map<String, Object> fields() {
            return ordered("verdict", verdict.encodedName(), "pair", List.of(first, second));
        }
    }

    /** A construct in a module that violates its invariant or property in an initial state. */
    record InitialViolation(String construct) implements SuiteFeature {
        public InitialViolation {
            Objects.requireNonNull(construct, "construct");
        }

        @Override
        public String describe() {
            return "test with a violation in an initial state that uses " + construct;
        }

        @Override
        public Map<String, Object> fields() {
            return ordered("verdict", CorpusVerdict.COUNTEREXAMPLE.encodedName(),
                    "phase", ExplorationPhase.INIT.encodedName(), "construct", construct);
        }
    }

    /** An error of TLC. */
    record Failure(ErrorKind error) implements SuiteFeature {
        public Failure {
            Objects.requireNonNull(error, "error");
        }

        @Override
        public String describe() {
            return "test on which TLC reports " + error.describe();
        }

        @Override
        public Map<String, Object> fields() {
            return ordered("error", error.code().symbol(), "message", error.message(),
                    "phase", error.phase().encodedName());
        }
    }

    /** An error of TLC on a module with a construct, which need not be the cause of the error. */
    record FailureWith(ErrorKind error, String construct) implements SuiteFeature {
        public FailureWith {
            Objects.requireNonNull(error, "error");
            Objects.requireNonNull(construct, "construct");
        }

        @Override
        public String describe() {
            return new Failure(error).describe() + ", and that uses " + construct;
        }

        @Override
        public Map<String, Object> fields() {
            var fields = new LinkedHashMap<>(new Failure(error).fields());
            fields.put("construct", construct);
            return fields;
        }
    }

    /**
     * Returns the features of a module that TLC judged as {@code tlc}. It has none if TLC crashed or
     * recorded no metrics, or if it explored no change of the data, so such a module is never
     * selected.
     */
    static Set<SuiteFeature> of(StageRecord tlc, ExprCounts counts) {
        var metrics = tlc.metrics();
        var phase = metrics.flatMap(measured -> measured.phase());
        if (tlc.verdict() == CorpusVerdict.CRASH || phase.isEmpty()) {
            return Set.of();
        }
        var constructs = List.copyOf(counts.exprs().keySet());
        var features = new HashSet<SuiteFeature>();
        if (tlc.verdict() == CorpusVerdict.FAIL) {
            tlc.failure().map(failure -> ErrorKind.of(failure, phase.get())).ifPresent(error -> {
                features.add(new Failure(error));
                constructs.forEach(construct -> features.add(new FailureWith(error, construct)));
            });
        } else if (phase.get() == ExplorationPhase.INIT) {
            constructs.forEach(construct -> features.add(new InitialViolation(construct)));
        } else if (metrics.get().count(ExplorationCount.DATA_ACTIONS).orElse(0) > 0) {
            for (var first = 0; first < constructs.size(); first++) {
                for (var second = first + 1; second < constructs.size(); second++) {
                    features.add(new Pair(tlc.verdict(), constructs.get(first), constructs.get(second)));
                }
            }
        }
        return features;
    }

    /** Returns a map of alternating names and values in the given order. */
    private static Map<String, Object> ordered(Object... namesAndValues) {
        var fields = new LinkedHashMap<String, Object>();
        for (var index = 0; index < namesAndValues.length; index += 2) {
            fields.put((String) namesAndValues[index], namesAndValues[index + 1]);
        }
        return fields;
    }
}
