package io.github.tlaplus.hardening.workflow;

import io.github.tlaplus.hardening.common.ArchRole;
import io.github.tlaplus.hardening.common.Key;
import io.github.tlaplus.hardening.common.Preconditions;
import io.github.tlaplus.hardening.common.Role;
import io.github.tlaplus.hardening.config.CheckerStageConfig;
import io.github.tlaplus.hardening.config.FuzzTlaConfig;
import io.github.tlaplus.hardening.config.GenericCheckerConfig;
import io.github.tlaplus.hardening.config.SeedConfig;
import io.github.tlaplus.hardening.corpus.CorpusStage;
import io.github.tlaplus.hardening.corpus.StageScratchSet;
import io.github.tlaplus.hardening.workflow.apalache.ApalacheCheckerBackend;
import io.github.tlaplus.hardening.workflow.generic.GenericCheckerBackend;
import io.github.tlaplus.hardening.workflow.generic.GenericLibraryModules;
import io.github.tlaplus.hardening.workflow.tlc.TlcCheckerBackend;
import io.github.tlaplus.hardening.workflow.tlc.TlcSettings;
import io.github.tlaplus.hardening.workflow.tool.ToolBackend;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * How each model-checker stage builds its backend for one invocation. Adding a checker adds one
 * entry here; loading this class fails if a checker branch has none.
 */
@ArchRole(Role.POLICY)
@Key
final class CheckerBackends {
    /** What one invocation provides to the backends it builds. */
    record Resources(int maximumCpus, StageScratchSet scratch, Tools tools, SeedConfig seeds) {
        Resources {
            Preconditions.requirePositive(maximumCpus, "maximumCpus");
            Objects.requireNonNull(seeds, "seeds");
            Objects.requireNonNull(scratch, "scratch");
            Objects.requireNonNull(tools, "tools");
        }
    }

    /**
     * The tools the checkers run. {@code sourceClasspath} precedes the class path of checkers that
     * read TLA+ source; {@code libraryClasspath} is its operator-library part alone, whose modules a
     * generic checker gets beside the generated module; {@code generic} is the corpus's generic
     * checker, if it has one (ADR 0033).
     */
    @SuppressWarnings("OptionalUsedAsFieldOrParameterType")
    record Tools(Path apalacheJar, List<Path> sourceClasspath, List<Path> libraryClasspath,
                 Optional<GenericCheckerConfig> generic) {
        Tools {
            Objects.requireNonNull(apalacheJar, "apalacheJar");
            sourceClasspath = List.copyOf(sourceClasspath);
            libraryClasspath = List.copyOf(libraryClasspath);
            Objects.requireNonNull(generic, "generic");
        }

        /** Returns the tools of {@code config}, with its Apalache JAR already located. */
        static Tools of(FuzzTlaConfig config, Path apalacheJar) {
            return new Tools(apalacheJar, CorpusTools.sourceCheckerClasspath(config),
                    config.libraries().sourceCheckerClasspath(), config.tools().generic());
        }
    }

    @FunctionalInterface
    private interface Factory {
        ToolBackend create(CorpusStage stage, CheckerStageConfig config, Resources resources);
    }

    private static final Map<CorpusStage, Factory> FACTORIES = Map.of(
            CorpusStage.TLC, CheckerBackends::tlc,
            CorpusStage.TLCN, CheckerBackends::tlc,
            CorpusStage.APALACHE,
            (stage, config, resources) -> new ApalacheCheckerBackend(
                    config,
                    resources.tools().apalacheJar(),
                    resources.scratch().directory(stage)),
            CorpusStage.GENERIC,
            (stage, config, resources) -> new GenericCheckerBackend(
                    stage,
                    config,
                    resources.tools().generic().orElseThrow(
                            () -> new IllegalStateException("generic runs without a [generic] table")),
                    new GenericCheckerBackend.Resources(resources.scratch().directory(stage), resources.maximumCpus(),
                            GenericLibraryModules.of(resources.tools().libraryClasspath(),
                                    resources.tools().apalacheJar()))));

    static {
        if (!FACTORIES.keySet().equals(Set.copyOf(CorpusStage.checkerBranches()))) {
            throw new ExceptionInInitializerError(
                    "every checker branch needs exactly one backend factory");
        }
    }

    private CheckerBackends() {}

    /**
     * Fails unless this host can run the enabled checkers as configured: the generic checker's
     * memory limit needs a systemd user manager (ADR 0033 §9). Callers check before they recover or
     * lock a corpus, so a host that cannot run them fails in seconds.
     */
    static void requireRunnable(FuzzTlaConfig config) throws WorkflowException {
        var workflow = config.workflow();
        if (workflow.enabledCheckers().contains(CorpusStage.GENERIC)) {
            GenericCheckerBackend.requireMemoryLimit(workflow.checker(CorpusStage.GENERIC), Path.of("").toAbsolutePath());
        }
    }

    /** Returns the backend of one checker stage, configured for this invocation. */
    static ToolBackend create(CorpusStage stage, CheckerStageConfig config, Resources resources) {
        var factory = FACTORIES.get(Objects.requireNonNull(stage, "stage"));
        Preconditions.require(factory != null, stage + " is not a checker stage");
        return factory.create(stage, Objects.requireNonNull(config, "config"), resources);
    }

    /** Every TLC stage runs one fresh TLC JVM per input, with the stage's own number of workers. */
    private static ToolBackend tlc(CorpusStage stage, CheckerStageConfig config, Resources resources) {
        return new TlcCheckerBackend(
                stage,
                new TlcSettings(config, resources.seeds()),
                resources.maximumCpus() / config.workers(),
                resources.scratch().directory(stage),
                resources.tools().sourceClasspath());
    }
}
