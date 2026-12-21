package io.github.tlaplus.hardening.corpus;

import static io.github.tlaplus.hardening.corpus.CorpusLayout.NO_FOLLOW_LINKS;

import io.github.tlaplus.hardening.common.Diagnostics;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;

/**
 * Deletes the corpus entries that cannot be read back, as a power loss can leave them, so that
 * startup recovery can run again.
 *
 * <p>An entry is damaged when it fails the file-level check of {@link CorpusEntries#damaged}. The
 * sweep deletes the whole logical entry: every file named by its digest in any entry directory, the
 * crash sidecars included. {@link InventoryScan} requires an entry in every checker branch the
 * corpus runs, and a crash sidecar beside its entry, so deleting only the damaged file would make
 * startup fail on the copies left behind. Only regular files are deleted; anything else stays for {@link
 * InventoryScan} to report.
 *
 * <p>This is the only recovery step that discards entries. It runs only on request and lists
 * everything it deletes.
 */
final class DamagedEntrySweep {
    private static final String COPY_REASON = "copy of a damaged entry";
    private static final String CRASH_REPORT_REASON = "crash report of a damaged entry";

    private final CorpusLayout layout;
    private final CorpusEntries entries;

    DamagedEntrySweep(CorpusLayout layout, CorpusEntries entries) {
        this.layout = Objects.requireNonNull(layout, "layout");
        this.entries = Objects.requireNonNull(entries, "entries");
    }

    /** Deletes every damaged entry with its copies and sidecars, and returns what it deleted. */
    List<DamagedEntry> sweep() throws IOException, CorpusException {
        var locations = entryLocations();
        var reasons = new HashMap<Path, String>();
        var digests = new TreeSet<String>();
        for (var location : locations) {
            var paths = entries.entryPathsAndReports(
                    layout.resolve(location), new HashSet<>(), location.relativePath().toString());
            for (var damage : entries.damaged(paths)) {
                reasons.put(damage.path(), reason(damage));
                digests.add(CorpusLayout.entryDigest(damage.path()));
            }
        }
        var removed = new ArrayList<DamagedEntry>();
        for (var location : locations) {
            var directory = layout.resolve(location);
            for (var digest : digests) {
                remove(directory.resolve(CorpusLayout.entryNameForDigest(digest)), reasons,
                        COPY_REASON, removed);
                remove(directory.resolve(CorpusLayout.crashReportNameForDigest(digest)), reasons,
                        CRASH_REPORT_REASON, removed);
            }
        }
        return removed;
    }

    private static void remove(
            Path path, Map<Path, String> reasons, String otherwise, List<DamagedEntry> removed)
            throws IOException {
        if (Files.isRegularFile(path, NO_FOLLOW_LINKS)) {
            Files.delete(path);
            removed.add(new DamagedEntry(path, reasons.getOrDefault(path, otherwise)));
        }
    }

    /**
     * States the failed check without the path: every diagnostic of the file-level check names the
     * entry as {@code ": " + path}, and {@link DamagedEntry} carries the path already.
     */
    private static String reason(CorpusEntries.Damage damage) {
        return Diagnostics.message(damage.failure()).replace(": " + damage.path(), "");
    }

    /** The directories that store entries and exist; an optional one may not exist yet. */
    private List<CorpusPath> entryLocations() {
        var result = new ArrayList<CorpusPath>();
        for (var location : CorpusPath.values()) {
            if (location.storesEntries()
                    && Files.isDirectory(layout.resolve(location), NO_FOLLOW_LINKS)) {
                result.add(location);
            }
        }
        return result;
    }
}
