package io.github.tlaplus.hardening.workflow.generic;

import io.github.tlaplus.hardening.common.ArchRole;
import io.github.tlaplus.hardening.common.Diagnostics;
import io.github.tlaplus.hardening.common.FileTrees;
import io.github.tlaplus.hardening.common.Key;
import io.github.tlaplus.hardening.common.Preconditions;
import io.github.tlaplus.hardening.common.Role;
import io.github.tlaplus.hardening.config.CheckerStageConfig;
import io.github.tlaplus.hardening.config.GenericCheckerConfig;
import io.github.tlaplus.hardening.config.GenericPlaceholder;
import io.github.tlaplus.hardening.corpus.CorpusStage;
import io.github.tlaplus.hardening.workflow.WorkflowException;
import io.github.tlaplus.hardening.workflow.apalache.ApalacheIrJson;
import io.github.tlaplus.hardening.workflow.spec.SpecArtifact;
import io.github.tlaplus.hardening.workflow.spec.SpecText;
import io.github.tlaplus.hardening.workflow.tool.PropertyRunsVerdict;
import io.github.tlaplus.hardening.workflow.tool.ToolBackend;
import io.github.tlaplus.hardening.workflow.tool.ToolWorker;
import io.github.tlaplus.hardening.workflow.worker.MemoryScope;
import io.github.tlaplus.hardening.workflow.worker.OneShotTool;
import io.github.tlaplus.hardening.workflow.worker.StageOutcome;
import io.github.tlaplus.hardening.workflow.worker.StandardModuleResources;
import io.github.tlaplus.hardening.workflow.worker.ToolInput;
import io.github.tlaplus.hardening.workflow.worker.ToolResult;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.Semaphore;
import java.util.function.Function;

/**
 * Runs the generic checker of ADR 0033 as one native process per input, the lifecycle {@link
 * ToolBackend} describes for TLC, but without a JVM. Each invocation gets a fresh working directory
 * with the module, its configuration file, the bundled modules every generated module extends, and
 * the {@link GenericLibraryModules} that TLC reads from its class path; the directory is removed
 * afterwards. A metamorphic module whose properties are checked apart takes up to three
 * invocations, which {@link PropertyRunsVerdict} folds into one result.
 *
 * <p>Unless {@code max_heap_mb} is 0, each invocation runs in a {@link MemoryScope} of that many
 * megabytes, so a tool that exhausts memory crashes alone instead of starving the host (ADR 0033 §9).
 *
 * <p>When the arguments name {@code {cache}}, each invocation also holds one of the persistent
 * {@link GenericCacheSlots} for its duration.
 *
 * <p>A tool with a prepare phase gets two processes per invocation in the same working directory
 * and cache slot: the prepare, and the run if the prepare exits 0. Otherwise the prepare's exit
 * status is the result. With {@code run_workers}, a run phase waits for one of that many permits
 * shared by the stage, for example to keep one GPU to one run while builds proceed in parallel.
 * Each phase has the stage's timeout; the wait has none.
 */
@ArchRole(Role.ADAPTER)
@Key
public final class GenericCheckerBackend implements ToolBackend {
    /**
     * The bundled modules a generated module extends and a compatible tool may lack: Manyan resolves
     * neither (ADR 0033, probe P1). Integers is left to the tool.
     */
    static final List<String> BUNDLED_MODULES = List.of("Apalache.tla", "Variants.tla");

    /** The modules a tool without the Apalache capability gets no {@code EXTENDS} of (ADR 0033 §8). */
    static final List<String> APALACHE_MODULES = List.of("Apalache", "Variants");

    /**
     * What the run provides to the backend: the stage's scratch directory, the CPUs the stage may
     * reserve, and the library modules of the generated modules.
     */
    public record Resources(Path scratchDirectory, int maximumCpus, GenericLibraryModules libraryModules) {
        public Resources {
            Objects.requireNonNull(scratchDirectory, "scratchDirectory");
            Objects.requireNonNull(libraryModules, "libraryModules");
        }
    }

    private final int maximumCpus;
    private final CorpusStage stage;
    private final CheckerStageConfig config;
    private final GenericCheckerConfig checker;
    private final GenericConvention convention;
    private final GenericConvention.Classifier classifier;
    private final Path scratchDirectory;
    private final GenericLibraryModules libraryModules;
    private final Optional<MemoryScope> memory;
    private final Optional<GenericCacheSlots> caches;
    private final Optional<Semaphore> runs;

    public GenericCheckerBackend(
            CorpusStage stage, CheckerStageConfig config, GenericCheckerConfig checker, Path scratchDirectory) {
        this(stage, config, checker, new Resources(scratchDirectory, config.workers(), GenericLibraryModules.none()));
    }

    public GenericCheckerBackend(CorpusStage stage, CheckerStageConfig config, GenericCheckerConfig checker,
                                 Resources resources) {
        Preconditions.require(resources.maximumCpus() >= config.workers(), "workers exceeds maximum CPUs");
        this.maximumCpus = resources.maximumCpus();
        this.stage = Objects.requireNonNull(stage, "stage");
        this.config = Objects.requireNonNull(config, "config");
        Preconditions.requirePositive(config.workers(), "workers");
        this.checker = Objects.requireNonNull(checker, "checker");
        this.convention = GenericConvention.of(checker.compatibility());
        this.classifier = convention.classifier(checker.capabilities().errors());
        this.scratchDirectory = resources.scratchDirectory();
        this.libraryModules = resources.libraryModules();
        this.memory = MemoryScope.of(config.maximumHeapMegabytes());
        this.caches = checker.names(GenericPlaceholder.CACHE) ? Optional.of(GenericCacheSlots.of(checker)) : Optional.empty();
        this.runs = checker.command().phases().runWorkers().map(limit -> new Semaphore(limit, true));
    }

    /**
     * Fails unless the memory limit of {@code config} can be applied on this host, so a run that
     * cannot bound the tool stops before it starts rather than misreading every invocation.
     */
    public static void requireMemoryLimit(CheckerStageConfig config, Path directory) throws WorkflowException {
        var scope = MemoryScope.of(Objects.requireNonNull(config, "config").maximumHeapMegabytes());
        if (scope.isPresent()) {
            scope.get().requireAvailable(directory,
                    "Set [workflow.generic] max_heap_mb = 0 to run the generic checker without a memory limit.");
        }
    }

    @Override
    public CorpusStage stage() {
        return stage;
    }

    @Override
    public int workerCount() {
        return checker.command().parallelism().invocations(config.workers(), maximumCpus);
    }

    /** CPUs reserved by the selected process or internal-thread scheduling convention. */
    @Override
    public int cpuPermits() {
        return checker.command().parallelism().permits(config.workers());
    }

    /** Extracts bounded diagnostic context using the configured compatibility's output format. */
    @Override
    public Optional<String> failureDetail(String diagnostic) {
        return convention.detail().apply(diagnostic);
    }

    /**
     * TLA+ source, or Apalache's JSON IR when the arguments name {@code {ir}}. The source of a tool
     * without the Apalache capability does not extend the Apalache modules.
     */
    @Override
    public Function<SpecArtifact, String> renderer() {
        if (checker.names(GenericPlaceholder.IR)) {
            return artifact -> ApalacheIrJson.render(artifact.module());
        }
        if (!checker.capabilities().apalache()) {
            return artifact -> SpecText.withoutExtended(SpecText.render(artifact), APALACHE_MODULES);
        }
        return SpecText::render;
    }

    @Override
    public ToolWorker startWorker() {
        return source -> {
            var relation = check(source);
            if (!source.request().kind().hasPropertyRuns()) {
                return relation;
            }
            return PropertyRunsVerdict.fold(relation,
                    kind -> check(new ToolInput(source.text(), source.request().withKind(kind))));
        };
    }

    /** Runs one invocation in a fresh working directory and classifies its exit status. */
    ToolResult check(ToolInput source) throws WorkflowException, InterruptedException {
        var kind = source.request().kind();
        if (!checker.capabilities().properties() && (kind.property() || kind.actionInvariant() || kind.hasPropertyRuns())) {
            throw new WorkflowException(checker.name() + " supports state invariants only");
        }
        Path directory = null;
        GenericCacheSlots.Slot slot = null;
        try {
            Files.createDirectories(scratchDirectory);
            directory = Files.createTempDirectory(scratchDirectory, "generic-");
            if (caches.isPresent()) {
                slot = caches.get().acquire();
            }
            var invocation = new GenericInvocation(directory, source.request(), cpuPermits(),
                    Optional.ofNullable(slot).map(GenericCacheSlots.Slot::directory));
            write(invocation, source);
            if (!checker.prepare().isEmpty()) {
                var prepared = phase(invocation, checker.prepare(), checker.name() + " prepare");
                if (!prepared.succeeded()) {
                    return prepared.result();
                }
            }
            var permits = runs.orElse(null);
            if (permits != null) {
                permits.acquire();
            }
            try {
                return phase(invocation, checker.arguments(), checker.name()).result();
            } finally {
                if (permits != null) {
                    permits.release();
                }
            }
        } catch (IOException exception) {
            return ToolResult.crash(exception, checker.name() + " could not be run");
        } finally {
            if (slot != null) {
                slot.close();
            }
            if (directory != null) {
                try {
                    FileTrees.deleteRecursively(directory);
                } catch (IOException ignored) {
                    // The stage's scratch directory is transient, so the run removes what is left.
                }
            }
        }
    }

    /**
     * Runs one phase of an invocation and classifies its exit status, or reports its timeout as a
     * crash; {@code description} names the phase in diagnostics.
     */
    private Phase phase(GenericInvocation invocation, List<String> arguments, String description)
            throws IOException, InterruptedException {
        var line = invocation.command(checker.executable(), arguments);
        var command = new OneShotTool.Invocation(memory.map(scope -> scope.wrap(line)).orElse(line),
                invocation.directory(), config.timeout(), description);
        var attempt = OneShotTool.attempt(command);
        if (attempt.timedOut()) {
            return new Phase(new ToolResult(StageOutcome.CRASH,
                    Diagnostics.append(OneShotTool.timeoutMessage(command), attempt.diagnostics())), false);
        }
        var status = attempt.exitCode().getAsInt();
        var exit = description + " exited with status " + status
                + memory.flatMap(scope -> scope.explain(status)).map(reason -> ": " + reason).orElse("");
        return new Phase(convention.metrics().apply(classifier.classify(status,
                Diagnostics.append(exit, attempt.diagnostics()))), status == 0);
    }

    /** The classified result of one phase, and whether the phase exited 0. */
    private record Phase(ToolResult result, boolean succeeded) {}

    /**
     * Writes the input, its configuration and the modules it reaches: the bundled modules for a tool
     * with the Apalache capability, then the library modules, which never replace a bundled one. The
     * JSON IR is self-contained; TLA+ source instantiates the library modules by name.
     */
    private void write(GenericInvocation invocation, ToolInput source) throws IOException {
        var ir = checker.names(GenericPlaceholder.IR);
        Files.writeString(ir ? invocation.ir() : invocation.module(), source.text(), StandardCharsets.UTF_8);
        Files.writeString(invocation.configuration(), convention.configuration().apply(source.request())
                        + String.join("\n", checker.configLines()) + (checker.configLines().isEmpty() ? "" : "\n"),
                StandardCharsets.UTF_8);
        if (checker.capabilities().apalache()) {
            for (var name : BUNDLED_MODULES) {
                try (var resource = GenericCheckerBackend.class.getClassLoader()
                        .getResourceAsStream(StandardModuleResources.PREFIX + name)) {
                    if (resource == null) {
                        throw new IOException("missing standard module: " + StandardModuleResources.PREFIX + name);
                    }
                    Files.copy(resource, invocation.directory().resolve(name));
                }
            }
        }
        if (!ir) {
            libraryModules.copyInto(invocation.directory(), scratchDirectory);
        }
    }
}
