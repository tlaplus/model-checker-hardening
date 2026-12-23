package io.github.tlaplus.hardening.workflow.suite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tlaplus.hardening.corpus.CorpusVerdict;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;
import org.junit.jupiter.api.Test;

class SuiteSelectionTest {
    private static final CoverageItem A = new CoverageItem.InitialViolation("A");
    private static final CoverageItem B = new CoverageItem.InitialViolation("B");

    @Test
    void keepsTheSmallestTestOfEachItemWithItsCoverage() {
        var small = new TestSize(1, 9, "a");
        var large = new TestSize(5, 1, "b");
        var redundant = new TestSize(7, 1, "c");

        var coverage = select(1, Map.of(large, Set.of(A, B), small, Set.of(A), redundant, Set.of(A, B)));

        assertEquals(Map.of(small, Set.of(A), large, Set.of(B)), coverage);
        assertEquals(List.of(small, large), List.copyOf(coverage.keySet()));
    }

    @Test
    void ordersByNodesThenBytesThenDigest() {
        var ordered = List.of(new TestSize(1, 9, "z"), new TestSize(2, 1, "z"), new TestSize(2, 2, "a"),
                new TestSize(2, 2, "b"));
        var shuffled = new ArrayList<>(ordered);
        Collections.reverse(shuffled);
        Collections.sort(shuffled);

        assertEquals(ordered, shuffled);
    }

    @Test
    void aCandidateThatCoversNothingIsNeverSelected() {
        assertTrue(select(3, Map.of(new TestSize(1, 1, "a"), Set.of())).isEmpty());
    }

    /** ADR 0037 §3: the suite is a function of the set of candidates. */
    @Test
    void ignoresTheOrderAndRepetitionOfCandidates() {
        for (var witnesses = 1; witnesses <= 3; witnesses++) {
            var candidates = randomCandidates(17);
            var expected = select(witnesses, candidates);
            var entries = new ArrayList<>(candidates.entrySet());
            entries.addAll(candidates.entrySet());
            Collections.shuffle(entries, new Random(5));
            var selection = new SuiteSelection(witnesses);
            entries.forEach(entry -> selection.offer(entry.getKey(), entry.getValue()));

            assertEquals(expected, selection.coverage());
        }
    }

    /** ADR 0037 §3: suites merge exactly from their recorded coverage. */
    @Test
    void selectingFromTwoSuitesGivesTheSuiteOfAllCandidates() {
        for (var witnesses = 1; witnesses <= 3; witnesses++) {
            var left = randomCandidates(1);
            var right = randomCandidates(2);
            var all = new LinkedHashMap<>(left);
            all.putAll(right);
            var merged = new SuiteSelection(witnesses);
            select(witnesses, left).forEach(merged::offer);
            select(witnesses, right).forEach(merged::offer);

            assertEquals(select(witnesses, all), merged.coverage());
        }
    }

    private static SortedMap<TestSize, SortedSet<CoverageItem>> select(
            int witnesses, Map<TestSize, Set<CoverageItem>> candidates) {
        var selection = new SuiteSelection(witnesses);
        candidates.forEach(selection::offer);
        return selection.coverage();
    }

    private static Map<TestSize, Set<CoverageItem>> randomCandidates(int seed) {
        var random = new Random(seed);
        var candidates = new LinkedHashMap<TestSize, Set<CoverageItem>>();
        for (var index = 0; index < 200; index++) {
            var items = new HashSet<CoverageItem>();
            for (var count = random.nextInt(6); count > 0; count--) {
                items.add(new CoverageItem.Pair(
                        CorpusVerdict.PASS, "A" + random.nextInt(6), "B" + random.nextInt(6)));
            }
            candidates.put(new TestSize(random.nextInt(20), random.nextInt(3), seed + "-" + index), items);
        }
        return candidates;
    }
}
