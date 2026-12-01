package io.github.tlaplus.hardening.workflow.worker;

import io.github.tlaplus.hardening.common.Preconditions;
import io.github.tlaplus.hardening.workflow.WorkflowException;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Bounds the memory of a native child process: the process runs in a transient systemd user scope
 * whose {@code memory.max} is the limit and whose swap limit is zero (ADR 0033 §9).
 *
 * <p>{@code systemd-run --scope} registers the scope and then executes the command itself, so the
 * child keeps the PID a caller started, and terminating it on timeout or shutdown reaches the tool.
 * A process that exceeds the limit is killed by the kernel with {@code SIGKILL}, exit status 137.
 * {@code OOMPolicy=continue} keeps systemd from then stopping the scope, which would send {@code
 * SIGTERM} to a wrapper script around the tool and make it report 143 instead.
 *
 * <p>The scope needs no privileges, only the systemd user manager, which delegates the memory
 * controller to the user's own cgroup subtree. Where none runs, such as in most containers and on
 * CI runners, {@code systemd-run} fails before the command starts; {@link #requireAvailable} tells
 * that apart from the tool's own exit status once, before the first invocation.
 */
public record MemoryScope(int megabytes) {
    /** The exit status of a process the kernel killed with {@code SIGKILL}, as the limit does. */
    public static final int KILLED_STATUS = 128 + 9;

    private static final Duration PROBE_TIMEOUT = Duration.ofSeconds(30);

    public MemoryScope {
        Preconditions.requirePositive(megabytes, "megabytes");
    }

    /** Returns the scope of a limit in megabytes, or none for {@code 0}, which runs a tool unbounded. */
    public static Optional<MemoryScope> of(int megabytes) {
        Preconditions.requireNonnegative(megabytes, "megabytes");
        return megabytes == 0 ? Optional.empty() : Optional.of(new MemoryScope(megabytes));
    }

    /** Returns {@code command} run inside a fresh scope with this limit. */
    public List<String> wrap(List<String> command) {
        var wrapped = new ArrayList<>(List.of(
                "systemd-run", "--user", "--scope", "--quiet", "--collect",
                "-p", "MemoryMax=" + megabytes + "M",
                "-p", "MemorySwapMax=0",
                "-p", "OOMPolicy=continue",
                "--"));
        wrapped.addAll(command);
        return List.copyOf(wrapped);
    }

    /** Explains a {@link #KILLED_STATUS}, which exceeding this limit causes; other statuses get none. */
    public Optional<String> explain(int status) {
        return status == KILLED_STATUS
                ? Optional.of("status " + KILLED_STATUS + " is SIGKILL, which the memory limit of "
                        + megabytes + " MB sends to a process that exceeds it")
                : Optional.empty();
    }

    /**
     * Starts {@code true} in a scope with this limit, and fails with {@code remedy} in the diagnostic
     * when no scope can be created.
     */
    public void requireAvailable(Path directory, String remedy) throws WorkflowException {
        OneShotTool.Attempt attempt;
        try {
            attempt = OneShotTool.attempt(new OneShotTool.Invocation(
                    wrap(List.of("true")), directory, PROBE_TIMEOUT, "systemd-run"));
        } catch (IOException exception) {
            throw unavailable(exception.getMessage(), remedy);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new WorkflowException("interrupted while probing the memory limit", exception);
        }
        if (attempt.timedOut() || attempt.exitCode().getAsInt() != 0) {
            throw unavailable(attempt.diagnostics().strip(), remedy);
        }
    }

    private WorkflowException unavailable(String diagnostic, String remedy) {
        return new WorkflowException("cannot limit memory to " + megabytes
                + " MB: systemd-run --user --scope failed (" + diagnostic + "); it needs a systemd user manager."
                + " " + remedy);
    }
}
