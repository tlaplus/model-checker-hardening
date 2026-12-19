package io.github.tlaplus.hardening.workflow;

import io.github.tlaplus.hardening.config.RuleLibraryConfig;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import at.forsyte.apalache.tla.lir.TlaEx;
import io.github.tlaplus.hardening.common.Digests;
import io.github.tlaplus.hardening.config.CheckerStageConfig;
import io.github.tlaplus.hardening.config.FuzzTlaConfig;
import io.github.tlaplus.hardening.config.ParserStageConfig;
import io.github.tlaplus.hardening.config.PbtConfig;
import io.github.tlaplus.hardening.config.InputStageConfig;
import io.github.tlaplus.hardening.config.MetamorphicConfig;
import io.github.tlaplus.hardening.config.MutatorConfig;
import io.github.tlaplus.hardening.config.QualityGateConfig;
import io.github.tlaplus.hardening.config.SeedConfig;
import io.github.tlaplus.hardening.config.OperatorLibraryConfig;
import io.github.tlaplus.hardening.config.TomlConfig;
import io.github.tlaplus.hardening.config.WorkflowConfig;
import io.github.tlaplus.hardening.corpus.CheckerSet;
import io.github.tlaplus.hardening.corpus.EntryOrigin;
import io.github.tlaplus.hardening.corpus.CorpusDirectory;
import io.github.tlaplus.hardening.corpus.CorpusException;
import io.github.tlaplus.hardening.corpus.CorpusEntryValidator;
import io.github.tlaplus.hardening.corpus.CorpusEnvelopeCodec;
import io.github.tlaplus.hardening.corpus.CorpusInput;
import io.github.tlaplus.hardening.corpus.CorpusInputCodec;
import io.github.tlaplus.hardening.corpus.CorpusPath;
import io.github.tlaplus.hardening.corpus.CorpusStage;
import io.github.tlaplus.hardening.corpus.CorpusVerdict;
import io.github.tlaplus.hardening.corpus.GenerationMetadata;
import io.github.tlaplus.hardening.corpus.StageResult;
import io.github.tlaplus.hardening.corpus.Technique;
import io.github.tlaplus.hardening.gen.Generator;
import io.github.tlaplus.hardening.gen.InputKind;
import io.github.tlaplus.hardening.gen.InputRejectedException;
import io.github.tlaplus.hardening.gen.IrGenerationConfig;
import io.github.tlaplus.hardening.gen.IrGenerators;
import io.github.tlaplus.hardening.gen.rewrite.RewriteLimits;
import io.github.tlaplus.hardening.mutation.MutationOperator;
import io.github.tlaplus.hardening.workflow.library.ShippedRules;
import io.github.tlaplus.hardening.workflow.spec.SpecDecoders;
import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.apalache_mc.tla.jir.TlaTypedScopeUncheckedBuilder;
import org.apalache_mc.tla.jir.TlaTypes;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WorkflowRunnerTest {
    private static final GenerationMetadata ADMITTED = GenerationMetadata.generated(0, 0, 0.0);

    /**
     * A metamorphic corpus of expressions (ADR 0016 phase 1): every entry pairs an expression with a
     * rewrite by the shipped rules, which are valid, so no checker may report a counterexample. The
     * corpus records no fingerprint, and a legacy technique record must agree with the configuration.
     */
    @Test
    void runsAMetamorphicExpressionCorpus(@TempDir Path directory) throws Exception {
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        var base = config(8, 3, 8, 64);
        var config = base.withWorkflow(base.workflow().withEnabledCheckers(CheckerSet.of(CorpusStage.TLC)))
                .withMetamorphic(new MetamorphicConfig(ShippedRules.config(), RuleLibraryConfig.none(),
                RewriteLimits.defaults(), MetamorphicConfig.Adoption.defaults()));

        var summary = new WorkflowRunner(config.withTechnique(Technique.MT)).run(corpus, RunMode.FRESH, 1);

        var inventory = summary.corpus();
        assertTrue(inventory.processedEntries(CorpusStage.TLC) > 0);
        assertEquals(0, inventory.counts(CorpusStage.TLC).count(CorpusVerdict.COUNTEREXAMPLE),
                "a valid rule violated the metamorphic relation");
        assertFalse(Files.exists(directory.resolve("corpus").resolve(".rewrite-library")), "no fingerprint (ADR 0025 §4)");
    }

    /**
     * A metamorphic corpus of modules (ADR 0016 phase 3): TLC explores one side of each pair and
     * checks the other's initial states and transitions. The shipped rules are valid, so no
     * relation may be violated.
     */
    @Test
    void runsAMetamorphicModuleCorpus(@TempDir Path directory) throws Exception {
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        var expressions = config(8, 3, 8, 512);
        var config = new FuzzTlaConfig(InputKind.MODULE, IrGenerationConfig.defaults(),
                expressions.workflow().withEnabledCheckers(CheckerSet.of(CorpusStage.TLC)),
                expressions.pbt(), expressions.mutator(), expressions.libraries(),
                new MetamorphicConfig(ShippedRules.config(), RuleLibraryConfig.none(),
                RewriteLimits.defaults(), MetamorphicConfig.Adoption.defaults()));

        var summary = new WorkflowRunner(config.withTechnique(Technique.MT)).run(corpus, RunMode.FRESH, 1);

        var inventory = summary.corpus();
        assertTrue(inventory.processedEntries(CorpusStage.TLC) > 0);
        assertEquals(0, inventory.counts(CorpusStage.TLC).count(CorpusVerdict.COUNTEREXAMPLE),
                "a valid rule violated the metamorphic relation");
    }

    /**
     * A metamorphic corpus adopts the entries a pbt corpus's quality gate kept (ADR 0016 §6): the
     * adopted range of a generation is filled from them, each recording its parent and {@code adopt}.
     */
    @Test
    void adoptsTheSelectedEntriesOfAPbtCorpus(@TempDir Path directory) throws Exception {
        var expressions = config(8, 3, 8, 64);
        var tlcOnly = expressions.withWorkflow(expressions.workflow().withEnabledCheckers(CheckerSet.of(CorpusStage.TLC)));
        // The base corpus is a pbt corpus with the same generator whose quality gate kept three expressions.
        var base = CorpusDirectory.initialize(directory.resolve("base"), TomlConfig.render(tlcOnly));
        var random = new Random(11);
        var parents = new HashSet<String>();
        for (var parent = 0; parent < 3; parent++) {
            var payload = new byte[32];
            random.nextBytes(payload);
            Files.write(base.resolve(CorpusPath.QUALITY_PASS).resolve(Digests.digest(payload) + ".cbor"),
                    CorpusInputCodec.encode(new CorpusInput(InputKind.EXPRESSION, payload),
                            GenerationMetadata.generated(0, 0, 1.0)));
            parents.add(Digests.digest(payload));
        }

        var corpus = CorpusDirectory.initialize(directory.resolve("mt"), TomlConfig.render(FuzzTlaConfig.defaults().withTechnique(Technique.MT)));
        var config = tlcOnly.withMetamorphic(new MetamorphicConfig(ShippedRules.config(), RuleLibraryConfig.none(),
                RewriteLimits.defaults(),
                new MetamorphicConfig.Adoption(Optional.of(directory.resolve("base")), 0.5)));
        var summary = new WorkflowRunner(config.withTechnique(Technique.MT)).run(corpus, RunMode.FRESH, 1);

        assertEquals(4, summary.corpus().admitted(0, EntryOrigin.ADOPTED));
        var adopted = 0;
        for (var entry : corpus.storedEntries()) {
            var metadata = CorpusEnvelopeCodec.decodeEnvelope(Files.readAllBytes(entry.path())).generation().orElseThrow();
            if (EntryOrigin.of(metadata.mutation()) == EntryOrigin.ADOPTED) {
                assertTrue(parents.contains(metadata.mutation().orElseThrow().parent()));
                adopted++;
            }
        }
        assertEquals(4, adopted);
        var refused = assertThrows(WorkflowException.class, () -> new WorkflowRunner(
                config.withMetamorphic(new MetamorphicConfig(config.metamorphic().rules(), RuleLibraryConfig.none(), RewriteLimits.defaults(),
                        new MetamorphicConfig.Adoption(Optional.of(directory.resolve("mt")), 0.5)))
                        .withTechnique(Technique.MT)).run(corpus, RunMode.FRESH, 1));
        assertTrue(refused.getMessage().contains("must be a pbt or gbt corpus"), refused.getMessage());
    }

    /**
     * A metamorphic corpus of graph inputs adopts the entries a gbt corpus's quality gate kept, and
     * refuses a gbt corpus whose edge guards differ, since its entries would decode to other modules.
     */
    @Test
    void adoptsTheSelectedEntriesOfAGbtCorpus(@TempDir Path directory) throws Exception {
        var graphs = graphConfig(config(8, 3, 8, 512));
        var base = CorpusDirectory.initialize(directory.resolve("base"), TomlConfig.render(graphs.withTechnique(Technique.GBT)));
        var conformance = SpecDecoders.of(graphs.generator());
        var random = new Random(13);
        var parents = new HashSet<String>();
        while (parents.size() < 3) {
            var payload = new byte[64];
            random.nextBytes(payload);
            try {
                conformance.decode(new CorpusInput(InputKind.GRAPH, payload));
            } catch (InputRejectedException rejected) {
                continue;
            }
            Files.write(base.resolve(CorpusPath.QUALITY_PASS).resolve(Digests.digest(payload) + ".cbor"),
                    CorpusInputCodec.encode(new CorpusInput(InputKind.GRAPH, payload),
                            GenerationMetadata.generated(0, 0, 1.0)));
            parents.add(Digests.digest(payload));
        }

        var corpus = CorpusDirectory.initialize(directory.resolve("mt"), TomlConfig.render(FuzzTlaConfig.defaults().withTechnique(Technique.MT)));
        var config = graphs.withMetamorphic(new MetamorphicConfig(ShippedRules.config(), RuleLibraryConfig.none(),
                RewriteLimits.defaults(),
                new MetamorphicConfig.Adoption(Optional.of(directory.resolve("base")), 0.5)));
        var summary = new WorkflowRunner(config.withTechnique(Technique.MT)).run(corpus, RunMode.FRESH, 1);

        assertEquals(4, summary.corpus().admitted(0, EntryOrigin.ADOPTED));
        for (var entry : corpus.storedEntries()) {
            var envelope = CorpusEnvelopeCodec.decodeEnvelope(Files.readAllBytes(entry.path()));
            assertEquals(InputKind.GRAPH, envelope.corpusInput().kind());
            var mutation = envelope.generation().orElseThrow().mutation();
            if (EntryOrigin.of(mutation) == EntryOrigin.ADOPTED) {
                assertTrue(parents.contains(mutation.orElseThrow().parent()));
            }
        }

        Files.writeString(base.resolve(CorpusPath.CONFIG),
                TomlConfig.render(graphs.withTechnique(Technique.GBT).withGraphGuards(ShippedRules.config())));
        var guards = assertThrows(WorkflowException.class,
                () -> new WorkflowRunner(config.withTechnique(Technique.MT)).run(corpus, RunMode.FRESH, 1));
        assertTrue(guards.getMessage().contains("has other edge guards"), guards.getMessage());
    }

    /**
     * An adopted entry decodes its parent's payload with this run's generator, so a base corpus
     * with other {@code [generator]} settings or another custom library is refused before any
     * entry is adopted (ADR 0016 §6).
     */
    @Test
    void refusesABaseCorpusThatDecodesOtherwise(@TempDir Path directory) throws Exception {
        var expressions = config(8, 3, 8, 64);
        var tlcOnly = expressions.withWorkflow(expressions.workflow().withEnabledCheckers(CheckerSet.of(CorpusStage.TLC)));
        var config = tlcOnly.withMetamorphic(new MetamorphicConfig(ShippedRules.config(), RuleLibraryConfig.none(),
                RewriteLimits.defaults(),
                new MetamorphicConfig.Adoption(Optional.of(directory.resolve("base")), 0.5)));
        var corpus = CorpusDirectory.initialize(directory.resolve("mt"), TomlConfig.render(FuzzTlaConfig.defaults().withTechnique(Technique.MT)));

        var rendered = TomlConfig.render(tlcOnly);
        var smaller = rendered.replace("\nmax_nodes = 128\n", "\nmax_nodes = 64\n");
        assertNotEquals(rendered, smaller);
        var base = CorpusDirectory.initialize(directory.resolve("base"), smaller);
        var settings = assertThrows(WorkflowException.class,
                () -> new WorkflowRunner(config.withTechnique(Technique.MT)).run(corpus, RunMode.FRESH, 1));
        assertTrue(settings.getMessage().contains("has other [generator] or [graph] settings"), settings.getMessage());

        var sources = Files.createDirectory(directory.resolve("library"));
        Files.writeString(sources.resolve("Mine.tla"), "---- MODULE Mine ----\nIdentity(x) == x\n====\n");
        Files.writeString(base.resolve(CorpusPath.CONFIG), TomlConfig.render(tlcOnly.withLibraries(new OperatorLibraryConfig(
                List.of(sources), List.of(new OperatorLibraryConfig.Module("Mine", List.of("Identity")))))));
        var library = assertThrows(WorkflowException.class,
                () -> new WorkflowRunner(config.withTechnique(Technique.MT)).run(corpus, RunMode.FRESH, 1));
        assertTrue(library.getMessage().contains("has another custom operator library"), library.getMessage());
        assertFalse(corpus.hasStoredInputs());
    }

    /** A graph corpus (ADR 0023) runs every stage on graph modules; TLC alone checks them here. */
    @Test
    void runsAGraphCorpus(@TempDir Path directory) throws Exception {
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        var config = graphConfig(config(8, 3, 8, 512));

        var summary = new WorkflowRunner(config.withTechnique(Technique.GBT)).run(corpus, RunMode.FRESH, 1);

        var inventory = summary.corpus();
        assertTrue(inventory.processedEntries(CorpusStage.TLC) > 0);
        assertTrue(inventory.counts(CorpusStage.TLC).count(CorpusVerdict.COUNTEREXAMPLE) > 0,
                "no graph reached its target");
        assertEquals(0, inventory.counts(CorpusStage.AGGREGATOR).count(CorpusVerdict.FAIL));
    }

    /**
     * With replay (ADR 0034 §6), every counterexample TLC records on the last generation is replayed
     * in one more generation of replays alone. TLC confirms each of its own traces, so every replay
     * passes the aggregator, and the gate keeps none, since a replay is no parent.
     */
    @Test
    void replaysTheRecordedCounterexamplesInAGenerationOfTheirOwn(@TempDir Path directory) throws Exception {
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        var base = graphConfig(config(8, 3, 8, 512));
        var config = new FuzzTlaConfig(base.generatedKind(), base.generator(), base.workflow().withReplay(true),
                base.pbt(), base.mutator(), base.libraries(), base.metamorphic());

        var observed = new CopyOnWriteArrayList<WorkflowProgress>();
        var summary = new WorkflowRunner(config.withTechnique(Technique.GBT))
                .run(corpus, RunMode.FRESH, 1, observed::add);

        var inventory = summary.corpus();
        assertEquals(WorkflowRunSummary.StopReason.COMPLETED, summary.stopReason());
        var counterexamples = inventory.counts(CorpusStage.TLC).count(CorpusVerdict.COUNTEREXAMPLE);
        var replays = inventory.admitted(1, EntryOrigin.REPLAY);
        assertTrue(replays > 0, "no counterexample was replayed");
        assertEquals(8, inventory.sizedEntries());
        // workflow.max_entries bounds the generated entries; the replays are counted apart.
        assertEquals(new CorpusEntryCounts(8, replays, 8), summary.entries());
        assertEquals(summary.entries(), observed.getLast().entries());
        assertEquals(8 + replays, inventory.totalEntries());
        assertEquals(replays, inventory.entries(1));
        assertTrue(counterexamples >= 2 * replays, "each replay is a counterexample of TLC on its base and on itself");
        var parents = new HashSet<String>();
        for (var stored : corpus.resultEntries(CorpusStage.QUALITY, CorpusVerdict.PASS)) {
            parents.add(stored.digest());
        }
        for (var stored : corpus.resultEntries(CorpusStage.QUALITY, CorpusVerdict.FAIL)) {
            var envelope = CorpusEnvelopeCodec.decodeEnvelope(stored.read());
            if (envelope.corpusInput().kind() != InputKind.TRACE) {
                continue;
            }
            var mutation = envelope.generation().orElseThrow().mutation().orElseThrow();
            assertEquals(List.of(MutationOperator.REPLAY), mutation.operators());
            assertEquals(CorpusVerdict.PASS, envelope.stage(CorpusStage.AGGREGATOR).orElseThrow().verdict());
            assertFalse(parents.contains(stored.digest()));
        }
        assertEquals(0, corpus.resultEntries(CorpusStage.AGGREGATOR, CorpusVerdict.FAIL).size());
    }

    /** A technique runs only on the kinds it generates: gbt only on graphs. */
    @Test
    void refusesAKindTheTechniqueDoesNotGenerate() {
        var modules = config(8, 3, 8, 64);
        var refused = assertThrows(WorkflowException.class, () -> new WorkflowRunner(modules.withTechnique(Technique.GBT)));
        assertTrue(refused.getMessage().contains("this corpus runs gbt, which does not generate expr inputs"), refused.getMessage());
    }

    /** A corpus that runs TLC alone fans out, checks and aggregates on TLC only (ADR 0016 §5). */
    @Test
    void runsOnlyTheConfiguredCheckers(@TempDir Path directory) throws Exception {
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        var both = config(8, 3, 8, 16);
        var tlcOnly = both.withWorkflow(both.workflow().withEnabledCheckers(CheckerSet.of(CorpusStage.TLC)));

        var summary = new WorkflowRunner(tlcOnly.withTechnique(Technique.PBT)).run(corpus, RunMode.FRESH, 1);

        var inventory = summary.corpus();
        assertTrue(inventory.processedEntries(CorpusStage.TLC) > 0);
        assertEquals(0, inventory.processedEntries(CorpusStage.APALACHE));
        assertEquals(
                inventory.counts(CorpusStage.TLC).processed() - inventory.counts(CorpusStage.TLC).count(CorpusVerdict.CRASH),
                inventory.processedEntries(CorpusStage.AGGREGATOR) + inventory.pendingEntries(CorpusStage.AGGREGATOR));
        assertFalse(Files.exists(directory.resolve("corpus").resolve(".checkers")), "the configuration names the checkers");
    }

    /**
     * A corpus that runs TLC next to TLC with several workers sends every parser pass to both, and
     * the aggregator joins exactly their verdicts (ADR 0018).
     */
    @Test
    void comparesTlcWithTlcRunningSeveralWorkers(@TempDir Path directory) throws Exception {
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        var base = config(8, 3, 8, 16);
        var checkers = CheckerSet.of(CorpusStage.TLC, CorpusStage.TLCN);
        var config = base.withWorkflow(base.workflow().withEnabledCheckers(checkers));

        var summary = new WorkflowRunner(config.withTechnique(Technique.PBT)).run(corpus, RunMode.FRESH, TLCN_WORKERS);

        var inventory = summary.corpus();
        assertTrue(inventory.processedEntries(CorpusStage.TLCN) > 0);
        assertEquals(0, inventory.processedEntries(CorpusStage.APALACHE));
        assertEquals(inventory.counts(CorpusStage.TLC).processed(), inventory.counts(CorpusStage.TLCN).processed(),
                "every parser pass reaches both TLC stages");
        assertTrue(inventory.processedEntries(CorpusStage.AGGREGATOR) + inventory.pendingEntries(CorpusStage.AGGREGATOR) > 0);
    }

    @Test
    void reportsInitialAndFinalProgressSnapshots(@TempDir Path directory) throws Exception {
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        var config = config(8, 3, 8, 16);
        var observed = new CopyOnWriteArrayList<WorkflowProgress>();

        var summary = new WorkflowRunner(config.withTechnique(Technique.PBT).withSeeds(SeedConfig.derive(42)))
                .run(corpus, RunMode.FRESH, 1, observed::add);

        assertTrue(observed.size() >= 2);
        var initial = observed.getFirst();
        assertEquals(WorkflowProgress.Phase.RUNNING, initial.phase());
        assertEquals(42, initial.generator().seed());
        assertEquals(new CorpusEntryCounts(0, 0, 8), initial.entries());
        assertEquals(0, initial.backlog(CorpusStage.PARSER));
        assertEquals(0, initial.backlog(CorpusStage.TLC));
        assertEquals(0, initial.backlog(CorpusStage.APALACHE));
        assertEquals(0, initial.backlog(CorpusStage.AGGREGATOR));

        var last = observed.getLast();
        assertEquals(WorkflowProgress.Phase.FINALIZING, last.phase());
        assertEquals(summary.generator(), last.generator());
        assertEquals(summary.stage(CorpusStage.PARSER), last.stage(CorpusStage.PARSER));
        assertEquals(summary.entries(), last.entries());
        assertEquals(summary.corpus().totalEntries(), last.entries().total());
        assertEquals(summary.corpus().pendingEntries(CorpusStage.PARSER), last.backlog(CorpusStage.PARSER));
        assertEquals(summary.corpus().pendingEntries(CorpusStage.TLC), last.backlog(CorpusStage.TLC));
        assertEquals(summary.corpus().pendingEntries(CorpusStage.APALACHE), last.backlog(CorpusStage.APALACHE));
        assertEquals(
                summary.corpus().pendingEntries(CorpusStage.AGGREGATOR),
                last.backlog(CorpusStage.AGGREGATOR));

        long generated = -1;
        long corpusEntries = -1;
        long parsed = -1;
        var totalElapsed = Duration.ZERO;
        var finalizing = false;
        for (var progress : observed) {
            if (progress.phase() == WorkflowProgress.Phase.FINALIZING) {
                finalizing = true;
            } else {
                assertFalse(finalizing, "workflow phase must not return to RUNNING");
            }
            assertTrue(progress.generator().generated() >= generated);
            assertTrue(progress.entries().total() >= corpusEntries);
            assertTrue(progress.stage(CorpusStage.PARSER).processed() >= parsed);
            assertTrue(progress.backlog(CorpusStage.PARSER) >= 0);
            assertTrue(progress.backlog(CorpusStage.TLC) >= 0);
            assertTrue(progress.backlog(CorpusStage.APALACHE) >= 0);
            assertTrue(progress.backlog(CorpusStage.AGGREGATOR) >= 0);
            assertTrue(progress.totalElapsed().compareTo(totalElapsed) >= 0);
            generated = progress.generator().generated();
            corpusEntries = progress.entries().total();
            parsed = progress.stage(CorpusStage.PARSER).processed();
            totalElapsed = progress.totalElapsed();
        }
    }

    @Test
    void savesAndRecoversCumulativeStatisticsAcrossRuns(@TempDir Path directory)
            throws Exception {
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        var config = config(1, 1, 1, 0);
        var expression = new TlaTypedScopeUncheckedBuilder()
                .name("missing", TlaTypes.BOOL);
        Generator<TlaEx> generator = _ -> expression;
        var input = new byte[] {1};
        corpus.store(InputKind.EXPRESSION, input, ADMITTED);
        corpus.completeParser(
                corpus.inputPath(input),
                new StageResult(CorpusVerdict.FAIL, Instant.ofEpochSecond(1), Instant.ofEpochSecond(2)));
        var runner = runner(config, generator);

        var first = runner.run(corpus, RunMode.CONTINUE, 1);
        var second = runner.run(corpus, RunMode.CONTINUE, 1);
        var saved = corpus.readRunStatistics();

        assertEquals(1, first.generator().generated());
        assertEquals(1, second.generator().generated());
        assertEquals(1, first.stage(CorpusStage.PARSER).count(CorpusVerdict.FAIL));
        assertEquals(1, second.stage(CorpusStage.PARSER).count(CorpusVerdict.FAIL));
        assertEquals(Duration.ZERO, first.stage(CorpusStage.PARSER).elapsed());
        assertEquals(Duration.ZERO, second.stage(CorpusStage.PARSER).elapsed());
        assertTrue(second.totalElapsed().compareTo(first.totalElapsed()) >= 0);
        assertEquals(second.totalElapsed().toNanos(), saved.totalElapsedNanos());
        assertEquals(second.stage(CorpusStage.PARSER).elapsed().toNanos(), saved.stageElapsedNanos(CorpusStage.PARSER));
        assertTrue(Files.isRegularFile(corpus.resolve(CorpusPath.WORKFLOW_STATISTICS)));
    }

    @Test
    void finalValidationDoesNotDecodeEntriesAgain(@TempDir Path directory) throws Exception {
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        var config = config(1, 1, 1, 0);
        var expression = new TlaTypedScopeUncheckedBuilder()
                .name("missing", TlaTypes.BOOL);
        var decodes = new AtomicInteger();
        Generator<TlaEx> counting = _ -> {
            decodes.incrementAndGet();
            return expression;
        };
        var input = new byte[] {1};
        corpus.store(InputKind.EXPRESSION, input, ADMITTED);
        corpus.completeParser(
                corpus.inputPath(input),
                new StageResult(CorpusVerdict.FAIL, Instant.ofEpochSecond(1), Instant.ofEpochSecond(2)));

        var summary = runner(config, counting).run(corpus, RunMode.CONTINUE, 1);

        // The corpus is full and settled, so only startup validation decodes the entry.
        assertEquals(1, summary.corpus().totalEntries());
        assertEquals(1, decodes.get());
    }

    @Test
    void decodesOnlyTheSampledRetiredEntriesAtStartup(@TempDir Path directory) throws Exception {
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        var config = config(2, 2, 2, 1);
        var expression = new TlaTypedScopeUncheckedBuilder()
                .name("missing", TlaTypes.BOOL);
        var decoded = new CopyOnWriteArrayList<Integer>();
        Generator<TlaEx> recording = draw -> {
            decoded.add(draw.remaining());
            return expression;
        };
        var retired = new byte[] {1};
        corpus.store(InputKind.EXPRESSION, retired, ADMITTED);
        corpus.completeParser(
                corpus.inputPath(retired),
                new StageResult(CorpusVerdict.FAIL, Instant.ofEpochSecond(1), Instant.ofEpochSecond(2)));
        var live = new byte[] {2, 2};
        corpus.store(InputKind.EXPRESSION, live, ADMITTED);
        var noRetired = new WorkflowRunner(
                config.withTechnique(Technique.PBT),
                SpecDecoders.of(config.generator()).replacingExpressions(recording),
                new RetiredEntrySample(0.0, 0));

        noRetired.run(corpus, RunMode.CONTINUE, 1);

        // The retired parser failure is never decoded; the live input is decoded at startup and parsed.
        assertFalse(decoded.contains(1), decoded.toString());
        assertTrue(decoded.contains(2), decoded.toString());
    }

    @Test
    void savesStatisticsWhenTheRunnerIsInterrupted(@TempDir Path directory) throws Exception {
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        var config = config(1, 1, 1, 16);
        var enteredGenerator = new CountDownLatch(1);
        Generator<TlaEx> blocking = _ -> {
            enteredGenerator.countDown();
            try {
                new CountDownLatch(1).await();
                throw new AssertionError("unreachable");
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("generator interrupted", exception);
            }
        };
        var failure = new AtomicReference<Throwable>();
        var run = Thread.ofPlatform().start(() -> {
            try {
                runner(config, blocking).run(corpus, RunMode.FRESH, 1);
            } catch (Throwable exception) {
                failure.set(exception);
            }
        });
        assertTrue(enteredGenerator.await(5, TimeUnit.SECONDS));

        run.interrupt();
        run.join(5_000);

        assertFalse(run.isAlive());
        assertTrue(failure.get() instanceof WorkflowException);
        var saved = corpus.readRunStatistics();
        assertEquals(1, saved.generator().attempts());
        assertTrue(saved.generatorElapsedNanos() > 0);
        assertTrue(saved.totalElapsedNanos() > 0);
    }

    @Test
    void failsTheWorkflowWhenExitStatisticsCannotBeSaved(@TempDir Path directory)
            throws Exception {
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        var config = config(0, 0, 0, 0);
        var statisticsPath = corpus.resolve(CorpusPath.WORKFLOW_STATISTICS);

        var failure = assertThrows(
                IOException.class,
                () -> new WorkflowRunner(config.withTechnique(Technique.PBT)).run(corpus, RunMode.FRESH, 1, _ -> {
                    try {
                        Files.createDirectory(statisticsPath);
                    } catch (FileAlreadyExistsException ignored) {
                        // The initial progress callback already installed the obstruction.
                    } catch (IOException exception) {
                        throw new AssertionError(exception);
                    }
                }));

        assertTrue(failure.getMessage().contains(".workflow-stats.cbor"));
        assertTrue(Files.isDirectory(statisticsPath));
    }

    @Test
    void runsGenerationAndParsingToQuiescenceWithInputBackpressure(
            @TempDir Path directory) throws Exception {
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        var config = config(12, 3, 12, 16);

        var summary = new WorkflowRunner(config.withTechnique(Technique.PBT))
                .run(corpus, RunMode.FRESH, Math.min(2, Runtime.getRuntime().availableProcessors()));

        assertEquals(WorkflowRunSummary.StopReason.COMPLETED, summary.stopReason());
        assertEquals(12, summary.generator().generated());
        assertEquals(12, summary.stage(CorpusStage.PARSER).processed());
        assertEquals(12, summary.corpus().totalEntries());
        assertEquals(0, summary.corpus().pendingEntries(CorpusStage.PARSER));
        assertFalse(Files.exists(corpus.resolve(CorpusPath.PARSER_SCRATCH)));
        assertFalse(Files.exists(corpus.resolve(CorpusPath.TLC_SCRATCH)));
        assertFalse(Files.exists(corpus.resolve(CorpusPath.APALACHE_SCRATCH)));
    }

    @Test
    void mutatesTheSelectedEntriesOfOneGenerationIntoTheNext(@TempDir Path directory)
            throws Exception {
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        var summary = runner(generationalConfig(8), BY_LENGTH).run(corpus, RunMode.FRESH, 1);

        assertEquals(WorkflowRunSummary.StopReason.COMPLETED, summary.stopReason());
        assertEquals(8, summary.corpus().totalEntries());
        assertEquals(1, summary.corpus().latestGeneration());
        assertEquals(4, summary.corpus().entries(0));
        assertEquals(4, summary.corpus().entries(1));
        var parents = new HashSet<String>();
        var mutants = new ArrayList<GenerationMetadata>();
        for (var verdict : CorpusStage.QUALITY.resultVerdicts()) {
            for (var stored : corpus.resultEntries(CorpusStage.QUALITY, verdict)) {
                var generation = CorpusEnvelopeCodec.decodeEnvelope(stored.read()).generation().orElseThrow();
                if (verdict == CorpusVerdict.PASS && generation.generation().getAsInt() == 0) {
                    parents.add(stored.digest());
                }
                generation.mutation().ifPresent(mutation -> mutants.add(generation));
            }
        }
        assertFalse(parents.isEmpty());
        assertEquals(2, mutants.size());
        for (var mutant : mutants) {
            assertEquals(1, mutant.generation().getAsInt());
            assertTrue(parents.contains(mutant.mutation().orElseThrow().parent()));
        }
        assertEquals(
                0, corpus.resultEntries(CorpusStage.AGGREGATOR, CorpusVerdict.PASS).size(),
                "every agreeing entry of both generations passed through the gate");
    }

    @Test
    void resumesTheLatestGenerationWhereTheCorpusLimitStoppedIt(@TempDir Path directory)
            throws Exception {
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));

        var first = runner(generationalConfig(6), BY_LENGTH).run(corpus, RunMode.FRESH, 1);
        var second = runner(generationalConfig(8), BY_LENGTH).run(corpus, RunMode.CONTINUE, 1);

        assertEquals(2, first.corpus().entries(1));
        assertEquals(1, second.corpus().latestGeneration());
        assertEquals(4, second.corpus().entries(1));
        assertEquals(8, second.corpus().totalEntries());
        assertEquals(0, corpus.resultEntries(CorpusStage.AGGREGATOR, CorpusVerdict.PASS).size());
    }

    @Test
    void resumesAnUnfinishedGenerationWithPbtAlreadyAdmittedAhead(@TempDir Path directory)
            throws Exception {
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        for (var index = 0; index < 4; index++) {
            corpus.store(InputKind.EXPRESSION, new byte[] {(byte) index},
                    GenerationMetadata.generated(0, 0, 0));
        }
        corpus.store(InputKind.EXPRESSION, new byte[] {10, 11},
                GenerationMetadata.generated(1, 0, 0));

        var summary = runner(generationalConfig(8), BY_LENGTH).run(corpus, RunMode.CONTINUE, 1);

        assertEquals(WorkflowRunSummary.StopReason.COMPLETED, summary.stopReason());
        assertEquals(4, summary.corpus().entries(0));
        assertEquals(4, summary.corpus().entries(1));
        assertEquals(2, summary.corpus().admitted(1, EntryOrigin.MUTANT));
        assertEquals(0, summary.corpus().unsettled().size());
    }

    @Test
    void continuesAFinishedCorpusAfterGenerationSizeIsRaised(@TempDir Path directory)
            throws Exception {
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        var first = runner(generationalConfig(12), BY_LENGTH).run(corpus, RunMode.FRESH, 1);
        assertEquals(2, first.corpus().latestGeneration());

        // Every generation is gated, but each now looks short of the new size. Being short is not
        // evidence of an unfinished generation, so the run continues instead of refusing.
        var second = runner(withGenerationSize(generationalConfig(24), 8), BY_LENGTH).run(corpus, RunMode.CONTINUE, 1);

        assertEquals(WorkflowRunSummary.StopReason.COMPLETED, second.stopReason());
        assertEquals(0, second.corpus().unsettled().size());
        assertEquals(0, corpus.resultEntries(CorpusStage.AGGREGATOR, CorpusVerdict.PASS).size());
    }

    @Test
    void refusesACorpusWhoseUnfinishedGenerationIsMoreThanOneBehindItsLatest(@TempDir Path directory)
            throws Exception {
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        // Generation 0 is two entries short while generation 2 has been admitted, which this
        // workflow never produces: it admits at most one generation ahead of the one it gates.
        corpus.store(InputKind.EXPRESSION, new byte[] {0}, GenerationMetadata.generated(0, 0, 0));
        corpus.store(InputKind.EXPRESSION, new byte[] {1, 1}, GenerationMetadata.generated(0, 0, 0));
        corpus.store(InputKind.EXPRESSION, new byte[] {2, 2, 2}, GenerationMetadata.generated(2, 0, 0));

        var runner = runner(generationalConfig(12), BY_LENGTH);
        var exception = assertThrows(CorpusException.class, () -> runner.run(corpus, RunMode.CONTINUE, 1));

        assertTrue(exception.getMessage().contains("generation 0 has unfinished or ungated entries"),
                exception.getMessage());
    }

    @Test
    void startsNextGenerationPbtWhileAnOlderCheckerIsStillRunning(@TempDir Path directory)
            throws Exception {
        Assumptions.assumeTrue(Runtime.getRuntime().availableProcessors() >= 2);
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        corpus.store(InputKind.EXPRESSION, new byte[] {0}, GenerationMetadata.generated(0, 0, 0));
        corpus.store(InputKind.EXPRESSION, new byte[] {1, 2}, GenerationMetadata.generated(0, 0, 0));
        corpus.store(InputKind.EXPRESSION, new byte[] {2, 3, 4}, GenerationMetadata.generated(0, 0, 0));
        var base = generationalConfig(6);
        var config = new FuzzTlaConfig(
                base.generatedKind(), base.generator(), base.workflow(), base.pbt(),
                new MutatorConfig(MutatorConfig.DEFAULT_ENABLED, 3, 2.0 / 3.0, 1, Map.of(MutationOperator.INSERT, 1),
                        base.mutator().gate()),
                base.libraries());
        var checkerEntered = new CountDownLatch(1);
        var releaseChecker = new CountDownLatch(1);
        var lookaheadStarted = new CountDownLatch(1);
        var held = new AtomicBoolean();
        Generator<TlaEx> delayed = draw -> {
            var marker = draw.drawByte();
            var thread = Thread.currentThread().getName();
            try {
                if (thread.startsWith("fuzztla-tlc-") && marker == 0
                        && held.compareAndSet(false, true)) {
                    checkerEntered.countDown();
                    if (!releaseChecker.await(30, TimeUnit.SECONDS)) {
                        throw new AssertionError("checker was not released");
                    }
                }
                if (thread.startsWith("fuzztla-input-")) {
                    if (!checkerEntered.await(30, TimeUnit.SECONDS)) {
                        throw new AssertionError("older checker did not start");
                    }
                    lookaheadStarted.countDown();
                }
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new AssertionError(exception);
            }
            return BY_LENGTH.generate(draw);
        };

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var run = executor.submit(() -> runner(config, delayed).run(corpus, RunMode.CONTINUE, 2));
            try {
                assertTrue(checkerEntered.await(30, TimeUnit.SECONDS));
                assertTrue(lookaheadStarted.await(30, TimeUnit.SECONDS));
                assertFalse(run.isDone(), "the older checker must still be running");
            } finally {
                releaseChecker.countDown();
            }
            assertEquals(WorkflowRunSummary.StopReason.COMPLETED,
                    run.get(60, TimeUnit.SECONDS).stopReason());
        }
    }

    @Test
    void parserCapacityStopsGracefullyAndLeavesUpstreamInputs(@TempDir Path directory)
            throws Exception {
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        var config = config(5, 5, 0, 16);
        var unbound = new TlaTypedScopeUncheckedBuilder()
                .name("missing", TlaTypes.BOOL);
        Generator<TlaEx> generator = _ -> unbound;
        var runner = runner(config, generator);
        for (var candidate = 0; candidate < 5; candidate++) {
            corpus.store(InputKind.EXPRESSION, new byte[] {(byte) candidate}, ADMITTED);
        }

        var first = runner.run(
                corpus, RunMode.CONTINUE, Math.min(2, Runtime.getRuntime().availableProcessors()));
        var second = runner.run(corpus, RunMode.CONTINUE, 1);

        assertEquals(WorkflowRunSummary.StopReason.CAPACITY_REACHED, first.stopReason());
        assertEquals(0, first.corpus().processedEntries(CorpusStage.PARSER));
        assertTrue(first.corpus().pendingEntries(CorpusStage.PARSER) > 0);
        assertEquals(WorkflowRunSummary.StopReason.CAPACITY_REACHED, second.stopReason());
        assertEquals(first.corpus().totalEntries(), second.corpus().totalEntries());
        assertEquals(first.corpus().pendingEntries(CorpusStage.PARSER), second.corpus().pendingEntries(CorpusStage.PARSER));
    }

    @Test
    void parserPassesDoNotConsumeRetainedResultCapacity(@TempDir Path directory)
            throws Exception {
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        var config = config(4, 4, 1, 16);
        var expression = IrGenerators.expressions(config.generator()).generate(new byte[0]);
        Generator<TlaEx> constant = _ -> expression;
        for (var value = 0; value < 4; value++) {
            corpus.store(InputKind.EXPRESSION, new byte[] {(byte) value}, ADMITTED);
        }

        var summary = runner(config, constant).run(
                corpus,
                RunMode.CONTINUE,
                Math.min(2, Runtime.getRuntime().availableProcessors()));

        assertEquals(WorkflowRunSummary.StopReason.COMPLETED, summary.stopReason());
        assertEquals(4, summary.stage(CorpusStage.PARSER).count(CorpusVerdict.PASS));
        assertEquals(0, summary.corpus().resultEntries(CorpusStage.PARSER));
        assertEquals(4, summary.corpus().counts(CorpusStage.TLC).count(CorpusVerdict.PASS));
        assertEquals(4, summary.corpus().counts(CorpusStage.APALACHE).count(CorpusVerdict.PASS));
        assertEquals(4, summary.corpus().counts(CorpusStage.AGGREGATOR).count(CorpusVerdict.PASS));
        assertEquals(0, summary.corpus().resultEntries(CorpusStage.TLC));
        assertEquals(0, summary.corpus().resultEntries(CorpusStage.APALACHE));
    }

    @Test
    void fullTlcResultCapacityDoesNotBlockParserFailures(@TempDir Path directory)
            throws Exception {
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        var config = new FuzzTlaConfig(
                InputKind.EXPRESSION,
                IrGenerationConfig.defaults(),
                new WorkflowConfig(
                        2,
                        InputStageConfig.of(2),
                        new ParserStageConfig(2, 10),
                        checkers(new CheckerStageConfig(0, 10, 512, 1), new CheckerStageConfig(2, 10, 512, 1))),
                new PbtConfig(16, 10, 2.0, 1.5), MutatorConfig.defaults(), OperatorLibraryConfig.empty());
        var unbound = new TlaTypedScopeUncheckedBuilder()
                .name("missing", TlaTypes.BOOL);
        Generator<TlaEx> generator = _ -> unbound;
        corpus.store(InputKind.EXPRESSION, new byte[] {0}, ADMITTED);
        corpus.store(InputKind.EXPRESSION, new byte[] {1}, ADMITTED);

        var summary = runner(config, generator).run(corpus, RunMode.CONTINUE, 1);

        assertEquals(WorkflowRunSummary.StopReason.COMPLETED, summary.stopReason());
        assertEquals(2, summary.stage(CorpusStage.PARSER).count(CorpusVerdict.FAIL));
        assertEquals(0, summary.corpus().pendingEntries(CorpusStage.PARSER));
        assertEquals(0, summary.corpus().processedEntries(CorpusStage.TLC));
    }

    @Test
    void identifiesAndPreservesAnInputThatCrashesParserPreparation(@TempDir Path directory)
            throws Exception {
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        var config = config(1, 1, 1, 0);
        var input = new byte[0];
        corpus.store(InputKind.EXPRESSION, input, ADMITTED);
        var source = corpus.inputPath(input);
        var delegate = IrGenerators.expressions(config.generator());
        Generator<TlaEx> overflowInParser = payload -> {
            if (Thread.currentThread().getName().startsWith("fuzztla-parser-")) {
                throw new StackOverflowError("parser preparation overflow");
            }
            return delegate.generate(payload);
        };

        var failure = assertThrows(
                WorkflowException.class,
                () -> runner(config, overflowInParser).run(corpus, RunMode.CONTINUE, 1));

        var candidate = corpus.resolve(CorpusPath.GENERATOR_CRASH).resolve(source.getFileName());
        var reportName = source.getFileName()
                .toString()
                .replace(".cbor", CorpusDirectory.CRASH_REPORT_EXTENSION);
        var report = corpus.resolve(CorpusPath.GENERATOR_CRASH).resolve(reportName);
        assertTrue(failure.getMessage().contains(source.toString()));
        assertTrue(failure.getMessage().contains(candidate.toString()));
        assertTrue(Files.readString(report)
                .contains("StackOverflowError: parser preparation overflow"));
        assertEquals(1, corpus.recoverAndValidate(CorpusEntryValidator.NONE).totalEntries());
        assertTrue(corpus.readRunStatistics().stageElapsedNanos(CorpusStage.PARSER) > 0);
        assertTrue(corpus.readRunStatistics().totalElapsedNanos() > 0);
    }

    @Test
    void runsEachStoredInputThroughTheDecoderItsKindNames(@TempDir Path directory)
            throws Exception {
        var corpus = CorpusDirectory.initialize(
                directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        corpus.store(InputKind.EXPRESSION, new byte[] {0}, ADMITTED);
        corpus.store(InputKind.MODULE, new byte[0], ADMITTED);
        var config = new FuzzTlaConfig(
                InputKind.EXPRESSION,
                IrGenerationConfig.defaults(),
                new WorkflowConfig(
                        2,
                        InputStageConfig.of(2),
                        new ParserStageConfig(2, 10),
                        checkers(new CheckerStageConfig(2, 10, 512, 1), new CheckerStageConfig(2, 10, 512, 1))),
                new PbtConfig(4, 10, 2.0, 1.5), MutatorConfig.defaults(), OperatorLibraryConfig.empty());

        var summary = new WorkflowRunner(config.withTechnique(Technique.PBT)).run(corpus, RunMode.CONTINUE, 1);

        assertEquals(WorkflowRunSummary.StopReason.COMPLETED, summary.stopReason());
        assertEquals(2, summary.stage(CorpusStage.PARSER).count(CorpusVerdict.PASS));
        assertEquals(2, summary.corpus().totalEntries());
    }

    /**
     * Only a continued run extends a corpus that is not fresh, and it marks the corpus; the check
     * runs under the lock, so it holds whatever the command checked before (ADR 0026).
     */
    @Test
    void onlyAContinuedRunExtendsACorpusThatIsNotFresh(@TempDir Path directory) throws Exception {
        var corpus = CorpusDirectory.initialize(
                directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        corpus.store(InputKind.EXPRESSION, new byte[] {0}, ADMITTED);
        var runner = new WorkflowRunner(config(1, 1, 1, 4).withTechnique(Technique.PBT));
        var mark = corpus.resolve(CorpusPath.NOT_REPRODUCIBLE);

        var refused = assertThrows(WorkflowException.class, () -> runner.run(corpus, RunMode.FRESH, 1));
        assertTrue(refused.getMessage().contains("has been run before"), refused.getMessage());
        assertFalse(Files.exists(mark));

        runner.run(corpus, RunMode.CONTINUE, 1);
        assertEquals(1, Files.readAllLines(mark).size());
    }

    @Test
    void rejectsMoreTlcWorkersThanTheSharedCpuBudget(@TempDir Path directory)
            throws Exception {
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        var config = new FuzzTlaConfig(
                InputKind.EXPRESSION,
                IrGenerationConfig.defaults(),
                new WorkflowConfig(
                        0,
                        InputStageConfig.of(0),
                        new ParserStageConfig(0, 10),
                        checkers(new CheckerStageConfig(0, 10, 512, 2), new CheckerStageConfig(0, 10, 512, 1))),
                new PbtConfig(0, 10, 2.0, 1.5), MutatorConfig.defaults(), OperatorLibraryConfig.empty());

        var failure = assertThrows(
                WorkflowException.class,
                () -> new WorkflowRunner(config.withTechnique(Technique.PBT)).run(corpus, RunMode.FRESH, 1));

        assertTrue(failure.getMessage().contains("workflow.tlc.workers"));
        assertTrue(failure.getMessage().contains("--max-cpus"));
    }

    @Test
    void rejectsMoreApalacheWorkersThanTheSharedCpuBudget(@TempDir Path directory)
            throws Exception {
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        var config = new FuzzTlaConfig(
                InputKind.EXPRESSION,
                IrGenerationConfig.defaults(),
                new WorkflowConfig(
                        0,
                        InputStageConfig.of(0),
                        new ParserStageConfig(0, 10),
                        checkers(new CheckerStageConfig(0, 10, 512, 1), new CheckerStageConfig(0, 10, 512, 2))),
                new PbtConfig(0, 10, 2.0, 1.5), MutatorConfig.defaults(), OperatorLibraryConfig.empty());

        var failure = assertThrows(
                WorkflowException.class,
                () -> new WorkflowRunner(config.withTechnique(Technique.PBT)).run(corpus, RunMode.FRESH, 1));

        assertTrue(failure.getMessage().contains("workflow.apalache.workers"));
        assertTrue(failure.getMessage().contains("--max-cpus"));
    }

    @Test
    void tlcCapacityStopsGracefullyAndLeavesItsInput(@TempDir Path directory)
            throws Exception {
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        var config = new FuzzTlaConfig(
                InputKind.EXPRESSION,
                IrGenerationConfig.defaults(),
                new WorkflowConfig(
                        1,
                        InputStageConfig.of(1),
                        new ParserStageConfig(1, 10),
                        checkers(new CheckerStageConfig(0, 10, 512, 1), new CheckerStageConfig(1, 10, 512, 1))),
                new PbtConfig(16, 10, 2.0, 1.5), MutatorConfig.defaults(), OperatorLibraryConfig.empty());
        var generator = IrGenerators.expressions(config.generator());
        Path source = null;
        for (var candidate = 0; source == null; candidate++) {
            var input = new byte[] {(byte) candidate};
            try {
                generator.generate(input);
                corpus.store(InputKind.EXPRESSION, input, ADMITTED);
                source = corpus.inputPath(input);
            } catch (InputRejectedException ignored) {
                // Find one accepted deterministic input.
            }
        }
        var parserPass = corpus.completeParser(
                source,
                new StageResult(CorpusVerdict.PASS, Instant.ofEpochSecond(1), Instant.ofEpochSecond(2)));
        var tlcInput = corpus.resolve(CorpusPath.TLC_INPUT).resolve(parserPass.getFileName());
        corpus.fanOutParserPass(parserPass);

        var summary = new WorkflowRunner(config.withTechnique(Technique.PBT)).run(corpus, RunMode.CONTINUE, 1);

        assertEquals(WorkflowRunSummary.StopReason.CAPACITY_REACHED, summary.stopReason());
        assertEquals(1, summary.corpus().pendingEntries(CorpusStage.TLC));
        assertTrue(Files.exists(tlcInput));
    }

    @Test
    void apalacheCapacityStopsGracefullyAndLeavesItsInput(@TempDir Path directory)
            throws Exception {
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        var config = new FuzzTlaConfig(
                InputKind.EXPRESSION,
                IrGenerationConfig.defaults(),
                new WorkflowConfig(
                        1,
                        InputStageConfig.of(1),
                        new ParserStageConfig(1, 10),
                        checkers(new CheckerStageConfig(1, 10, 512, 1), new CheckerStageConfig(0, 10, 512, 1))),
                new PbtConfig(16, 10, 2.0, 1.5), MutatorConfig.defaults(), OperatorLibraryConfig.empty());
        var generator = IrGenerators.expressions(config.generator());
        Path source = null;
        for (var candidate = 0; source == null; candidate++) {
            var input = new byte[] {(byte) candidate};
            try {
                generator.generate(input);
                corpus.store(InputKind.EXPRESSION, input, ADMITTED);
                source = corpus.inputPath(input);
            } catch (InputRejectedException ignored) {
                // Find one accepted deterministic input.
            }
        }
        var parserPass = corpus.completeParser(
                source,
                new StageResult(CorpusVerdict.PASS, Instant.ofEpochSecond(1), Instant.ofEpochSecond(2)));
        var apalacheInput =
                corpus.resolve(CorpusPath.APALACHE_INPUT).resolve(parserPass.getFileName());
        corpus.fanOutParserPass(parserPass);

        var summary = new WorkflowRunner(config.withTechnique(Technique.PBT)).run(corpus, RunMode.CONTINUE, 1);

        assertEquals(WorkflowRunSummary.StopReason.CAPACITY_REACHED, summary.stopReason());
        assertEquals(1, summary.corpus().pendingEntries(CorpusStage.APALACHE));
        assertTrue(Files.exists(apalacheInput));
    }

    @Test
    void concurrentTlcWorkersFillTheLastAvailableResultSlot(@TempDir Path directory)
            throws Exception {
        var corpus = CorpusDirectory.initialize(directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
        var config = new FuzzTlaConfig(
                InputKind.EXPRESSION,
                IrGenerationConfig.defaults(),
                new WorkflowConfig(
                        2,
                        InputStageConfig.of(2),
                        new ParserStageConfig(2, 10),
                        checkers(new CheckerStageConfig(1, 10, 512, 1), new CheckerStageConfig(2, 10, 512, 1))),
                new PbtConfig(16, 10, 2.0, 1.5), MutatorConfig.defaults(), OperatorLibraryConfig.empty());
        var expression = IrGenerators.expressions(config.generator()).generate(new byte[0]);
        Generator<TlaEx> generator = _ -> expression;
        for (var value = 0; value < 2; value++) {
            var payload = new byte[] {(byte) value};
            corpus.store(InputKind.EXPRESSION, payload, ADMITTED);
            var parserPass = corpus.completeParser(
                corpus.inputPath(payload),
                new StageResult(CorpusVerdict.PASS, Instant.ofEpochSecond(1), Instant.ofEpochSecond(2)));
            corpus.fanOutParserPass(parserPass);
        }

        var summary = runner(config, generator).run(
                corpus,
                RunMode.CONTINUE,
                Math.min(2, Runtime.getRuntime().availableProcessors()));

        assertEquals(WorkflowRunSummary.StopReason.CAPACITY_REACHED, summary.stopReason());
        assertEquals(1, summary.corpus().processedEntries(CorpusStage.TLC));
        assertEquals(1, summary.corpus().pendingEntries(CorpusStage.TLC));
    }

    private WorkflowRunner runner(FuzzTlaConfig config, Generator<TlaEx> expressions)
            throws WorkflowException {
        return new WorkflowRunner(
                config.withTechnique(Technique.PBT),
                SpecDecoders.of(config.generator()).replacingExpressions(expressions));
    }

    /** Decodes every input to {@code n = n} for its length n, so only length changes change the module. */
    private static final Generator<TlaEx> BY_LENGTH = draw -> {
        var builder = new TlaTypedScopeUncheckedBuilder();
        return builder.eql(builder.integer(draw.remaining()), builder.integer(draw.remaining()));
    };

    /**
     * Generations of four entries, all agreeing entries kept, half of each generation mutated by
     * insertion. Expression inputs are always shallow, so no shallow pattern is enabled.
     */
    private FuzzTlaConfig generationalConfig(int total) {
        var base = config(total, total, total, 8);
        return new FuzzTlaConfig(
                base.generatedKind(),
                base.generator(),
                base.workflow(),
                new PbtConfig(8, 1, 2.0, 1.5),
                new MutatorConfig(
                        MutatorConfig.DEFAULT_ENABLED, 4, 0.5, 1, Map.of(MutationOperator.INSERT, 1), new QualityGateConfig(1.0, Set.of(), 0, false)),
                base.libraries());
    }

    private static FuzzTlaConfig withGenerationSize(FuzzTlaConfig base, int generationSize) {
        var mutator = base.mutator();
        return new FuzzTlaConfig(
                base.generatedKind(),
                base.generator(),
                base.workflow(),
                base.pbt(),
                new MutatorConfig(
                        mutator.enabled(),
                        generationSize,
                        mutator.feedbackRatio(),
                        mutator.maximumEdits(),
                        mutator.weights(),
                        mutator.gate()),
                base.libraries());
    }

    /** {@code base} generating graph inputs, checked by TLC alone. */
    private static FuzzTlaConfig graphConfig(FuzzTlaConfig base) {
        return new FuzzTlaConfig(InputKind.GRAPH, base.generator(),
                base.workflow().withEnabledCheckers(CheckerSet.of(CorpusStage.TLC)),
                base.pbt(), base.mutator(), base.libraries(), base.metamorphic());
    }

    /** Checker limits of a test that enables neither TLC-n nor the generic checker, which take TLC's limits. */
    private static Map<CorpusStage, CheckerStageConfig> checkers(CheckerStageConfig tlc, CheckerStageConfig apalache) {
        return Map.of(CorpusStage.TLC, tlc, CorpusStage.TLCN, tlc, CorpusStage.APALACHE, apalache,
                CorpusStage.GENERIC, tlc);
    }

    /** TLC-n's workers in {@link #config}; a run with TLC-n needs at least this many CPUs. */
    private static final int TLCN_WORKERS = 2;

    private FuzzTlaConfig config(
            int total, int inputs, int parser, int maximumInputBytes) {
        return new FuzzTlaConfig(
                InputKind.EXPRESSION,
                IrGenerationConfig.defaults(),
                new WorkflowConfig(
                        total,
                        InputStageConfig.of(inputs),
                        new ParserStageConfig(parser, 10),
                        Map.of(
                                CorpusStage.TLC,
                                new CheckerStageConfig(total, 10, 512, 1),
                                CorpusStage.TLCN,
                                new CheckerStageConfig(total, 10, 512, TLCN_WORKERS),
                                CorpusStage.APALACHE,
                                new CheckerStageConfig(total, 10, 512, 1),
                                CorpusStage.GENERIC,
                                new CheckerStageConfig(total, 10, 512, 1))),
                new PbtConfig(maximumInputBytes, 10, 2.0, 1.5), MutatorConfig.defaults(), OperatorLibraryConfig.empty());
    }

}
