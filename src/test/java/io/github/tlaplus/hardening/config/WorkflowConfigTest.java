package io.github.tlaplus.hardening.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.tlaplus.hardening.corpus.CheckerSet;
import io.github.tlaplus.hardening.corpus.CorpusStage;
import io.github.tlaplus.hardening.gen.InputKind;
import io.github.tlaplus.hardening.gen.IrGenerationConfig;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WorkflowConfigTest {
    @Test
    void exposesDocumentedDefaults() {
        assertEquals(
                new WorkflowConfig(
                        1_000,
                        InputStageConfig.of(1_000),
                        new ParserStageConfig(1_000, 30),
                        Map.of(
                                CorpusStage.TLC,
                                new CheckerStageConfig(1_000, 30, 512, 1),
                                CorpusStage.TLCN,
                                new CheckerStageConfig(1_000, 30, 512, 4),
                                CorpusStage.APALACHE,
                                new CheckerStageConfig(
                                1_000,
                                30,
                                1_024,
                                CheckerProfile.APALACHE.defaults().workers()),
                                CorpusStage.GENERIC,
                                new CheckerStageConfig(
                                1_000,
                                30,
                                512,
                                CheckerProfile.GENERIC.defaults().workers()))),
                WorkflowConfig.defaults());
        assertEquals(
                Math.max(1, Runtime.getRuntime().availableProcessors() / 2),
                CheckerProfile.APALACHE.defaults().workers());
    }

    /** The quality gate ranks on TLC's metadata, so every checker set includes TLC (ADR 0033 §5). */
    @Test
    void requiresTlcAmongTheCheckers() {
        var defaults = WorkflowConfig.defaults();
        assertEquals(
                CheckerSet.of(CorpusStage.TLC, CorpusStage.GENERIC),
                defaults.withEnabledCheckers(CheckerSet.DEFAULT_GENERIC).enabledCheckers());
        for (var checkers : List.of(
                CheckerSet.of(CorpusStage.GENERIC),
                CheckerSet.of(CorpusStage.APALACHE),
                CheckerSet.of(CorpusStage.TLCN, CorpusStage.APALACHE))) {
            var exception = assertThrows(
                    IllegalArgumentException.class, () -> defaults.withEnabledCheckers(checkers));
            assertEquals(
                    "workflow.checkers must list tlc, whose metadata the quality gate ranks on",
                    exception.getMessage());
        }
    }

    @Test
    void rejectsInvalidCapacitiesAndTimeouts() {
        assertThrows(IllegalArgumentException.class, () -> InputStageConfig.of(-1));
        assertThrows(IllegalArgumentException.class, () -> new ParserStageConfig(1, 0));
        assertThrows(IllegalArgumentException.class, () -> new CheckerStageConfig(1, 0, 512, 1));
        assertThrows(IllegalArgumentException.class, () -> new CheckerStageConfig(1, 30, -1, 1));
        assertThrows(IllegalArgumentException.class, () -> new CheckerStageConfig(1, 30, 512, 0));
        assertThrows(IllegalArgumentException.class, () -> new CheckerStageConfig(1, 0, 512, 1));
        assertThrows(IllegalArgumentException.class, () -> new CheckerStageConfig(1, 30, -1, 1));
        assertThrows(IllegalArgumentException.class, () -> new CheckerStageConfig(1, 30, 512, 0));
        assertThrows(
                IllegalArgumentException.class,
                () -> new WorkflowConfig(
                        1,
                        InputStageConfig.of(2),
                        new ParserStageConfig(1, 30),
                        Map.of(
                                CorpusStage.TLC,
                                new CheckerStageConfig(1, 30, 512, 1),
                                CorpusStage.APALACHE,
                                new CheckerStageConfig(1, 30, 512, 1),
                                CorpusStage.GENERIC,
                                new CheckerStageConfig(1, 30, 512, 1))));
        assertThrows(
                IllegalArgumentException.class,
                () -> new WorkflowConfig(
                        1,
                        InputStageConfig.of(1),
                        new ParserStageConfig(2, 30),
                        Map.of(
                                CorpusStage.TLC,
                                new CheckerStageConfig(1, 30, 512, 1),
                                CorpusStage.APALACHE,
                                new CheckerStageConfig(1, 30, 512, 1),
                                CorpusStage.GENERIC,
                                new CheckerStageConfig(1, 30, 512, 1))));
        assertThrows(
                IllegalArgumentException.class,
                () -> new WorkflowConfig(
                        1,
                        InputStageConfig.of(1),
                        new ParserStageConfig(1, 30),
                        Map.of(
                                CorpusStage.TLC,
                                new CheckerStageConfig(2, 30, 512, 1),
                                CorpusStage.APALACHE,
                                new CheckerStageConfig(1, 30, 512, 1),
                                CorpusStage.GENERIC,
                                new CheckerStageConfig(1, 30, 512, 1))));
        assertThrows(
                IllegalArgumentException.class,
                () -> new WorkflowConfig(
                        1,
                        InputStageConfig.of(1),
                        new ParserStageConfig(1, 30),
                        Map.of(
                                CorpusStage.TLC,
                                new CheckerStageConfig(1, 30, 512, 1),
                                CorpusStage.APALACHE,
                                new CheckerStageConfig(2, 30, 512, 1),
                                CorpusStage.GENERIC,
                                new CheckerStageConfig(2, 30, 512, 1))));
    }

    @Test
    void everyCheckerBranchHasExactlyOneProfile() {
        for (var stage : CorpusStage.checkerBranches()) {
            assertEquals(stage, CheckerProfile.of(stage).stage());
        }
        assertEquals(CorpusStage.checkerBranches().size(), CheckerProfile.values().length);
        assertThrows(IllegalArgumentException.class, () -> CheckerProfile.of(CorpusStage.PARSER));
    }

    @Test
    void exposesTheLimitsOfEveryConfiguredStage() {
        var config = WorkflowConfig.defaults();
        assertEquals(config.parser(), config.limits(CorpusStage.PARSER));
        for (var stage : CorpusStage.checkerBranches()) {
            assertEquals(config.checker(stage), config.limits(stage));
        }
        assertThrows(IllegalArgumentException.class, () -> config.limits(CorpusStage.AGGREGATOR));
    }

    @Test
    void validatesTheGlobalTargetAgainstTheFinitePbtInputSpace() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new FuzzTlaConfig(
                InputKind.EXPRESSION,
                IrGenerationConfig.defaults(),
                        new WorkflowConfig(
                                2,
                                InputStageConfig.of(2),
                                new ParserStageConfig(2, 30),
                                Map.of(
                                        CorpusStage.TLC,
                                        new CheckerStageConfig(2, 30, 512, 1),
                                        CorpusStage.APALACHE,
                                        new CheckerStageConfig(2, 30, 512, 1),
                                        CorpusStage.GENERIC,
                                        new CheckerStageConfig(2, 30, 512, 1))),
                        new PbtConfig(0, 10, 2.0, 1.5), MutatorConfig.defaults(), OperatorLibraryConfig.empty()));
    }
}
