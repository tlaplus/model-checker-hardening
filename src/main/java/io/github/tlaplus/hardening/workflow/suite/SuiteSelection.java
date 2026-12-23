package io.github.tlaplus.hardening.workflow.suite;

import io.github.tlaplus.hardening.common.ArchRole;
import io.github.tlaplus.hardening.common.Key;
import io.github.tlaplus.hardening.common.Preconditions;
import io.github.tlaplus.hardening.common.Role;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Keeps the smallest candidates of every feature (ADR 0037 §3).
 *
 * <p>The selection is a function of the set of candidates offered: neither their order nor offering
 * one twice matters. Offering the selected tests of several selections, each with its reasons as
 * features, gives the selection over all their candidates.
 */
@ArchRole(Role.POLICY)
@Key
final class SuiteSelection {
    private final int witnesses;
    private final Map<SuiteFeature, TreeSet<TestSize>> smallest = new HashMap<>();

    /** @param witnesses how many tests to keep for each feature */
    SuiteSelection(int witnesses) {
        Preconditions.requirePositive(witnesses, "witnesses");
        this.witnesses = witnesses;
    }

    void offer(TestSize candidate, Set<SuiteFeature> features) {
        for (var feature : features) {
            var kept = smallest.computeIfAbsent(feature, unused -> new TreeSet<>());
            if (kept.size() < witnesses || candidate.compareTo(kept.last()) < 0) {
                kept.add(candidate);
                if (kept.size() > witnesses) {
                    kept.pollLast();
                }
            }
        }
    }

    /** Returns the number of features that some candidate has. */
    int features() {
        return smallest.size();
    }

    /** Returns the selected tests, smallest first, with the features each is a smallest witness of. */
    SortedMap<TestSize, SortedSet<SuiteFeature>> reasons() {
        var reasons = new TreeMap<TestSize, SortedSet<SuiteFeature>>();
        smallest.forEach((feature, tests) -> tests.forEach(test ->
                reasons.computeIfAbsent(test, unused -> new TreeSet<>(SuiteFeature.ORDER)).add(feature)));
        return reasons;
    }
}
