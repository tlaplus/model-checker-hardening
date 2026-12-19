package io.github.tlaplus.hardening.config;

import io.github.tlaplus.hardening.common.ArchRole;
import io.github.tlaplus.hardening.common.EnumMaps;
import io.github.tlaplus.hardening.common.Key;
import io.github.tlaplus.hardening.common.Preconditions;
import io.github.tlaplus.hardening.common.Role;
import io.github.tlaplus.hardening.corpus.CheckerSet;
import io.github.tlaplus.hardening.corpus.CorpusStage;
import io.github.tlaplus.hardening.corpus.Technique;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Global and per-stage limits for the implemented fuzzing workflow.
 *
 * <p>Checker limits are keyed by {@link CorpusStage}, matching the {@code [workflow.<stage>]}
 * tables of the configuration file, so a new checker is a new key rather than a new field. Every
 * checker has limits, whether or not {@code enabledCheckers} runs it.
 *
 * @param enabledCheckers the checkers a run feeds and aggregates (ADR 0016 §5); they include TLC,
 *     whose metadata the quality gate ranks on (ADR 0033 §5)
 * @param technique how the corpus generates, decodes and judges its entries (ADR 0025 §1)
 * @param replay whether the checkers record their counterexamples and the run replays them as
 *     entries of the next generation (ADR 0034)
 */
@ArchRole(Role.CONFIG)
@Key
public record WorkflowConfig(
        int maximumEntries,
        InputStageConfig inputs,
        ParserStageConfig parser,
        Map<CorpusStage, CheckerStageConfig> checkers,
        CheckerSet enabledCheckers,
        Technique technique,
        boolean replay) {
    /** Counterexamples are replayed only when a configuration asks for it (ADR 0034 §7). */
    public static final boolean DEFAULT_REPLAY = false;

    public WorkflowConfig {
        Preconditions.requireNonnegative(maximumEntries, "maximumEntries");
        Objects.requireNonNull(inputs, "inputs");
        Objects.requireNonNull(parser, "parser");
        Objects.requireNonNull(enabledCheckers, "enabledCheckers");
        Objects.requireNonNull(technique, "technique");
        // The quality gate admits and ranks entries by TLC's metadata (ADR 0033 §5).
        Preconditions.require(
                enabledCheckers.contains(CorpusStage.TLC),
                "workflow.checkers must list tlc, whose metadata the quality gate ranks on");
        checkers = EnumMaps.requireKeys(
                CorpusStage.class, checkers, CorpusStage.checkerBranches(), "checkers");

        requireWithinTotal(inputs.maximumEntries(), maximumEntries, "workflow.inputs");
        for (var stage : CorpusStage.capacityLimitedStages()) {
            requireWithinTotal(
                    limits(stage, parser, checkers).maximumEntries(),
                    maximumEntries,
                    "workflow." + stage.metadataName());
        }
    }

    /** A pbt configuration that runs the default checkers, as every configuration did before ADR 0016. */
    public WorkflowConfig(
            int maximumEntries,
            InputStageConfig inputs,
            ParserStageConfig parser,
            Map<CorpusStage, CheckerStageConfig> checkers) {
        this(maximumEntries, inputs, parser, checkers, CheckerSet.DEFAULT, Technique.DEFAULT, DEFAULT_REPLAY);
    }

    /** Returns this configuration with the given input stage. */
    public WorkflowConfig withInputs(InputStageConfig replacement) {
        return new WorkflowConfig(maximumEntries, replacement, parser, checkers, enabledCheckers, technique, replay);
    }

    /** Returns this configuration running only {@code replacement}. */
    public WorkflowConfig withEnabledCheckers(CheckerSet replacement) {
        return new WorkflowConfig(maximumEntries, inputs, parser, checkers, replacement, technique, replay);
    }

    /** Returns this configuration running {@code replacement}. */
    public WorkflowConfig withTechnique(Technique replacement) {
        return new WorkflowConfig(maximumEntries, inputs, parser, checkers, enabledCheckers, replacement, replay);
    }

    /** Returns this configuration with counterexample replay switched to {@code replacement}. */
    public WorkflowConfig withReplay(boolean replacement) {
        return new WorkflowConfig(maximumEntries, inputs, parser, checkers, enabledCheckers, technique, replacement);
    }

    public static WorkflowConfig defaults() {
        var checkers = new EnumMap<CorpusStage, CheckerStageConfig>(CorpusStage.class);
        for (var profile : CheckerProfile.values()) {
            checkers.put(profile.stage(), profile.defaults());
        }
        return new WorkflowConfig(
                1_000, InputStageConfig.defaults(), ParserStageConfig.defaults(), checkers);
    }

    /** Returns the limits of one checker stage. */
    public CheckerStageConfig checker(CorpusStage stage) {
        var checker = checkers.get(Objects.requireNonNull(stage, "stage"));
        Preconditions.require(checker != null, stage + " is not a checker stage");
        return checker;
    }

    /** Returns the limits of one stage that has a configuration table. */
    public StageLimits limits(CorpusStage stage) {
        return limits(stage, parser, checkers);
    }

    /** Returns the result-directory occupancy limit of one stage. */
    public int maximumEntries(CorpusStage stage) {
        return limits(stage).maximumEntries();
    }

    private static StageLimits limits(
            CorpusStage stage,
            ParserStageConfig parser,
            Map<CorpusStage, CheckerStageConfig> checkers) {
        if (Objects.requireNonNull(stage, "stage") == CorpusStage.PARSER) {
            return parser;
        }
        var checker = checkers.get(stage);
        Preconditions.require(checker != null, stage + " has no configured limits");
        return checker;
    }

    private static void requireWithinTotal(int stageEntries, int maximumEntries, String table) {
        Preconditions.require(stageEntries <= maximumEntries,
                table + ".maximumEntries must not exceed workflow.maximumEntries");
    }
}
