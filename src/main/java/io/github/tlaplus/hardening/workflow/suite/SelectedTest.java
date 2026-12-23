package io.github.tlaplus.hardening.workflow.suite;

import io.github.tlaplus.hardening.common.Preconditions;
import io.github.tlaplus.hardening.corpus.StoredEntry;
import java.util.Objects;
import java.util.SortedSet;

/**
 * One test of the suite.
 *
 * @param coverage the items it is a smallest witness of, never empty
 * @param entry the corpus entry it comes from
 * @param root the digest of the oldest ancestor in the corpus, the entry itself if it is no mutant
 */
record SelectedTest(TestSize size, SortedSet<CoverageItem> coverage, StoredEntry entry, String root) {
    SelectedTest {
        Objects.requireNonNull(size, "size");
        Preconditions.require(!coverage.isEmpty(), "a selected test must cover something");
        Objects.requireNonNull(entry, "entry");
        Objects.requireNonNull(root, "root");
    }
}
