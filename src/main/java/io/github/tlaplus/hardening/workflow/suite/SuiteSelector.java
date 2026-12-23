package io.github.tlaplus.hardening.workflow.suite;

import io.github.tlaplus.hardening.common.OrderedParallel;
import io.github.tlaplus.hardening.corpus.CorpusEnvelope;
import io.github.tlaplus.hardening.corpus.CorpusEnvelopeCodec;
import io.github.tlaplus.hardening.corpus.CorpusException;
import io.github.tlaplus.hardening.corpus.CorpusStage;
import io.github.tlaplus.hardening.corpus.CorpusVerdict;
import io.github.tlaplus.hardening.corpus.InputAnalysis;
import io.github.tlaplus.hardening.corpus.StageRecord;
import io.github.tlaplus.hardening.corpus.StoredEntry;
import io.github.tlaplus.hardening.gen.InputKind;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Selects the tests of a suite from corpus entries. A candidate is a module that TLC judged without
 * a crash, whatever another checker answered and whichever directory holds it (ADR 0037 §1).
 */
final class SuiteSelector {
    /**
     * What a selection found.
     *
     * @param tests the selected tests, smallest first
     * @param candidates the distinct entries they were selected from
     * @param coverageItems the items that some candidate covers
     * @param skipped the entries that could not be read or replayed
     */
    record Result(List<SelectedTest> tests, int candidates, int coverageItems, int skipped) {
        Result {
            tests = List.copyOf(tests);
        }
    }

    private final InputAnalysis analysis;
    private final int threads;

    /** @param threads the threads that replay entries concurrently */
    SuiteSelector(InputAnalysis analysis, int threads) {
        this.analysis = Objects.requireNonNull(analysis, "analysis");
        this.threads = threads;
    }

    /**
     * Selects from {@code entries}.
     *
     * @throws java.util.concurrent.CancellationException if the calling thread is interrupted
     */
    Result select(List<StoredEntry> entries, int witnesses) {
        var selection = new SuiteSelection(witnesses);
        var sources = new HashMap<String, StoredEntry>();
        var parents = new HashMap<String, String>();
        var skipped = 0;
        try (var examined = OrderedParallel.map(entries, threads, this::examine)) {
            while (examined.hasNext()) {
                switch (examined.next()) {
                    case Candidate candidate -> {
                        sources.putIfAbsent(candidate.size().digest(), candidate.entry());
                        candidate.parent().ifPresent(parent -> parents.put(candidate.size().digest(), parent));
                        selection.offer(candidate.size(), candidate.coverage());
                    }
                    case Other.UNREADABLE -> skipped++;
                    case Other.NO_CANDIDATE -> { }
                }
            }
        }
        var tests = new ArrayList<SelectedTest>();
        selection.coverage().forEach((size, coverage) -> tests.add(new SelectedTest(
                size, coverage, sources.get(size.digest()), root(size.digest(), parents))));
        return new Result(tests, sources.size(), selection.items(), skipped);
    }

    /** Follows the parents of a mutant as far as the corpus records them. */
    private static String root(String digest, Map<String, String> parents) {
        var root = digest;
        while (parents.containsKey(root)) {
            root = parents.get(root);
        }
        return root;
    }

    /** What reading one entry gives. */
    private sealed interface Examined {}

    private record Candidate(StoredEntry entry, TestSize size, Set<CoverageItem> coverage, Optional<String> parent)
            implements Examined {}

    private enum Other implements Examined { NO_CANDIDATE, UNREADABLE }

    private Examined examine(StoredEntry entry) {
        try {
            var envelope = CorpusEnvelopeCodec.decodeEnvelope(entry.read());
            var tlc = verdict(envelope);
            if (envelope.corpusInput().kind() != InputKind.MODULE || tlc.isEmpty()) {
                return Other.NO_CANDIDATE;
            }
            var counts = analysis.analyze(envelope.corpusInput()).counts();
            return new Candidate(entry,
                    new TestSize(counts.nodes(), envelope.corpusInput().input().length, entry.digest()),
                    CoverageItem.of(tlc.get(), counts),
                    envelope.generation().flatMap(metadata -> metadata.mutation()).map(mutation -> mutation.parent()));
        } catch (IOException | CorpusException | RuntimeException | StackOverflowError failure) {
            return Other.UNREADABLE;
        }
    }

    /** Returns what TLC recorded, if it reached a verdict. */
    static Optional<StageRecord> verdict(CorpusEnvelope envelope) {
        return envelope.stage(CorpusStage.TLC).map(metadata -> metadata.record())
                .filter(record -> record.verdict() != CorpusVerdict.CRASH);
    }
}
