package io.github.tlaplus.hardening.workflow.generic;

import io.github.tlaplus.hardening.common.ArchRole;
import io.github.tlaplus.hardening.common.Role;
import io.github.tlaplus.hardening.config.GenericCheckerConfig;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.BitSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * The persistent directories that {@code {cache}} names: {@code <root>/slot-<k>}, each used by one
 * invocation at a time and kept between invocations and runs. A tool that serializes its builds
 * on a lock in its cache, as WarpSpec does on {@code build.lock}, thus builds for concurrent
 * invocations in parallel, and each slot warms once.
 *
 * <p>An invocation takes the lowest free slot, so a stage uses as many slots as invocations ever
 * ran at once. Two runs on one host share the slots of one root; the tool's own locking keeps that
 * correct.
 */
@ArchRole(Role.STORE)
final class GenericCacheSlots {
    private static final String SLOT_PREFIX = "slot-";

    private final Path root;
    private final BitSet taken = new BitSet();

    GenericCacheSlots(Path root) {
        this.root = Objects.requireNonNull(root, "root");
    }

    /** The slots of {@code checker}: under its {@code cache_dir}, or else under the user's cache directory. */
    static GenericCacheSlots of(GenericCheckerConfig checker) {
        return new GenericCacheSlots(checker.command().cacheDirectory()
                .orElseGet(() -> defaultRoot(checker.name(), System.getenv(), Path.of(System.getProperty("user.home")))));
    }

    /**
     * Returns {@code $XDG_CACHE_HOME/fuzztla/<slug>}, or {@code <home>/.cache/fuzztla/<slug>} when the
     * variable is unset or empty, where the slug is the checker's name in lowercase with every run of
     * other characters than letters and digits replaced by one hyphen.
     */
    static Path defaultRoot(String name, Map<String, String> environment, Path home) {
        var xdg = environment.getOrDefault("XDG_CACHE_HOME", "");
        var base = xdg.isEmpty() ? home.resolve(".cache") : Path.of(xdg);
        return base.resolve("fuzztla").resolve(slug(name));
    }

    static String slug(String name) {
        var slug = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        return slug.isEmpty() ? "generic" : slug;
    }

    Path root() {
        return root;
    }

    /** Takes the lowest free slot and returns its directory, which exists. Release it with {@link Slot#close()}. */
    Slot acquire() throws IOException {
        int index;
        synchronized (taken) {
            index = taken.nextClearBit(0);
            taken.set(index);
        }
        var slot = new Slot(index);
        try {
            Files.createDirectories(slot.directory());
        } catch (IOException | RuntimeException exception) {
            slot.close();
            throw exception;
        }
        return slot;
    }

    /** One taken slot; closing it lets the next invocation take it. */
    final class Slot implements AutoCloseable {
        private final int index;
        private boolean released;

        private Slot(int index) {
            this.index = index;
        }

        int index() {
            return index;
        }

        Path directory() {
            return root.resolve(SLOT_PREFIX + index);
        }

        /** Releases the slot; a second call does nothing, so it never frees a slot taken since. */
        @Override
        public void close() {
            synchronized (taken) {
                if (!released) {
                    released = true;
                    taken.clear(index);
                }
            }
        }
    }
}
