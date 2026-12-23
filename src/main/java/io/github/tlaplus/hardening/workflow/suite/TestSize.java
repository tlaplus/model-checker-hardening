package io.github.tlaplus.hardening.workflow.suite;

import io.github.tlaplus.hardening.common.Preconditions;
import java.util.Comparator;
import java.util.Objects;

/**
 * The size of a candidate, which also identifies it: the evaluated nodes, then the input bytes,
 * then the digest of the input. The order is total, so the smallest test of a feature is unique.
 */
record TestSize(long nodes, int bytes, String digest) implements Comparable<TestSize> {
    private static final Comparator<TestSize> ORDER = Comparator.comparingLong(TestSize::nodes)
            .thenComparingInt(TestSize::bytes)
            .thenComparing(TestSize::digest);

    TestSize {
        Preconditions.requireNonnegative(nodes, "nodes");
        Preconditions.requireNonnegative(bytes, "bytes");
        Objects.requireNonNull(digest, "digest");
    }

    @Override
    public int compareTo(TestSize other) {
        return ORDER.compare(this, other);
    }
}
