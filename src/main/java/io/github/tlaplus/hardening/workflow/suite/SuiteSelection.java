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
 * Keeps the smallest candidates of every coverage item (ADR 0037 §3).
 *
 * <p>The selection is a function of the set of candidates offered: neither their order nor offering
 * one twice matters. Offering the selected tests of several selections, each with its recorded
 * coverage, gives the selection over all their candidates.
 */
@ArchRole(Role.POLICY)
@Key
final class SuiteSelection {
    private final int witnesses;
    private final Map<CoverageItem, TreeSet<TestSize>> smallest = new HashMap<>();

    /** @param witnesses how many tests to keep for each coverage item */
    SuiteSelection(int witnesses) {
        Preconditions.requirePositive(witnesses, "witnesses");
        this.witnesses = witnesses;
    }

    void offer(TestSize candidate, Set<CoverageItem> coverage) {
        for (var item : coverage) {
            var kept = smallest.computeIfAbsent(item, unused -> new TreeSet<>());
            if (kept.size() < witnesses || candidate.compareTo(kept.last()) < 0) {
                kept.add(candidate);
                if (kept.size() > witnesses) {
                    kept.pollLast();
                }
            }
        }
    }

    /** Returns the number of items that some candidate covers. */
    int items() {
        return smallest.size();
    }

    /** Returns the selected tests, smallest first, with the items each is a smallest witness of. */
    SortedMap<TestSize, SortedSet<CoverageItem>> coverage() {
        var coverage = new TreeMap<TestSize, SortedSet<CoverageItem>>();
        smallest.forEach((item, tests) -> tests.forEach(test ->
                coverage.computeIfAbsent(test, unused -> new TreeSet<>(CoverageItem.ORDER)).add(item)));
        return coverage;
    }
}
