package io.github.tlaplus.hardening.workflow.generic;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GenericCacheSlotsTest {
    @TempDir Path directory;

    @Test void concurrentSlotsDifferAndAReleasedSlotIsReusedFirst() throws Exception {
        var slots = new GenericCacheSlots(directory.resolve("cache"));
        try (var first = slots.acquire(); var second = slots.acquire()) {
            assertEquals(directory.resolve("cache/slot-0"), first.directory());
            assertEquals(directory.resolve("cache/slot-1"), second.directory());
            assertTrue(Files.isDirectory(first.directory()));
            assertTrue(Files.isDirectory(second.directory()));
            first.close();
            try (var third = slots.acquire()) {
                assertEquals(0, third.index());
                // A second close of a released slot must not free slot 0 again, which third holds.
                first.close();
                try (var fourth = slots.acquire()) {
                    assertEquals(2, fourth.index());
                }
            }
        }
        try (var again = slots.acquire()) {
            assertEquals(0, again.index());
        }
    }

    @Test void defaultRootFollowsXdgThenHomeAndSlugsTheName() {
        var home = Path.of("/home/user");
        assertEquals(Path.of("/xdg/fuzztla/warpspec-gpu"),
                GenericCacheSlots.defaultRoot("WarpSpec GPU", Map.of("XDG_CACHE_HOME", "/xdg"), home));
        assertEquals(Path.of("/home/user/.cache/fuzztla/warpspec"),
                GenericCacheSlots.defaultRoot("WarpSpec", Map.of("XDG_CACHE_HOME", ""), home));
        assertEquals(Path.of("/home/user/.cache/fuzztla/tla-rs"),
                GenericCacheSlots.defaultRoot("tla-rs", Map.of(), home));
        assertEquals("generic", GenericCacheSlots.slug("  ++ "));
        assertEquals("manyan-0-1", GenericCacheSlots.slug("-Manyan (0.1)-"));
    }
}
