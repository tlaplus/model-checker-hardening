package io.github.tlaplus.hardening.workflow.suite;

import io.github.tlaplus.hardening.common.Preconditions;
import io.github.tlaplus.hardening.corpus.StoredEntry;
import java.util.Objects;
import java.util.SortedSet;

/**
 * One test of the suite.
 *
 * @param reasons the features it is a smallest witness of, never empty
 * @param entry the corpus entry it comes from
 * @param root the digest of the oldest ancestor in the corpus, the entry itself if it is no mutant
 */
record SelectedTest(TestSize size, SortedSet<SuiteFeature> reasons, StoredEntry entry, String root) {
    SelectedTest {
        Objects.requireNonNull(size, "size");
        Preconditions.require(!reasons.isEmpty(), "a selected test must have a reason");
        Objects.requireNonNull(entry, "entry");
        Objects.requireNonNull(root, "root");
    }
}
