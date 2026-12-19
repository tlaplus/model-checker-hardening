package io.github.tlaplus.hardening.config;

import io.github.tlaplus.hardening.common.ArchRole;
import io.github.tlaplus.hardening.common.Key;
import io.github.tlaplus.hardening.common.Role;
import io.github.tlaplus.hardening.corpus.CorpusStage;
import io.github.tlaplus.hardening.corpus.Technique;
import io.github.tlaplus.hardening.gen.InputKind;
import io.github.tlaplus.hardening.gen.IrGenerationConfig;
import io.github.tlaplus.hardening.gen.engine.CustomExpressionKind;
import io.github.tlaplus.hardening.gen.library.LibraryLinkage;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Complete configuration of input generation and workflow execution.
 *
 * <p>The generated kind selects which decoder a run produces with. It is not a generation limit,
 * so it sits here rather than in {@link IrGenerationConfig}: an entry already in the corpus
 * records its own kind and is regenerated through that decoder whatever this run generates.
 *
 * @param graphGuards the rule module of the tautological edge guards of graph inputs (ADR 0023
 *     §6, §7), read from {@code [graph]}; the bounds of a graph are {@link IrGenerationConfig#graphs()}
 * @param tools the tool JARs the corpus runs (ADR 0025 §3)
 * @param seeds every random seed a run uses (ADR 0026)
 */
@ArchRole(Role.CONFIG)
@Key
public record FuzzTlaConfig(
        InputKind generatedKind,
        IrGenerationConfig generator,
        WorkflowConfig workflow,
        PbtConfig pbt,
        MutatorConfig mutator,
        OperatorLibraryConfig libraries,
        MetamorphicConfig metamorphic,
        RuleLibraryConfig graphGuards,
        ToolsConfig tools,
        SeedConfig seeds) {
    public FuzzTlaConfig {
        Objects.requireNonNull(seeds, "seeds");
        Objects.requireNonNull(metamorphic, "metamorphic");
        Objects.requireNonNull(graphGuards, "graphGuards");
        Objects.requireNonNull(tools, "tools");
        Objects.requireNonNull(generatedKind, "generatedKind");
        Objects.requireNonNull(generator, "generator");
        Objects.requireNonNull(workflow, "workflow");
        Objects.requireNonNull(pbt, "pbt");
        Objects.requireNonNull(mutator, "mutator");
        Objects.requireNonNull(libraries, "libraries");
        var selected = Set.copyOf(libraries.operators());
        for (var kind : generator.formWeights().keySet()) {
            if (kind instanceof CustomExpressionKind custom
                    && !selected.contains(custom.id())) {
                throw new IllegalArgumentException("weight names an unselected custom operator: " + custom.id());
            }
        }
        if (workflow.enabledCheckers().contains(CorpusStage.GENERIC)) {
            if (tools.generic().isEmpty()) {
                throw new IllegalArgumentException("workflow.checkers lists generic, but there is no [generic] table");
            }
            // Every checker gets the inputs the generic checker can read (ADR 0033 §8).
            generator = tools.generic().orElseThrow().capabilities().restrict(generator);
            if (!tools.generic().orElseThrow().capabilities().properties() && workflow.technique() == Technique.MT) {
                throw new IllegalArgumentException("generic.properties = false does not support metamorphic testing");
            }
            // Instance-linked libraries are not probed with a generic checker (ADR 0033, probe P5).
            if (libraries.modules().stream().anyMatch(module -> module.linkage() == LibraryLinkage.INSTANCE)) {
                throw new IllegalArgumentException(
                        "workflow.checkers lists generic, which does not run instance-linked libraries yet");
            }
            // The graph oracle judges counterexamples and their lengths (ADR 0023 §5), which a
            // checker compared only on its exit status does not report (ADR 0033 §7).
            if (workflow.technique() == Technique.GBT
                    && tools.generic().orElseThrow().capabilities().errors() == GenericErrors.NONZERO) {
                throw new IllegalArgumentException(
                        "generic.errors = \"nonzero\" does not apply to gbt, whose oracle judges counterexamples");
            }
            // A replay predicts a counterexample, which the graph oracle judges (ADR 0034 §7).
            if (workflow.replay()
                    && tools.generic().orElseThrow().capabilities().errors() == GenericErrors.NONZERO) {
                throw new IllegalArgumentException(
                        "generic.errors = \"nonzero\" does not apply to workflow.replay, whose replays predict"
                                + " counterexamples");
            }
        }
        // The quality gate selects parents by TLC's metadata, so without TLC there is nothing to mutate
        // (ADR 0033 §5).
        if (mutator.enabled() && !workflow.enabledCheckers().contains(CorpusStage.TLC)) {
            throw new IllegalArgumentException(
                    "workflow.checkers omits tlc, whose metadata the quality gate selects parents by;"
                            + " set mutator.enabled = false");
        }
        // An mt counterexample is a trace of a relation module, which a replay does not assemble.
        if (workflow.replay() && workflow.technique() == Technique.MT) {
            throw new IllegalArgumentException("workflow.replay does not apply to technique = \"mt\"");
        }
        if (!pbt.supportsDistinctInputs(workflow.maximumEntries())) {
            throw new IllegalArgumentException(
                    "workflow.maximumEntries exceeds the number of distinct bounded inputs");
        }
    }

    /** A configuration without metamorphic settings, which only an {@code mt} corpus reads. */
    public FuzzTlaConfig(
            InputKind generatedKind,
            IrGenerationConfig generator,
            WorkflowConfig workflow,
            PbtConfig pbt,
            MutatorConfig mutator,
            OperatorLibraryConfig libraries) {
        this(generatedKind, generator, workflow, pbt, mutator, libraries, MetamorphicConfig.defaults());
    }

    /** A configuration whose graph inputs have no edge guards. */
    public FuzzTlaConfig(
            InputKind generatedKind,
            IrGenerationConfig generator,
            WorkflowConfig workflow,
            PbtConfig pbt,
            MutatorConfig mutator,
            OperatorLibraryConfig libraries,
            MetamorphicConfig metamorphic) {
        this(generatedKind, generator, workflow, pbt, mutator, libraries, metamorphic, RuleLibraryConfig.none());
    }

    /** A configuration that runs the tools staged with FuzzTLA. */
    public FuzzTlaConfig(
            InputKind generatedKind,
            IrGenerationConfig generator,
            WorkflowConfig workflow,
            PbtConfig pbt,
            MutatorConfig mutator,
            OperatorLibraryConfig libraries,
            MetamorphicConfig metamorphic,
            RuleLibraryConfig graphGuards) {
        this(generatedKind, generator, workflow, pbt, mutator, libraries, metamorphic, graphGuards, ToolsConfig.none());
    }

    /** A configuration with the seeds that follow from generator seed 0. */
    public FuzzTlaConfig(
            InputKind generatedKind,
            IrGenerationConfig generator,
            WorkflowConfig workflow,
            PbtConfig pbt,
            MutatorConfig mutator,
            OperatorLibraryConfig libraries,
            MetamorphicConfig metamorphic,
            RuleLibraryConfig graphGuards,
            ToolsConfig tools) {
        this(generatedKind, generator, workflow, pbt, mutator, libraries, metamorphic, graphGuards, tools,
                SeedConfig.derive(0));
    }

    /**
     * Returns the default configuration, which consults no known-defect database. {@code fuzztla
     * init} writes it with the repository's shipped database enabled, because only the command
     * knows where the repository is.
     */
    public static FuzzTlaConfig defaults() {
        return new FuzzTlaConfig(
                InputKind.MODULE,
                IrGenerationConfig.defaults(),
                WorkflowConfig.defaults(),
                PbtConfig.defaults(),
                MutatorConfig.defaults(),
                OperatorLibraryConfig.empty());
    }

    /** Returns this configuration with the given custom operator library. */
    public FuzzTlaConfig withLibraries(OperatorLibraryConfig libraries) {
        return new FuzzTlaConfig(generatedKind, generator, workflow, pbt, mutator, libraries, metamorphic, graphGuards,
                tools, seeds);
    }

    /** Returns this configuration with the given workflow limits and checkers. */
    public FuzzTlaConfig withWorkflow(WorkflowConfig replacement) {
        return new FuzzTlaConfig(generatedKind, generator, replacement, pbt, mutator, libraries, metamorphic, graphGuards,
                tools, seeds);
    }

    /** Returns this configuration generating inputs of {@code kind}. */
    public FuzzTlaConfig withGeneratedKind(InputKind kind) {
        return new FuzzTlaConfig(kind, generator, workflow, pbt, mutator, libraries, metamorphic, graphGuards,
                tools, seeds);
    }

    /** Returns this configuration with the given generator settings. */
    public FuzzTlaConfig withGenerator(IrGenerationConfig replacement) {
        return new FuzzTlaConfig(generatedKind, replacement, workflow, pbt, mutator, libraries, metamorphic,
                graphGuards, tools, seeds);
    }

    /** Returns this configuration running the given technique. */
    public FuzzTlaConfig withTechnique(Technique technique) {
        return withWorkflow(workflow.withTechnique(technique));
    }

    /** Returns this configuration with the given metamorphic settings. */
    public FuzzTlaConfig withMetamorphic(MetamorphicConfig replacement) {
        return new FuzzTlaConfig(generatedKind, generator, workflow, pbt, mutator, libraries, replacement, graphGuards,
                tools, seeds);
    }

    /** Returns this configuration with the given rule module for the edge guards of graph inputs. */
    public FuzzTlaConfig withGraphGuards(RuleLibraryConfig replacement) {
        return new FuzzTlaConfig(generatedKind, generator, workflow, pbt, mutator, libraries, metamorphic, replacement,
                tools, seeds);
    }

    /** Returns this configuration running the given tool JARs. */
    public FuzzTlaConfig withTools(ToolsConfig replacement) {
        return new FuzzTlaConfig(generatedKind, generator, workflow, pbt, mutator, libraries, metamorphic, graphGuards,
                replacement, seeds);
    }

    /** Returns this configuration with the given seeds. */
    public FuzzTlaConfig withSeeds(SeedConfig replacement) {
        return new FuzzTlaConfig(generatedKind, generator, workflow, pbt, mutator, libraries, metamorphic, graphGuards,
                tools, replacement);
    }

    /** Returns this configuration with the input stage consulting the given known-defect databases. */
    public FuzzTlaConfig withKnownDefects(List<Path> databases) {
        return withWorkflow(workflow.withInputs(workflow.inputs().withKnownDefects(databases)));
    }
}
