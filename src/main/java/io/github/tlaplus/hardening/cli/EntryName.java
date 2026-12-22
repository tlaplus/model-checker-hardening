package io.github.tlaplus.hardening.cli;

import java.nio.file.Path;

/** Names derived from the file of a corpus entry. */
final class EntryName {
    private static final String EXTENSION = ".cbor";

    private EntryName() {}

    /** Returns the file name of {@code entry} without the extension of corpus entries. */
    static String stem(Path entry) {
        var name = entry.getFileName().toString();
        return name.endsWith(EXTENSION) ? name.substring(0, name.length() - EXTENSION.length()) : name;
    }
}
