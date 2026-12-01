package io.github.tlaplus.hardening.workflow.worker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import io.github.tlaplus.hardening.workflow.WorkflowException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pins the command a memory scope runs and, where a systemd user manager runs, that the limit kills
 * a process exceeding it (ADR 0033 §9). CI runners have no user manager, so those tests are skipped
 * there.
 */
public class MemoryScopeTest {
    /** A shell command that fills a 512 MB buffer, which every page of counts against the limit. */
    public static final String ALLOCATE_512_MB = "dd if=/dev/zero of=/dev/null bs=512M count=1 2>/dev/null";

    @TempDir Path directory;

    /** Reports whether this host can create a memory scope. */
    public static boolean available(Path directory) {
        try {
            new MemoryScope(64).requireAvailable(directory, "");
            return true;
        } catch (WorkflowException exception) {
            return false;
        }
    }

    @Test
    void wrapsTheCommandInATransientUserScope() {
        assertEquals(
                List.of("systemd-run", "--user", "--scope", "--quiet", "--collect",
                        "-p", "MemoryMax=2048M", "-p", "MemorySwapMax=0", "-p", "OOMPolicy=continue",
                        "--", "tool", "-flag"),
                new MemoryScope(2048).wrap(List.of("tool", "-flag")));
    }

    @Test
    void readsZeroAsNoLimit() {
        assertEquals(Optional.empty(), MemoryScope.of(0));
        assertEquals(Optional.of(new MemoryScope(1)), MemoryScope.of(1));
        assertThrows(IllegalArgumentException.class, () -> MemoryScope.of(-1));
    }

    @Test
    void explainsOnlyTheStatusOfAKill() {
        var scope = new MemoryScope(64);
        assertEquals(Optional.of("status 137 is SIGKILL, which the memory limit of 64 MB sends to a process that exceeds it"),
                scope.explain(MemoryScope.KILLED_STATUS));
        assertEquals(Optional.empty(), scope.explain(1));
    }

    @Test
    void killsAProcessThatExceedsTheLimitAndSparesOneWithin() throws Exception {
        assumeTrue(available(directory), "no systemd user manager");
        var scope = new MemoryScope(64);

        assertEquals(OptionalInt.of(MemoryScope.KILLED_STATUS), run(scope, ALLOCATE_512_MB).exitCode());
        assertEquals(OptionalInt.of(0), run(new MemoryScope(1024), ALLOCATE_512_MB).exitCode());
        assertEquals(OptionalInt.of(3), run(scope, "exit 3").exitCode());
    }

    private OneShotTool.Attempt run(MemoryScope scope, String script) throws Exception {
        return OneShotTool.attempt(new OneShotTool.Invocation(
                scope.wrap(List.of("sh", "-c", script)), directory, Duration.ofSeconds(30), "sh"));
    }

    @Test
    void namesTheRemedyWhenNoScopeCanBeCreated() {
        // A probe that cannot start fails on every host, with or without a user manager.
        var failure = assertThrows(WorkflowException.class,
                () -> new MemoryScope(64).requireAvailable(directory.resolve("absent"), "Set max_heap_mb = 0."));
        assertTrue(failure.getMessage().startsWith("cannot limit memory to 64 MB: systemd-run --user --scope failed"),
                failure.getMessage());
        assertTrue(failure.getMessage().endsWith("Set max_heap_mb = 0."), failure.getMessage());
    }
}
