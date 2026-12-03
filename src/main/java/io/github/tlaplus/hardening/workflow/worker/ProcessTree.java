package io.github.tlaplus.hardening.workflow.worker;

import java.time.Duration;
import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

/** Retains descendants before stopping a finite tool, including compilers and model runners. */
final class ProcessTree {
    private static final Duration GRACE = Duration.ofMillis(500);
    private ProcessTree() {}

    static void terminate(Process process) {
        var interrupted = Thread.interrupted();
        var handles = new ArrayList<>(process.descendants().toList());
        // Stop the root first so it cannot deliberately start another compiler or runner.
        handles.addFirst(process.toHandle());
        try {
            handles.forEach(ProcessHandle::destroy);
            var exits = CompletableFuture.allOf(handles.stream().map(ProcessHandle::onExit)
                    .toArray(CompletableFuture[]::new));
            try {
                exits.get(GRACE.toMillis(), TimeUnit.MILLISECONDS);
            } catch (ExecutionException | TimeoutException ignored) {
                // Escalate below, using retained handles even after the parent has exited.
            } catch (InterruptedException exception) {
                interrupted = true;
            }
            handles.stream().filter(ProcessHandle::isAlive).forEach(ProcessHandle::destroyForcibly);
            try {
                exits.get(GRACE.toMillis(), TimeUnit.MILLISECONDS);
            } catch (ExecutionException | TimeoutException ignored) {
                // Cleanup is bounded even when the OS cannot reap a process immediately.
            } catch (InterruptedException exception) {
                interrupted = true;
            }
        } finally {
            if (interrupted) Thread.currentThread().interrupt();
        }
    }
}
