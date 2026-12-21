package io.github.tlaplus.hardening.corpus;

import java.nio.file.Path;
import java.util.Objects;

/**
 * A file that {@link CorpusDirectory#removeDamagedEntries} deleted, and why.
 *
 * @param path the deleted file
 * @param reason the check the file failed, or which damaged entry it belonged to; it does not repeat
 *     the path
 */
public record DamagedEntry(Path path, String reason) {
    public DamagedEntry {
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(reason, "reason");
    }
}
