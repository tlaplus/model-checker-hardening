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
 * What a test covers: an outcome of TLC together with features of the evaluated code, which are the
 * constructs that it uses (ADR 0037 §2). A test is in the suite for the items it is a smallest
 * witness of.
 */
@ArchRole(Role.MODEL)
@Key
sealed interface CoverageItem {
    /** The field that lists the features of an item; empty for an error alone. */
    String FEATURES = "features";

    /** Orders items by their description; an error comes before its combinations with features. */
    Comparator<CoverageItem> ORDER = Comparator.comparing(CoverageItem::describe);

    /** Completes the sentence "Smallest ...", differently for every item. */
    String describe();

    /** Returns the fields that represent this item in {@code test.yaml}. */
    Map<String, Object> fields();

    /** Two features of a module that TLC explored, with the verdict it reached. */
    record Pair(CorpusVerdict verdict, String first, String second) implements CoverageItem {
        public Pair {
            Objects.requireNonNull(verdict, "verdict");
            Preconditions.require(first.compareTo(second) < 0, "the features of a pair must be distinct and sorted");
        }

        @Override
        public String describe() {
            var test = verdict == CorpusVerdict.PASS ? "passing test" : "test with a counterexample";
            return test + " that combines " + first + " with " + second;
        }

        @Override
        public Map<String, Object> fields() {
            return ordered("verdict", verdict.encodedName(), FEATURES, List.of(first, second));
        }
    }

    /** A feature of a module that violates its invariant or property in an initial state. */
    record InitialViolation(String feature) implements CoverageItem {
        public InitialViolation {
            Objects.requireNonNull(feature, "feature");
        }

        @Override
        public String describe() {
            return "test with a violation in an initial state that uses " + feature;
        }

        @Override
        public Map<String, Object> fields() {
            return ordered("verdict", CorpusVerdict.COUNTEREXAMPLE.encodedName(),
                    "phase", ExplorationPhase.INIT.encodedName(), FEATURES, List.of(feature));
        }
    }

    /** An error of TLC. */
    record Failure(ErrorKind error) implements CoverageItem {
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
                    "phase", error.phase().encodedName(), FEATURES, List.of());
        }
    }

    /** An error of TLC on a module with a feature, which need not be the cause of the error. */
    record FailureWith(ErrorKind error, String feature) implements CoverageItem {
        public FailureWith {
            Objects.requireNonNull(error, "error");
            Objects.requireNonNull(feature, "feature");
        }

        @Override
        public String describe() {
            return new Failure(error).describe() + ", and that uses " + feature;
        }

        @Override
        public Map<String, Object> fields() {
            var fields = new LinkedHashMap<>(new Failure(error).fields());
            fields.put(FEATURES, List.of(feature));
            return fields;
        }
    }

    /**
     * Returns what a module covers that TLC judged as {@code tlc}: nothing if TLC crashed or
     * recorded no metrics, or if it explored no change of the data, so such a module is never
     * selected.
     */
    static Set<CoverageItem> of(StageRecord tlc, ExprCounts counts) {
        var metrics = tlc.metrics();
        var phase = metrics.flatMap(measured -> measured.phase());
        if (tlc.verdict() == CorpusVerdict.CRASH || phase.isEmpty()) {
            return Set.of();
        }
        var features = List.copyOf(counts.exprs().keySet());
        var items = new HashSet<CoverageItem>();
        if (tlc.verdict() == CorpusVerdict.FAIL) {
            tlc.failure().map(failure -> ErrorKind.of(failure, phase.get())).ifPresent(error -> {
                items.add(new Failure(error));
                features.forEach(feature -> items.add(new FailureWith(error, feature)));
            });
        } else if (phase.get() == ExplorationPhase.INIT) {
            features.forEach(feature -> items.add(new InitialViolation(feature)));
        } else if (metrics.get().count(ExplorationCount.DATA_ACTIONS).orElse(0) > 0) {
            for (var first = 0; first < features.size(); first++) {
                for (var second = first + 1; second < features.size(); second++) {
                    items.add(new Pair(tlc.verdict(), features.get(first), features.get(second)));
                }
            }
        }
        return items;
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
