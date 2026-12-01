package io.github.tlaplus.hardening.workflow;

import io.github.tlaplus.hardening.common.ArchRole;
import io.github.tlaplus.hardening.common.Diagnostics;
import io.github.tlaplus.hardening.common.Key;
import io.github.tlaplus.hardening.common.Role;
import io.github.tlaplus.hardening.config.FuzzTlaConfig;
import io.github.tlaplus.hardening.config.GenericErrors;
import io.github.tlaplus.hardening.config.MetamorphicConfig;
import io.github.tlaplus.hardening.corpus.CheckingPolicy;
import io.github.tlaplus.hardening.corpus.CorpusDirectory;
import io.github.tlaplus.hardening.corpus.CorpusEntryValidator;
import io.github.tlaplus.hardening.corpus.CorpusEnvelope;
import io.github.tlaplus.hardening.corpus.CorpusException;
import io.github.tlaplus.hardening.corpus.CorpusInventory;
import io.github.tlaplus.hardening.corpus.CorpusStage;
import io.github.tlaplus.hardening.corpus.EntryOrigin;
import io.github.tlaplus.hardening.corpus.Technique;
import io.github.tlaplus.hardening.gen.InputRejectedException;
import io.github.tlaplus.hardening.signature.KnownDefectDatabase;
import io.github.tlaplus.hardening.signature.KnownDefectDatabaseException;
import io.github.tlaplus.hardening.workflow.execution.ElapsedTimeAccumulator;
import io.github.tlaplus.hardening.workflow.execution.GeneratorSummary;
import io.github.tlaplus.hardening.workflow.execution.StageVerdictSummary;
import io.github.tlaplus.hardening.workflow.execution.WorkflowMetrics;
import io.github.tlaplus.hardening.workflow.execution.WorkflowProgressMonitor;
import io.github.tlaplus.hardening.workflow.spec.PredictedOutcomes;
import io.github.tlaplus.hardening.workflow.spec.SpecDecoders;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * Runs generation, parsing, TLC, Apalache, conformance aggregation and the quality gate under one
 * CPU budget.
 *
 * <p>This class owns one invocation's life cycle: it checks the limits, locks and recovers the
 * corpus, runs the {@link GenerationLoop}, reports progress, and saves the statistics on exit.
 */
@ArchRole(Role.FACADE)
@Key
public final class WorkflowRunner {
    private static final Duration PROGRESS_UPDATE_INTERVAL = Duration.ofSeconds(1);

    private final StageGraph.Setup setup;
    private final OccupancyLimits limits;
    private final Technique technique;
    private final CheckingPolicy checking;
    private final RetiredEntrySample retired;

    /**
     * Runs the technique of {@code config}, {@code [workflow] technique} (ADR 0025 §1), and decodes
     * every corpus entry at startup.
     */
    public WorkflowRunner(FuzzTlaConfig config) throws WorkflowException {
        this(config, RetiredEntrySample.ALL);
    }

    /** Runs as {@link #WorkflowRunner(FuzzTlaConfig)}, decoding only {@code retired} of the retired entries. */
    public WorkflowRunner(FuzzTlaConfig config, RetiredEntrySample retired) throws WorkflowException {
        this(config, SpecDecoders.prepare(Objects.requireNonNull(config, "config"), config.workflow().technique()),
                retired);
    }

    WorkflowRunner(FuzzTlaConfig config, SpecDecoders decoders) throws WorkflowException {
        this(config, decoders, RetiredEntrySample.ALL);
    }

    /** Reads the configured known-defect databases before any corpus is locked. */
    WorkflowRunner(FuzzTlaConfig config, SpecDecoders decoders, RetiredEntrySample retired)
            throws WorkflowException {
        Objects.requireNonNull(config, "config");
        this.retired = Objects.requireNonNull(retired, "retired");
        this.technique = config.workflow().technique();
        if (!technique.generates(config.generatedKind())) {
            throw new WorkflowException("this corpus runs " + technique.encodedName() + ", which does not generate "
                    + config.generatedKind().encodedName() + " inputs: set [generator] kind to one it generates");
        }
        checking = CheckingPolicy.of(technique, config.workflow().enabledCheckers(), new PredictedOutcomes(decoders),
                exitStatusOnly(config));
        final KnownDefectDatabase knownDefects;
        try {
            knownDefects = KnownDefectDatabase.load(config.workflow().inputs().knownDefects());
        } catch (KnownDefectDatabaseException exception) {
            throw new WorkflowException(
                    "invalid known-defect database: " + exception.getMessage(), exception);
        }
        // Only a metamorphic run adopts; another technique ignores [metamorphic].
        var adoption = technique == Technique.MT
                ? config.metamorphic().adoption()
                : new MetamorphicConfig.Adoption(Optional.empty(), 0.0);
        setup = new StageGraph.Setup(config, decoders, knownDefects, checking.checkers(), adoption);
        limits = new OccupancyLimits(config.workflow(), checking.checkers());
    }

    /** Runs the workflow with the generator seed of {@code [seeds]}; see {@link RunMode}. */
    public WorkflowRunSummary run(CorpusDirectory corpus, RunMode mode, int maximumCpus)
            throws IOException, CorpusException, WorkflowException {
        return runInternal(corpus, mode, maximumCpus, null);
    }

    /**
     * Runs the workflow while reporting progress immediately, once per second, and after workers
     * stop. Listener calls never overlap; a listener exception disables further reporting without
     * stopping the workflow.
     */
    public WorkflowRunSummary run(
            CorpusDirectory corpus,
            RunMode mode,
            int maximumCpus,
            Consumer<WorkflowProgress> progressListener)
            throws IOException, CorpusException, WorkflowException {
        return runInternal(
                corpus,
                mode,
                maximumCpus,
                Objects.requireNonNull(progressListener, "progressListener"));
    }

    private WorkflowRunSummary runInternal(
            CorpusDirectory corpus,
            RunMode mode,
            int maximumCpus,
            Consumer<WorkflowProgress> progressListener)
            throws IOException, CorpusException, WorkflowException {
        var invocationElapsed = new ElapsedTimeAccumulator();
        invocationElapsed.start();
        Objects.requireNonNull(corpus, "corpus");
        Objects.requireNonNull(mode, "mode");
        limits.requireCpus(maximumCpus);
        var invocation = new StageGraph.Invocation(corpus, technique, setup.config().seeds().generator(), maximumCpus,
                CorpusTools.apalache(setup.config()));
        requireAdoptableBase();
        CheckerBackends.requireRunnable(setup.config());

        try (var corpusLock = corpus.acquireExclusiveLock()) {
            requireRunnable(corpus, mode);
            var initial = corpus.recoverAndValidate(entryValidator(), checking, maximumCpus);
            limits.requireWithin(initial);
            var metrics = new WorkflowMetrics(corpus.readRunStatistics(), initial.totalEntries());
            var statistics = new RunStatisticsOnExit(corpus, metrics, invocationElapsed);
            StageRunResult result;
            try (statistics; var scratch = corpus.createScratch()) {
                result = runStages(
                        invocation,
                        new StageGraph.Startup(initial, metrics, scratch),
                        invocationElapsed,
                        progressListener);
            }
            return result.summary(statistics.totalElapsed(), maximumEntries());
        }
    }

    /**
     * Refuses a fresh-only run of a corpus that an earlier run has written, and marks a continued
     * one as not reproducible (ADR 0026). The caller holds the corpus lock.
     */
    private static void requireRunnable(CorpusDirectory corpus, RunMode mode)
            throws IOException, CorpusException, WorkflowException {
        if (corpus.isFresh()) {
            return;
        }
        if (mode == RunMode.FRESH) {
            throw new WorkflowException(
                    "the corpus has been run before; only a continued run may extend it, which marks it not reproducible");
        }
        corpus.markNotReproducible(Instant.now());
    }

    /** Requires the base corpus of an adoption to decode its entries as this run would. */
    private void requireAdoptableBase() throws IOException, CorpusException, WorkflowException {
        var base = setup.adoption().baseCorpus();
        if (base.isPresent()) {
            AdoptableBase.require(base.get(), setup.config().generator(), setup.decoders().libraryManifest(),
                    setup.decoders().guardManifest());
        }
    }

    private StageRunResult runStages(
            StageGraph.Invocation invocation,
            StageGraph.Startup startup,
            ElapsedTimeAccumulator invocationElapsed,
            Consumer<WorkflowProgress> progressListener)
            throws IOException, CorpusException, WorkflowException {
        var generations = new GenerationLoop(setup, invocation, startup, limits);
        var metrics = startup.metrics();
        var phase = new AtomicReference<>(WorkflowProgress.Phase.RUNNING);
        try (var progress = progressListener == null
                ? null
                : WorkflowProgressMonitor.start(
                        PROGRESS_UPDATE_INTERVAL,
                        () -> progressSnapshot(
                                phase.get(),
                                generations.current(),
                                invocation.seed(),
                                metrics,
                                invocationElapsed),
                        progressListener)) {
            var stopReason = generations.run();
            phase.set(WorkflowProgress.Phase.FINALIZING);
            // This run decoded every entry it admitted, so the final pass need not decode them again.
            var result = invocation.corpus().recoverAndValidate(
                    WorkflowRunner::requireGeneration, checking, invocation.maximumCpus());
            var finalSummaries = new EnumMap<CorpusStage, StageVerdictSummary>(CorpusStage.class);
            for (var stage : CorpusStage.values()) {
                finalSummaries.put(stage, StageGraph.summary(result, stage, metrics));
            }
            return new StageRunResult(
                    stopReason, metrics.generator().summary(invocation.seed()), finalSummaries, result);
        }
    }

    private WorkflowProgress progressSnapshot(
            WorkflowProgress.Phase phase,
            GenerationLoop.Generation generation,
            long seed,
            WorkflowMetrics metrics,
            ElapsedTimeAccumulator invocationElapsed) {
        var generatorSummary = metrics.generator().summary(seed);
        var graph = generation.graph();
        var stages = graph.summaries();
        var admitted = graph.progress().admittedByOrigin();
        var entries = new CorpusEntryCounts(
                EntryOrigin.sized(admitted),
                admitted.getOrDefault(EntryOrigin.REPLAY, 0L),
                maximumEntries());
        var backlog = graph.backlog();
        backlog.replaceAll((stage, pending) -> Math.min(pending, entries.total()));
        return new WorkflowProgress(
                phase,
                generation.number(),
                generatorSummary,
                stages,
                backlog,
                entries,
                metrics.totalElapsed(invocationElapsed.elapsed()));
    }

    /**
     * Returns the policy that decides whether a stored input is still usable. Each entry selects
     * its own decoder; {@code generator.kind} only selects what the input stage adds to the corpus.
     * Every entry must record the generation that admitted it (ADR 0010). A retired entry is
     * decoded only when {@link #retired} selects it (ADR 0031).
     */
    private CorpusEntryValidator entryValidator() {
        return (entry, envelope) -> {
            requireGeneration(entry, envelope);
            if (!retired.decodes(envelope)) {
                return;
            }
            try {
                setup.decoders().decode(envelope.corpusInput());
            } catch (InputRejectedException exception) {
                throw new CorpusException(
                        "corpus entry is rejected: "
                                + entry
                                + ": "
                                + Diagnostics.message(exception),
                        exception);
            }
        };
    }

    /** Returns {@code workflow.max_entries}, which bounds every entry but the replays (ADR 0034 §6). */
    private long maximumEntries() {
        return setup.config().workflow().maximumEntries();
    }

    /** Requires an entry to record the generation that admitted it (ADR 0010). */
    private static void requireGeneration(Path entry, CorpusEnvelope envelope) throws CorpusException {
        if (envelope.generation().filter(metadata -> metadata.generation().isPresent()).isEmpty()) {
            throw new CorpusException("corpus entry records no generation: " + entry);
        }
    }

    private record StageRunResult(
            WorkflowRunSummary.StopReason stopReason,
            GeneratorSummary generator,
            Map<CorpusStage, StageVerdictSummary> stages,
            CorpusInventory corpus) {
        WorkflowRunSummary summary(Duration totalElapsed, long maximumEntries) {
            var entries = new CorpusEntryCounts(
                    corpus.sizedEntries(), corpus.totalEntries() - corpus.sizedEntries(), maximumEntries);
            return new WorkflowRunSummary(stopReason, generator, stages, corpus, entries, totalElapsed);
        }
    }

    /** Returns the checkers the aggregator compares by exit status alone (ADR 0033 §7). */
    private static Set<CorpusStage> exitStatusOnly(FuzzTlaConfig config) {
        var generic = config.workflow().enabledCheckers().contains(CorpusStage.GENERIC)
                && config.tools().generic().map(checker -> checker.capabilities().errors() == GenericErrors.NONZERO).orElse(false);
        return generic ? Set.of(CorpusStage.GENERIC) : Set.of();
    }
}
