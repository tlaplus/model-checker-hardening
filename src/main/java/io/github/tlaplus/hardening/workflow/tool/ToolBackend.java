package io.github.tlaplus.hardening.workflow.tool;

import io.github.tlaplus.hardening.common.ArchRole;
import io.github.tlaplus.hardening.common.Key;
import io.github.tlaplus.hardening.common.Role;
import io.github.tlaplus.hardening.corpus.CorpusStage;
import io.github.tlaplus.hardening.workflow.WorkflowException;
import io.github.tlaplus.hardening.workflow.spec.SpecArtifact;
import io.github.tlaplus.hardening.workflow.spec.SpecText;
import java.util.Optional;
import java.util.function.Function;

/**
 * Tool-specific behavior injected into the shared {@link ToolStage}.
 *
 * <p>An implementation chooses one of two worker lifecycles, and the stage supports both:
 *
 * <ul>
 *   <li><em>One child process per input.</em> {@link #startWorker()} returns a worker that runs a
 *       single check, so process state cannot leak between inputs at the cost of one JVM startup
 *       each. TLC works this way, and so does the generic checker (ADR 0033), whose process is the
 *       native tool itself rather than a JVM. A native invocation may launch compilers and model
 *       runners; timeout and cancellation terminate its descendant processes as well. A generic
 *       tool with a prepare phase runs two processes per input, the prepare and then the run, and
 *       its run may wait for one of a fixed number of permits that the stage's workers share.
 *   <li><em>One child process per worker.</em> {@link #startWorker()} returns a worker that serves
 *       many inputs sequentially until a crash retires it, amortizing JVM startup. The parser and
 *       Apalache work this way.
 * </ul>
 *
 * <p>The stage calls {@link #startWorker()} again after every crash verdict, so a one-shot worker
 * simply reports a crash on every failure and a persistent one is replaced only when it dies.
 */
@ArchRole(Role.CONTRACT)
@Key
public interface ToolBackend {
    /** Returns the corpus stage this tool records its verdicts under. */
    CorpusStage stage();

    int workerCount();

    /** Returns the CPU permits one input occupies while this tool runs. */
    int cpuPermits();

    /** Returns this tool's representation of an assembled module; TLA+ source by default. */
    default Function<SpecArtifact, String> renderer() {
        return SpecText::render;
    }

    /** Returns a worker for the next input, per the lifecycle documented on this interface. */
    ToolWorker startWorker() throws WorkflowException, InterruptedException;

    /**
     * Returns the non-semantic detail of a classified failure. A tool that does not classify its
     * failures has none.
     */
    default Optional<String> failureDetail(String diagnostic) {
        return Optional.empty();
    }
}
