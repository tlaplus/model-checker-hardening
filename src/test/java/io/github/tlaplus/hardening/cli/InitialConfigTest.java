package io.github.tlaplus.hardening.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tlaplus.hardening.config.FuzzTlaConfig;
import io.github.tlaplus.hardening.config.OperatorLibraryConfig;
import io.github.tlaplus.hardening.config.RuleLibraryConfig;
import io.github.tlaplus.hardening.config.SeedConfig;
import io.github.tlaplus.hardening.config.ToolJar;
import io.github.tlaplus.hardening.config.ToolsConfig;
import io.github.tlaplus.hardening.corpus.CheckerSet;
import io.github.tlaplus.hardening.corpus.CorpusStage;
import io.github.tlaplus.hardening.corpus.Technique;
import io.github.tlaplus.hardening.gen.InputKind;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class InitialConfigTest {
    private static final Path PROJECT = Path.of("/work/fuzztla");
    private static final Path SHIPPED = Path.of("..", "signatures", "known-defects.toml");
    private static final Path METAMORPHIC = Path.of("..", "signatures", "metamorphic-defects.toml");
    private static final Path TEMPORAL_APALACHE = Path.of("..", "signatures", "temporal-apalache-defects.toml");
    private static final long SEED = 42;

    private final InitialConfig inside = new InitialConfig(PROJECT.resolve("corpus"), Optional.of(PROJECT), SEED);

    @Test
    void aPbtCorpusNamesTheShippedDatabaseRelativeToItself() {
        var config = inside.create(Technique.PBT);

        assertEquals(Technique.PBT, config.workflow().technique());
        assertEquals(InputKind.MODULE, config.generatedKind());
        assertEquals(List.of(SHIPPED), config.workflow().inputs().knownDefects());
        assertTrue(config.metamorphic().rules().isEmpty());
    }

    @Test
    void aGbtCorpusGeneratesGraphs() {
        var config = inside.create(Technique.GBT);

        assertEquals(Technique.GBT, config.workflow().technique());
        assertEquals(InputKind.GRAPH, config.generatedKind());
    }

    /** An mt corpus rewrites with the shipped rules and, with Apalache, filters its known duplicates. */
    @Test
    void anMtCorpusUsesTheShippedRulesAndMetamorphicSignatures() {
        var config = inside.create(Technique.MT);

        assertEquals(Technique.MT, config.workflow().technique());
        // Absolute: init copies the rules into the corpus (ADR 0025 §2).
        assertEquals(Optional.of(new RuleLibraryConfig.RuleModule("Rewrites", List.of(PROJECT.resolve("libraries/rewrites")))),
                config.metamorphic().rules().module());
        assertEquals(List.of(SHIPPED, METAMORPHIC), config.workflow().inputs().knownDefects());
        assertEquals(Map.of("AssignViaCtor", 0, "ExceptGetLazy", 0), config.metamorphic().rules().weights(),
                "Apalache rejects a function over Int (ADR 0035)");
        assertEquals(config, inside.forTechnique(config, Technique.MT), "applying the settings twice changes nothing");
    }

    /**
     * --temporal adds the shipped temporal rules and keeps the checkers (ADR 0029 §2). With Apalache,
     * it lists the temporal Apalache signatures and turns off WFDef and SFDef (ADR 0029 §3).
     */
    @Test
    void aTemporalCorpusWithApalacheQuarantinesWhatApalacheDoesNotSupport() {
        var mt = inside.create(Technique.MT);
        var config = inside.withTemporalRules(mt);

        assertEquals(Optional.of(new RuleLibraryConfig.RuleModule(
                        "TemporalRewrites", List.of(PROJECT.resolve("libraries/rewrites")))),
                config.metamorphic().temporalRules().module());
        assertEquals(mt.workflow().enabledCheckers(), config.workflow().enabledCheckers());
        assertTrue(config.workflow().enabledCheckers().contains(CorpusStage.APALACHE));
        assertEquals(Map.of("WFDef", 0, "SFDef", 0), config.metamorphic().temporalRules().weights());
        assertEquals(List.of(SHIPPED, METAMORPHIC, TEMPORAL_APALACHE), config.workflow().inputs().knownDefects());
        assertEquals(config, inside.withTemporalRules(config), "applying the settings twice changes nothing");
    }

    /** Without Apalache, --temporal drops the signatures that quarantine CHOOSE for Apalache (ADR 0027 §5). */
    @Test
    void aTemporalCorpusWithoutApalacheKeepsBothTlcStagesAndTheTemporalWeights() {
        var mt = inside.create(Technique.MT);
        var tlc = mt.withWorkflow(mt.workflow().withEnabledCheckers(CheckerSet.of(CorpusStage.TLC, CorpusStage.TLCN)));
        var config = inside.withTemporalRules(tlc);

        assertEquals(CheckerSet.of(CorpusStage.TLC, CorpusStage.TLCN), config.workflow().enabledCheckers());
        assertEquals(Map.of(), config.metamorphic().temporalRules().weights());
        assertEquals(List.of(SHIPPED), config.workflow().inputs().knownDefects());
    }

    @Test
    void anMtCorpusWithoutApalacheListsNoMetamorphicSignatures() {
        var pbt = inside.create(Technique.PBT);
        var tlcOnly = pbt.withWorkflow(pbt.workflow().withEnabledCheckers(CheckerSet.of(CorpusStage.TLC)));

        var config = inside.forTechnique(tlcOnly, Technique.MT);
        assertEquals(List.of(SHIPPED), config.workflow().inputs().knownDefects());
        assertEquals(Map.of(), config.metamorphic().rules().weights());
    }

    /**
     * An mt corpus over a previous run starts from the base's whole configuration and adopts from it
     * (ADR 0025 §5); the libraries and tools stay absolute, for init to copy.
     */
    @Test
    void anMtCorpusInheritsTheWholeConfigurationOfItsBase() {
        var base = PROJECT.resolve("corpus71");
        var gbt = inside.create(Technique.GBT);
        var tlcOnly = gbt.withWorkflow(gbt.workflow().withEnabledCheckers(CheckerSet.of(CorpusStage.TLC)))
                .withKnownDefects(List.of(PROJECT.resolve("signatures/all-defects.toml")))
                .withLibraries(new OperatorLibraryConfig(List.of(base.resolve("tla/recursion")), List.of()))
                .withTools(ToolsConfig.none().with(ToolJar.APALACHE, base.resolve("tools/apalache.jar")));

        var config = inside.inherit(tlcOnly, base);

        assertEquals(Technique.MT, config.workflow().technique());
        assertEquals(InputKind.GRAPH, config.generatedKind(), "the base's kind");
        assertEquals(tlcOnly.generator(), config.generator());
        assertEquals(CheckerSet.of(CorpusStage.TLC), config.workflow().enabledCheckers());
        assertEquals(List.of(Path.of("..", "signatures", "all-defects.toml")), config.workflow().inputs().knownDefects(),
                "without Apalache, no metamorphic signatures");
        assertEquals(Optional.of(Path.of("..", "corpus71")), config.metamorphic().adoption().baseCorpus());
        assertEquals(List.of(base.resolve("tla/recursion")), config.libraries().classpath());
        assertEquals(tlcOnly.tools(), config.tools());
        assertEquals(Optional.of(PROJECT.resolve("libraries/rewrites")),
                config.metamorphic().rules().module().map(module -> module.classpath().getFirst()));
    }

    @Test
    void everyCorpusGetsTheSeedsThatFollowFromItsGeneratorSeed() {
        for (var technique : Technique.values()) {
            assertEquals(SeedConfig.derive(SEED), inside.create(technique).seeds(), technique.encodedName());
        }
    }

    /** An mt corpus that adopts from a base draws its own seeds rather than the base's. */
    @Test
    void anAdoptingCorpusDoesNotInheritTheSeedsOfItsBase() {
        var base = FuzzTlaConfig.defaults().withSeeds(SeedConfig.derive(7));

        var config = inside.inherit(base, PROJECT.resolve("base"));

        assertEquals(SeedConfig.derive(SEED), config.seeds());
    }

    @Test
    void aCorpusOutsideTheProjectNamesProjectFilesAbsolutely() {
        var outside = new InitialConfig(Path.of("/elsewhere/corpus"), Optional.of(PROJECT), SEED);

        assertEquals(List.of(PROJECT.resolve("signatures/known-defects.toml")),
                outside.create(Technique.PBT).workflow().inputs().knownDefects());
    }

    @Test
    void withoutTheProjectNothingShippedIsNamed() {
        var config = new InitialConfig(PROJECT.resolve("corpus"), Optional.empty(), SEED).create(Technique.MT);

        assertEquals(List.of(), config.workflow().inputs().knownDefects());
        assertTrue(config.metamorphic().rules().isEmpty());
    }
}
