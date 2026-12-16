package io.github.tlaplus.hardening.workflow.tlc;

import io.github.tlaplus.hardening.checker.ExplorationCount;
import io.github.tlaplus.hardening.checker.ExplorationMetrics;
import io.github.tlaplus.hardening.checker.ExplorationPhase;
import io.github.tlaplus.hardening.common.ArchRole;
import io.github.tlaplus.hardening.common.Key;
import io.github.tlaplus.hardening.common.Role;
import io.github.tlaplus.hardening.workflow.worker.StageOutcome;
import io.github.tlaplus.hardening.workflow.worker.ToolResult;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Reads the size of a completed search from the statistics that TLC's command line prints, for a
 * generic checker that follows TLC's output (ADR 0033 §5). TLC itself is measured in process by
 * {@link TlcExplorationMetrics}.
 */
@ArchRole(Role.POLICY)
@Key
public final class TlcCommandLineMetrics {
    /** TLC's statistics line; a run prints it with its progress reports and once at the end. */
    private static final Pattern STATISTICS = Pattern.compile(
            "^([\\d,]+) states? generated, ([\\d,]+) distinct states? found, ([\\d,]+) states? left on queue\\.$",
            Pattern.MULTILINE);

    /** TLC's closing search-depth line; 1-based (initial states are at depth 1, empty init at 0). */
    private static final Pattern DEPTH = Pattern.compile(
            "^The depth of the complete state graph search is ([\\d,]+)\\.$", Pattern.MULTILINE);

    private TlcCommandLineMetrics() {}

    /**
     * Returns {@code result} with the exploration counts of a completed search: a pass whose last
     * statistics line leaves no state on the queue. Records {@link ExplorationCount#GENERATED_STATES}
     * and {@link ExplorationCount#DISTINCT_STATES}, and {@link ExplorationCount#DEPTH} (converted
     * from TLC's 1-based depth to 0-based) when the closing depth line is present. Any other result,
     * and output without the statistics line, is returned unchanged, so a tool that prints no
     * statistics records no metrics.
     */
    public static ToolResult attach(ToolResult result) {
        Objects.requireNonNull(result, "result");
        if (result.outcome() != StageOutcome.PASS) {
            return result;
        }
        var output = result.diagnostic();
        var matcher = STATISTICS.matcher(output);
        String generated = null;
        String distinct = null;
        String queued = null;
        while (matcher.find()) {
            generated = matcher.group(1);
            distinct = matcher.group(2);
            queued = matcher.group(3);
        }
        if (distinct == null || parseCount(queued) != 0) {
            return result;
        }
        var metrics = ExplorationMetrics.builder()
                .phase(ExplorationPhase.COMPLETE)
                .count(ExplorationCount.GENERATED_STATES, parseCount(generated))
                .count(ExplorationCount.DISTINCT_STATES, parseCount(distinct));
        var depthMatcher = DEPTH.matcher(output);
        String depth = null;
        while (depthMatcher.find()) {
            depth = depthMatcher.group(1);
        }
        if (depth != null) {
            metrics.count(ExplorationCount.DEPTH, Math.max(0L, parseCount(depth) - 1));
        }
        return result.withMetrics(metrics.build());
    }

    private static long parseCount(String value) {
        return Long.parseLong(value.replace(",", ""));
    }
}
