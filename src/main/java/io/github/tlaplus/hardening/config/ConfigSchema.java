package io.github.tlaplus.hardening.config;

import io.github.tlaplus.hardening.common.ArchRole;
import io.github.tlaplus.hardening.common.Key;
import io.github.tlaplus.hardening.common.Preconditions;
import io.github.tlaplus.hardening.common.Role;
import io.github.tlaplus.hardening.corpus.CheckerSet;
import io.github.tlaplus.hardening.corpus.CorpusStage;
import io.github.tlaplus.hardening.corpus.ShallowPattern;
import io.github.tlaplus.hardening.corpus.Technique;
import io.github.tlaplus.hardening.gen.ExpressionCategory;
import io.github.tlaplus.hardening.gen.GraphLimits;
import io.github.tlaplus.hardening.gen.InputKind;
import io.github.tlaplus.hardening.gen.IrGenerationConfig;
import io.github.tlaplus.hardening.gen.engine.ExpressionKind;
import io.github.tlaplus.hardening.gen.rewrite.RewriteLimits;
import io.github.tlaplus.hardening.mutation.MutationOperator;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.tomlj.TomlTable;

/**
 * The declaration of every key in {@code config.toml}: where it lives, what it means, how its value
 * is read, and how it is written back.
 *
 * <p>A key is declared exactly once, here. Strict key validation, reading, and rendering are all
 * derived from these declarations, so a key cannot be present in one of the three and absent from
 * another. Adding a setting registers one {@link Key} in its table builder.
 *
 * <p>Declaration order is document order: {@link #TABLES} is the order tables are rendered, and a
 * table's registration order is the order its keys are rendered.
 */
@ArchRole(Role.CONFIG)
@Key
final class ConfigSchema {
    /** What an optional key reads when its table omits it. */
    sealed interface Default<T> {
        T read(Map<String, TomlTable> tables) throws ConfigException;

        /** Whether rendering comments out {@code rendered}, which the default already supplies. */
        boolean inherits(T rendered, FuzzTlaConfig config);
    }

    /**
     * Inherits another key's value. Rendering comments the assignment out while the value is the
     * inherited one, so a fresh config states the limit once.
     */
    record Inherited<T>(Key<T> key) implements Default<T> {
        Inherited {
            Objects.requireNonNull(key, "key");
        }

        @Override
        public T read(Map<String, TomlTable> tables) throws ConfigException {
            return key.read(tables);
        }

        @Override
        public boolean inherits(T rendered, FuzzTlaConfig config) {
            return rendered.equals(key.value().apply(config));
        }
    }

    /**
     * Reads nothing: the setting is absent. Rendering shows an example, commented out, while the
     * value is absent.
     */
    record Absent<T>() implements Default<Optional<T>> {
        @Override
        public Optional<T> read(Map<String, TomlTable> tables) {
            return Optional.empty();
        }

        @Override
        public boolean inherits(Optional<T> rendered, FuzzTlaConfig config) {
            return rendered.isEmpty();
        }
    }

    /**
     * Reads a fixed value, so a config written before the key existed keeps its meaning. Rendering
     * still states the value.
     */
    record Constant<T>(T value) implements Default<T> {
        Constant {
            Objects.requireNonNull(value, "value");
        }

        @Override
        public T read(Map<String, TomlTable> tables) {
            return value;
        }

        @Override
        public boolean inherits(T rendered, FuzzTlaConfig config) {
            return false;
        }
    }

    /**
     * One configuration key: the table it belongs to, its name, its type, the documentation
     * rendered above it, and the value it holds in a configuration.
     *
     * <p>A key with a default ({@code absent}) is optional: a table that omits it reads the
     * default instead.
     */
    record Key<T>(
            String tablePath,
            String name,
            ConfigValueType<T> type,
            List<String> documentation,
            Function<FuzzTlaConfig, T> value,
            Default<T> absent) {
        Key {
            Objects.requireNonNull(tablePath, "tablePath");
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(value, "value");
            documentation = List.copyOf(Objects.requireNonNull(documentation, "documentation"));
        }

        /** A required key has no default. */
        Key(String tablePath, String name, ConfigValueType<T> type, List<String> documentation,
                Function<FuzzTlaConfig, T> value) {
            this(tablePath, name, type, documentation, value, null);
        }

        /** Returns the full document path, as it appears in diagnostics. */
        String path() {
            return tablePath + "." + name;
        }

        /** Whether a table may omit this key. */
        boolean isOptional() {
            return absent != null;
        }

        /**
         * Reads this key from the parsed tables of a document, keyed by table path, or its default
         * when the table omits it. Key validation has already rejected an omitted required key.
         */
        T read(Map<String, TomlTable> tables) throws ConfigException {
            if (isOptional() && !table(tables).contains(name)) {
                return absent.read(tables);
            }
            return type.reader().read(table(tables), path(), name);
        }

        /** Returns the documentation and assignment lines of this key. */
        List<String> render(FuzzTlaConfig config) {
            var lines = new ArrayList<String>(documentation.size() + 1);
            documentation.forEach(comment -> lines.add("# " + comment));
            var rendered = value.apply(config);
            var assignment = name + " = " + type.format().apply(rendered);
            var inherited = isOptional() && absent.inherits(rendered, config);
            lines.add(inherited ? "# " + assignment : assignment);
            return lines;
        }

        /** Returns the table this key lives in. */
        private TomlTable table(Map<String, TomlTable> tables) {
            var table = tables.get(tablePath);
            if (table == null) {
                throw new IllegalStateException("table " + tablePath + " was not resolved");
            }
            return table;
        }
    }

    /**
     * One table of the document and the keys declared directly in it. An optional table may be
     * omitted, and then reads every key's default, so all of its keys must be optional.
     */
    record Table(String path, List<Key<?>> keys, boolean optional) {
        Table {
            Objects.requireNonNull(path, "path");
            keys = List.copyOf(Objects.requireNonNull(keys, "keys"));
            for (var key : keys) {
                Preconditions.require(key.tablePath().equals(path),
                        "key " + key.path() + " does not belong to table " + path);
                Preconditions.require(!optional || key.isOptional(),
                        "optional table " + path + " declares required key " + key.name());
            }
        }

        /** Returns the name of this table within its parent. */
        String name() {
            var separator = path.lastIndexOf('.');
            return separator < 0 ? path : path.substring(separator + 1);
        }

        /** Returns the path of the enclosing table, empty for a top-level table. */
        String parentPath() {
            var separator = path.lastIndexOf('.');
            return separator < 0 ? "" : path.substring(0, separator);
        }

        /** Returns the table heading and every key, in declaration order. */
        List<String> render(FuzzTlaConfig config) {
            var lines = new ArrayList<String>();
            lines.add("[" + path + "]");
            keys.forEach(key -> lines.addAll(key.render(config)));
            return lines;
        }
    }

    /**
     * The four keys of one checker table. TLC and Apalache take the same settings, so a checker's
     * keys are derived from its {@link CorpusStage} rather than declared per checker.
     */
    record CheckerKeys(
            Key<Integer> maximumEntries,
            Key<Integer> timeoutSeconds,
            Key<Integer> maximumHeapMegabytes,
            Key<Integer> workers) {}

    private static final String WORKFLOW_PATH = "workflow";
    private static final String INHERITS_MAXIMUM_ENTRIES = "Defaults to workflow.max_entries.";

    private static final ConfigTableBuilder<FuzzTlaConfig> GENERATOR =
            new ConfigTableBuilder<>("generator", Function.identity());
    private static final ConfigTableBuilder<IrGenerationConfig> GENERATION =
            GENERATOR.project(FuzzTlaConfig::generator);
    private static final ConfigTableBuilder<WorkflowConfig> WORKFLOW =
            new ConfigTableBuilder<>(WORKFLOW_PATH, FuzzTlaConfig::workflow);
    private static final ConfigTableBuilder<InputStageConfig> INPUTS =
            new ConfigTableBuilder<>(WORKFLOW_PATH + ".inputs", config -> config.workflow().inputs());
    private static final ConfigTableBuilder<ParserStageConfig> PARSER =
            new ConfigTableBuilder<>(stagePath(CorpusStage.PARSER), config -> config.workflow().parser());
    private static final ConfigTableBuilder<PbtConfig> PBT =
            new ConfigTableBuilder<>("pbt", FuzzTlaConfig::pbt);
    private static final ConfigTableBuilder<MutatorConfig> MUTATOR =
            new ConfigTableBuilder<>("mutator", FuzzTlaConfig::mutator);
    private static final ConfigTableBuilder<QualityGateConfig> GATE = MUTATOR.project(MutatorConfig::gate);
    private static final ConfigTableBuilder<MetamorphicConfig> METAMORPHIC =
            new ConfigTableBuilder<>("metamorphic", FuzzTlaConfig::metamorphic);
    private static final ConfigTableBuilder<FuzzTlaConfig> GRAPH = new ConfigTableBuilder<>("graph", Function.identity());
    private static final ConfigTableBuilder<GraphLimits> GRAPH_LIMITS =
            GRAPH.project(config -> config.generator().graphs());
    private static final Map<CorpusStage, Table> CHECKER_TABLES = new EnumMap<>(CorpusStage.class);

    static final Key<InputKind> GENERATED_KIND = GENERATOR.key(
            "kind", ConfigValueType.INPUT_KIND, FuzzTlaConfig::generatedKind,
            "What this run generates: \"expr\" for one expression wrapped in a"
                    + " single-state module, \"module\" for a whole module, or \"graph\" for a",
            "module over a control graph (ADR 0023), which technique = \"gbt\" requires.",
            "A corpus entry records its own kind, so a run only generates this one.");
    static final GeneratorLimitSchema GENERATOR_LIMITS = new GeneratorLimitSchema(GENERATION);
    static final Key<Set<ExpressionCategory>> IGNORED_CATEGORIES = GENERATION.key(
            "ignore", ConfigValueType.CATEGORIES, IrGenerationConfig::ignoredCategories);
    static final Key<Map<ExpressionKind, Integer>> FORM_WEIGHTS = GENERATION.key(
            "weights", ConfigValueType.WEIGHTS, IrGenerationConfig::formWeights,
            "Selection slots per expression form, for the forms that are not weighted"
                    + " one.",
            "A form with weight N is N times as likely as an unweighted form applicable"
                    + " to the same request.");
    static final Key<List<Path>> CLASSPATH = GENERATOR.key(
            "classpath", ConfigValueType.PATHS, config -> config.libraries().classpath(),
            "Ordered TLA+ source directories or JARs, relative to this config file.");
    static final Key<List<OperatorLibraryConfig.Module>> CUSTOM_OPERATORS = GENERATOR.key(
            "custom_operators", ConfigValueType.MODULES, config -> config.libraries().modules(),
            "Additional operator kinds: { module = \"MyModule\", operators = [\"MyOp\"] }.",
            "Optional link = \"instance\" calls the module through INSTANCE in TLA+ source (ADR 0014).");
    static final Key<Integer> WORKFLOW_MAXIMUM_ENTRIES = WORKFLOW.integer(
            "max_entries", WorkflowConfig::maximumEntries,
            "Maximum number of unique entries across every workflow directory.",
            "A stage table that omits max_entries inherits this value.");
    static final Key<Technique> TECHNIQUE = WORKFLOW.optional(
            "technique", ConfigValueType.TECHNIQUE, WorkflowConfig::technique,
            new Constant<>(Technique.DEFAULT),
            "Fuzzing technique: \"pbt\", \"mt\" for metamorphic testing (ADR 0016) or \"gbt\" for"
                    + " graph-based testing (ADR 0023).",
            "fuzztla init --how sets it; every entry decodes and is judged by it, so keep it (ADR 0025).");
    static final Key<CheckerSet> ENABLED_CHECKERS = WORKFLOW.optional(
            "checkers", ConfigValueType.CHECKERS, WorkflowConfig::enabledCheckers,
            new Constant<>(CheckerSet.DEFAULT),
            "Model checkers to run, a subset of "
                    + ConfigValueType.CHECKERS.format().apply(new CheckerSet(CorpusStage.checkerBranches()))
                    + " (ADR 0016 §5).",
            "Without tlc, the quality gate selects no parents, so set mutator.enabled = false (ADR 0033 §5).",
            "A corpus with one checker compares no verdicts; keep the list once the corpus holds entries.");
    static final Key<Boolean> REPLAY = WORKFLOW.optional(
            "replay", ConfigValueType.BOOLEAN, WorkflowConfig::replay, new Constant<>(WorkflowConfig.DEFAULT_REPLAY),
            "Record every counterexample and replay it against every checker in the next generation"
                    + " (ADR 0034).",
            "Replays come on top of generation_size; not with technique = \"mt\".");
    static final Key<Integer> INPUTS_MAXIMUM_ENTRIES = INPUTS.optionalInteger(
            "max_entries", InputStageConfig::maximumEntries, WORKFLOW_MAXIMUM_ENTRIES,
            "Maximum current occupancy of 00-inputs.", INHERITS_MAXIMUM_ENTRIES);
    static final Key<List<Path>> KNOWN_DEFECTS = INPUTS.key(
            "known_defects", ConfigValueType.PATHS, InputStageConfig::knownDefects,
            "Known-defect signature databases, relative to this config file.",
            "A candidate that matches a signature goes to 00-known-defects; [] admits every"
                    + " candidate.");
    static final Key<Integer> KNOWN_DEFECT_SAMPLES = INPUTS.integer(
            "known_defect_samples", InputStageConfig::knownDefectSamples,
            "Quarantined entries kept per signature in 00-known-defects; further matches are"
                    + " only counted.");
    static final Key<Integer> PARSER_MAXIMUM_ENTRIES = PARSER.optionalInteger(
            "max_entries", ParserStageConfig::maximumEntries, WORKFLOW_MAXIMUM_ENTRIES,
            resultDirectoryDocumentation(CorpusStage.PARSER), INHERITS_MAXIMUM_ENTRIES);
    static final Key<Integer> PARSER_TIMEOUT_SECONDS = PARSER.integer(
            "timeout_sec", ParserStageConfig::timeoutSeconds,
            "Wall-clock limit for parsing one generated specification.");
    private static final Map<CorpusStage, CheckerKeys> CHECKER_KEYS = checkerKeys();
    static final Key<Integer> MAXIMUM_INPUT_BYTES = PBT.integer(
            "max_input_bytes", PbtConfig::maximumInputBytes,
            "Inclusive upper bound on a randomly generated input's length.");
    static final Key<Integer> RICHNESS_COHORTS = PBT.integer(
            "richness_cohorts", PbtConfig::richnessCohorts,
            "Number of uniformly selected collection-richness cohorts.");
    static final Key<Double> RICHNESS_NESTING_BASE = PBT.key(
            "richness_nesting_base", ConfigValueType.NUMBER, PbtConfig::richnessNestingBase,
            "Weight multiplier for each level of collection nesting.");
    static final Key<Double> RICHNESS_THRESHOLD_BASE = PBT.key(
            "richness_threshold_base", ConfigValueType.NUMBER, PbtConfig::richnessThresholdBase,
            "Growth factor for successive cohort admission thresholds.");
    static final Key<Boolean> MUTATOR_ENABLED = MUTATOR.optional(
            "enabled", ConfigValueType.BOOLEAN, MutatorConfig::enabled, new Constant<>(MutatorConfig.DEFAULT_ENABLED),
            "Whether a generation mutates parents from 04quality-pass; false admits no mutants.",
            "Must be false when workflow.checkers omits tlc: the gate then selects no parents (ADR 0033 §5).");
    static final Key<Integer> GENERATION_SIZE = MUTATOR.integer(
            "generation_size", MutatorConfig::generationSize,
            "Entries each generation admits before the quality gate selects from it.");
    static final Key<Double> SELECT_FRACTION = GATE.key(
            "select_fraction", ConfigValueType.NUMBER, QualityGateConfig::selectFraction,
            "Upper bound on the share of a generation's agreeing entries the gate keeps in"
                    + " 04quality-pass.");
    static final Key<Double> FEEDBACK_RATIO = MUTATOR.key(
            "feedback_ratio", ConfigValueType.NUMBER, MutatorConfig::feedbackRatio,
            "Share of a generation mutated from 04quality-pass while enabled; the rest is generated by PBT.");
    static final Key<Integer> MAXIMUM_EDITS = MUTATOR.integer(
            "max_edits", MutatorConfig::maximumEdits,
            "Cap on the edits stacked on one mutant.");
    static final Key<Map<MutationOperator, Integer>> OPERATOR_WEIGHTS = MUTATOR.key(
            "weights", ConfigValueType.OPERATOR_WEIGHTS, MutatorConfig::weights,
            "Relative weight of each mutation operator; an omitted operator has weight 0.");
    static final Key<Set<ShallowPattern>> SHALLOW_PATTERNS = GATE.key(
            "shallow_patterns", ConfigValueType.SHALLOW_PATTERNS, QualityGateConfig::shallowPatterns,
            "Exploration patterns of ADR 0008 that exclude an entry from 04quality-pass.");
    static final Key<Integer> CELL_CAPACITY = GATE.integer(
            "cell_capacity", QualityGateConfig::cellCapacity,
            "Entries of 04quality-pass per behaviour cell of ADR 0013; 0 removes the bound.");
    static final Key<Boolean> FEATURE_COVERAGE = GATE.key(
            "feature_coverage", ConfigValueType.BOOLEAN, QualityGateConfig::featureCoverage,
            "Also keep an entry that adds an operator-edge coverage feature (ADR 0013).");

    static final RuleLibrarySchema REWRITE_RULES = new RuleLibrarySchema(
            METAMORPHIC.project(MetamorphicConfig::rules), "", ConfigValueType.EXAMPLE_RULES, "rewrite rule",
            "Rule module of technique = \"mt\", relative to this config file (ADR 0017): every top-level",
            "definition F(p1, ..., pn) == A = B of the module is a rewrite rule.");
    static final RuleLibrarySchema TEMPORAL_REWRITE_RULES = new RuleLibrarySchema(
            METAMORPHIC.project(MetamorphicConfig::temporalRules), "temporal_", ConfigValueType.EXAMPLE_TEMPORAL_RULES,
            "temporal rewrite rule",
            "Temporal rule module, relative to this config file (ADR 0027): its rules A <=> B rewrite",
            "properties and fairness, which the checkers then check in runs of their own (ADR 0029).",
            "Needs kind = \"module\"; without it, properties are not rewritten or checked.");
    private static final ConfigTableBuilder<RewriteLimits> REWRITE_LIMITS = METAMORPHIC.project(MetamorphicConfig::limits);
    static final Key<Integer> MAXIMUM_REWRITES = REWRITE_LIMITS.defaultedInteger(
            "max_rewrites", RewriteLimits::maximumRewrites, RewriteLimits.defaults().maximumRewrites(),
            "Rewrites applied to one body of a base (Init, Next, Inv, an operator or an expression).");
    static final Key<Integer> MAXIMUM_REWRITE_DEPTH = REWRITE_LIMITS.defaultedInteger(
            "max_rewrite_depth", RewriteLimits::maximumRewriteDepth, RewriteLimits.defaults().maximumRewriteDepth(),
            "Rewrites stacked on one node.");
    static final Key<Integer> MAXIMUM_REWRITE_GROWTH = REWRITE_LIMITS.defaultedInteger(
            "max_rewrite_growth", RewriteLimits::maximumGrowth, RewriteLimits.defaults().maximumGrowth(),
            "Times its original size a rewritten body may grow, so rules that duplicate a parameter",
            "cannot double a body with every rewrite.");
    static final Key<Integer> MAXIMUM_REWRITE_TEMPORAL_OPERATORS = REWRITE_LIMITS.defaultedInteger(
            "max_rewrite_temporal_operators", RewriteLimits::maximumTemporalOperators,
            RewriteLimits.defaults().maximumTemporalOperators(),
            "Temporal operators a rewritten body may reach (ADR 0030); a rule that would add more does",
            "not apply, so rules that copy a temporal operand cannot nest copies that TLC's tableau",
            "construction does not finish.");
    private static final ConfigTableBuilder<MetamorphicConfig.Adoption> ADOPTION = METAMORPHIC.project(MetamorphicConfig::adoption);
    static final Key<Optional<Path>> BASE_CORPUS = ADOPTION.optional(
            "base_corpus", ConfigValueType.OPTIONAL_PATH, MetamorphicConfig.Adoption::baseCorpus, new Absent<>(),
            "pbt or gbt corpus, relative to this config file, whose 04quality-pass entries are adopted:",
            "each is combined with random rewrite bytes (ADR 0016 §6). It is read, never written.");
    static final Key<Double> ADOPT_RATIO = ADOPTION.optional(
            "adopt_ratio", ConfigValueType.NUMBER, MetamorphicConfig.Adoption::ratio,
            new Constant<>(MetamorphicConfig.Adoption.defaults().ratio()),
            "Share of a generation adopted from base_corpus; the mutator and PBT fill the rest.");

    static final Key<Integer> MINIMUM_GRAPH_NODES = GRAPH_LIMITS.defaultedInteger(
            "min_graph_nodes", GraphLimits::minimumNodes, GraphLimits.DEFAULT_MINIMUM_NODES,
            "Minimum nodes of the control graph of a graph input (ADR 0023). The graph has a spine",
            "0 -> 1 -> ... -> N-1, so a graph of N nodes is up to N - 1 steps deep.");
    static final Key<Integer> MAXIMUM_GRAPH_NODES = GRAPH_LIMITS.defaultedInteger(
            "max_graph_nodes", GraphLimits::maximumNodes, GraphLimits.DEFAULT_MAXIMUM_NODES,
            "Maximum nodes of the control graph of a graph input; node 0 is initial.");
    static final Key<Integer> MAXIMUM_EXTRA_SUCCESSORS = GRAPH_LIMITS.defaultedInteger(
            "max_extra_successors", GraphLimits::maximumExtraSuccessors, GraphLimits.DEFAULT_MAXIMUM_EXTRA_SUCCESSORS,
            "Maximum successors of one node besides its spine successor: back edges, self-loops",
            "and forward skips of at most two nodes.");
    static final Key<Integer> MAXIMUM_GRAPH_STEPS = GRAPH_LIMITS.optionalInteger(
            "max_steps", GraphLimits::maximumSteps, MAXIMUM_GRAPH_NODES,
            "Cap on the step bound of a graph input, which each input draws between half its",
            "node count and its node count minus one. Defaults to max_graph_nodes.");
    static final Key<Integer> MAXIMUM_GUARDS = GRAPH_LIMITS.defaultedInteger(
            "max_guards", GraphLimits::maximumGuards, GraphLimits.DEFAULT_MAXIMUM_GUARDS,
            "Maximum tautological guards of one edge, drawn from the rule module that rules",
            "names (ADR 0023 §6). Without rules, edges have no guards.");
    static final Key<Boolean> GRAPH_PROPERTIES = GRAPH_LIMITS.optional(
            "properties", ConfigValueType.BOOLEAN, GraphLimits::properties, new Constant<>(GraphLimits.DEFAULT_PROPERTIES),
            "Also give each graph module a temporal property and fairness conditions over its edges",
            "(ADR 0027 §8). gbt does not check them; an mt corpus over it with temporal_rules does.",
            "Setting it changes how every graph input decodes.");
    static final RuleLibrarySchema GUARD_RULES = new RuleLibrarySchema(
            GRAPH.project(FuzzTlaConfig::graphGuards), "", ConfigValueType.EXAMPLE_RULES, "guard rule",
            "Rule module of the edge guards of graph inputs, relative to this config file",
            "(ADR 0023 §6): each guard is an instance A = B of one of its rules. Setting it",
            "changes how every graph input decodes.");

    private static final ConfigTableBuilder<ToolsConfig> TOOLS = new ConfigTableBuilder<>("tools", FuzzTlaConfig::tools);
    private static final Map<ToolJar, Key<Optional<Path>>> TOOL_JARS = toolJars();

    /** The generic checker's table: either every key or none, which a fresh config shows as Manyan. */
    private static final ConfigTableBuilder<Optional<GenericCheckerConfig>> GENERIC =
            new ConfigTableBuilder<>("generic", FuzzTlaConfig::tools).project(ToolsConfig::generic);
    static final Key<Optional<String>> GENERIC_NAME = GENERIC.optional(
            "name", ConfigValueType.optional(ConfigValueType.STRING, GenericCheckerConfig.EXAMPLE.name()),
            checker -> checker.map(GenericCheckerConfig::name), new Absent<>(),
            "A model checker that claims compatibility with TLC or Apalache, which the generic checker",
            "stage runs (ADR 0033). fuzztla init --generic FILE writes this table from FILE and copies",
            "its executable into tools/; generic/ in the repository holds examples. The first",
            "four keys go together. name is the tool's name in progress output and reports.");
    static final Key<Optional<GenericCompatibility>> GENERIC_COMPATIBILITY = GENERIC.optional(
            "compatibility",
            ConfigValueType.optional(ConfigValueType.GENERIC_COMPATIBILITY, GenericCheckerConfig.EXAMPLE.compatibility()),
            checker -> checker.map(GenericCheckerConfig::compatibility), new Absent<>(),
            "\"tlc\" or \"apalache\": the checker whose configuration file and exit statuses the tool follows.");
    static final Key<Optional<Path>> GENERIC_EXECUTABLE = GENERIC.optional(
            "executable", ConfigValueType.optionalPath(GenericCheckerConfig.EXAMPLE.executable()),
            checker -> checker.map(GenericCheckerConfig::executable), new Absent<>(),
            "The tool, relative to this config file.");
    static final Key<Optional<List<String>>> GENERIC_ARGUMENTS = GENERIC.optional(
            "arguments", ConfigValueType.optional(ConfigValueType.STRINGS, GenericCheckerConfig.EXAMPLE.arguments()),
            checker -> checker.map(GenericCheckerConfig::arguments), new Absent<>(),
            "The command line, one element per argument. An element may contain the placeholders",
            "{dir}, {module}, {module_name}, {config}, {init}, {next}, {inv}, {temporal}, {length}",
            "{ir}, {workers} and {cache}. Set tool parallelism to the CPUs reserved for each invocation.");
    static final Key<Optional<GenericErrors>> GENERIC_ERRORS = GENERIC.optional(
            "errors", ConfigValueType.optional(ConfigValueType.GENERIC_ERRORS,
                    GenericCheckerConfig.EXAMPLE.capabilities().errors()),
            checker -> checker.map(value -> value.capabilities().errors()), new Absent<>(),
            "Optional, \"exact\" if omitted: compare the exit statuses as the compatibility defines them.",
            "\"nonzero\": compare only whether the tool exits 0, for a tool whose other statuses differ",
            "(ADR 0033 §7). A process killed by a fatal signal, such as 139 for SIGSEGV, still crashes.");
    static final Key<Optional<Boolean>> GENERIC_FAIRNESS = GENERIC.optional(
            "fairness", ConfigValueType.optional(ConfigValueType.BOOLEAN,
                    GenericCheckerConfig.EXAMPLE.capabilities().fairness()),
            checker -> checker.map(value -> value.capabilities().fairness()), new Absent<>(),
            "Optional, true if omitted. false generates no weak or strong fairness, in the",
            "specification or in properties, for every checker of the corpus (ADR 0033 §8).");
    static final Key<Optional<Boolean>> GENERIC_APALACHE = GENERIC.optional(
            "apalache", ConfigValueType.optional(ConfigValueType.BOOLEAN,
                    GenericCheckerConfig.EXAMPLE.capabilities().apalache()),
            checker -> checker.map(value -> value.capabilities().apalache()), new Absent<>(),
            "Optional, true if omitted. false generates no operators of the Apalache and Variants",
            "modules, the folds and variants, for every checker of the corpus, and gives the tool its",
            "module without them in EXTENDS (ADR 0033 §8).");

    static final Key<Optional<List<String>>> GENERIC_FILES = GENERIC.optional(
            "files", ConfigValueType.optional(ConfigValueType.STRINGS, List.of()),
            checker -> checker.map(value -> value.command().files().stream().map(Path::toString).toList()), new Absent<>(),
            "Optional companion files, relative to this config; init copies them beside the executable.");
    static final Key<Optional<List<String>>> GENERIC_CONFIG_LINES = GENERIC.optional(
            "config_lines", ConfigValueType.optional(ConfigValueType.STRINGS, List.of()),
            checker -> checker.map(GenericCheckerConfig::configLines), new Absent<>(),
            "Optional literal lines appended to each tool configuration; no placeholder expansion.");
    static final Key<Optional<Boolean>> GENERIC_PROPERTIES = GENERIC.optional(
            "properties", ConfigValueType.optional(ConfigValueType.BOOLEAN, true),
            checker -> checker.map(value -> value.capabilities().properties()), new Absent<>(),
            "Optional, true by default. false restricts generation and checking to state invariants.");
    static final Key<Optional<GenericParallelism>> GENERIC_PARALLELISM = GENERIC.optional(
            "parallelism", ConfigValueType.optional(ConfigValueType.GENERIC_PARALLELISM, GenericParallelism.PROCESSES),
            checker -> checker.map(value -> value.command().parallelism()), new Absent<>(),
            "processes (default): workers counts concurrent invocations. threads: workers counts",
            "threads per invocation and reserves that many CPUs. {workers} expands to the reserved CPUs.");
    static final Key<Optional<List<String>>> GENERIC_PREPARE = GENERIC.optional(
            "prepare", ConfigValueType.optional(ConfigValueType.STRINGS, List.of()),
            checker -> checker.map(GenericCheckerConfig::prepare).filter(prepare -> !prepare.isEmpty()), new Absent<>(),
            "Optional command line of a prepare phase, such as a build, with the placeholders of",
            "arguments. It runs first, in the same {dir} and {cache}, and concurrently across workers.",
            "The run phase (arguments) follows only if it exits 0; otherwise its exit status is the verdict.");
    static final Key<Optional<Integer>> GENERIC_RUN_WORKERS = GENERIC.optional(
            "run_workers", ConfigValueType.optional(ConfigValueType.INTEGER, 1),
            checker -> checker.flatMap(value -> value.command().phases().runWorkers()), new Absent<>(),
            "Optional, unlimited if omitted: the most run phases that execute at once, such as 1 for",
            "one GPU. Invocations wait for a run without a timeout; each phase has timeout_sec.");
    static final Key<Optional<Path>> GENERIC_CACHE_DIR = GENERIC.optional(
            "cache_dir", ConfigValueType.optionalPath(Path.of(".cache")),
            checker -> checker.flatMap(value -> value.command().cacheDirectory()), new Absent<>(),
            "Optional root of the directories {cache} names, one per concurrent invocation and kept",
            "between runs, relative to this config. If omitted: $XDG_CACHE_HOME/fuzztla/<name>, by",
            "default ~/.cache/fuzztla/<name>.");

    private static final ConfigTableBuilder<SeedConfig> SEEDS = new ConfigTableBuilder<>("seeds", FuzzTlaConfig::seeds);
    static final Key<Long> GENERATOR_SEED = SEEDS.key(
            "generator", ConfigValueType.LONG, SeedConfig::generator,
            "Nonnegative seed of every generator worker's random stream (ADR 0026). fuzztla init",
            "draws the three seeds of this table; change them only before the first run.");
    static final Key<Integer> TLC_FINGERPRINT = SEEDS.integer(
            "tlc_fp", SeedConfig::tlcFingerprint,
            "TLC's -fp, its fingerprint polynomial, 0.." + (SeedConfig.TLC_FINGERPRINT_POLYNOMIALS - 1)
                    + ", for every TLC stage.");
    static final Key<Long> TLC_SEED = SEEDS.key(
            "tlc_seed", ConfigValueType.LONG, SeedConfig::tlcSeed,
            "TLC's -seed, for operators that draw random values, for every TLC stage.");

    /** Every table of the document, in the order a configuration file declares them. */
    static final List<Table> TABLES = tables();

    private ConfigSchema() {}

    /** Returns the keys of one checker stage. */
    static CheckerKeys checker(CorpusStage stage) {
        var keys = CHECKER_KEYS.get(Objects.requireNonNull(stage, "stage"));
        Preconditions.require(keys != null, stage + " is not a checker stage");
        return keys;
    }

    /**
     * Returns the keys one table may declare directly: the keys declared in it and the names of
     * the tables nested immediately inside it. The empty path denotes the root of the document.
     */
    static Set<String> expectedKeys(String path) {
        return keys(path, key -> true);
    }

    /**
     * Returns the keys one table must declare directly: the keys declared without a default and
     * the names of the required tables nested immediately inside it.
     */
    static Set<String> requiredKeys(String path) {
        return keys(path, key -> !key.isOptional(), table -> !table.optional());
    }

    private static Set<String> keys(String path, Predicate<Key<?>> filter) {
        return keys(path, filter, table -> true);
    }

    private static Set<String> keys(
            String path, Predicate<Key<?>> keyFilter, Predicate<Table> nestedFilter) {
        Objects.requireNonNull(path, "path");
        var expected = new LinkedHashSet<String>();
        for (var table : TABLES) {
            if (table.path().equals(path)) {
                table.keys().stream().filter(keyFilter).forEach(key -> expected.add(key.name()));
            }
            if (table.parentPath().equals(path) && nestedFilter.test(table)) {
                expected.add(table.name());
            }
        }
        return Set.copyOf(expected);
    }

    /** Renders a complete configuration file, including its documentation. */
    static String render(FuzzTlaConfig config) {
        Objects.requireNonNull(config, "config");
        return TABLES.stream()
                .map(table -> String.join("\n", table.render(config)))
                .collect(Collectors.joining("\n\n", "", "\n"));
    }

    private static List<Table> tables() {
        // The seeds come first: they are the one table init draws afresh for every corpus.
        var tables = new ArrayList<>(
                List.of(SEEDS.build(), GENERATOR.build(), WORKFLOW.build(), INPUTS.build(), PARSER.build()));
        CorpusStage.checkerBranches().forEach(stage -> tables.add(CHECKER_TABLES.get(stage)));
        tables.add(PBT.build());
        tables.add(MUTATOR.build());
        tables.add(METAMORPHIC.buildOptional());
        tables.add(GRAPH.buildOptional());
        tables.add(TOOLS.buildOptional());
        tables.add(GENERIC.buildOptional());
        return List.copyOf(tables);
    }

    /** One optional key per tool, so a new tool is a new {@link ToolJar} constant. */
    private static Map<ToolJar, Key<Optional<Path>>> toolJars() {
        var keys = new EnumMap<ToolJar, Key<Optional<Path>>>(ToolJar.class);
        for (var tool : ToolJar.values()) {
            keys.put(tool, TOOLS.optional(
                    tool.configKey(), ConfigValueType.optionalPath(ToolsConfig.DIRECTORY.resolve(tool.fileName())),
                    tools -> tools.jar(tool), new Absent<>(),
                    "The " + tool.configKey() + " JAR this corpus runs, relative to this config file (ADR 0025 §3);",
                    "fuzztla init copies it here. Without it, FuzzTLA's own release runs."));
        }
        return Map.copyOf(keys);
    }

    /**
     * Reads the {@code [tools]} and {@code [generic]} tables, with the paths still relative to the
     * config file.
     */
    static ToolsConfig readTools(Map<String, TomlTable> tables) throws ConfigException {
        var jars = new EnumMap<ToolJar, Path>(ToolJar.class);
        for (var entry : TOOL_JARS.entrySet()) {
            var jar = entry.getValue().read(tables);
            if (jar.isPresent()) {
                jars.put(entry.getKey(), jar.get());
            }
        }
        return new ToolsConfig(jars, readGeneric(tables));
    }

    /** Returns the keys a generic checker file must set: those of the checker, not its capabilities. */
    static Set<String> requiredGenericKeys() {
        return Set.of(GENERIC_NAME.name(), GENERIC_COMPATIBILITY.name(), GENERIC_EXECUTABLE.name(),
                GENERIC_ARGUMENTS.name());
    }

    /** The path of the generic checker's table. */
    static String genericPath() {
        return GENERIC_NAME.tablePath();
    }

    /**
     * Reads the {@code [generic]} table: a checker when it sets every key, none when it sets none,
     * with the executable still relative to the config file.
     */
    static Optional<GenericCheckerConfig> readGeneric(Map<String, TomlTable> tables) throws ConfigException {
        var name = GENERIC_NAME.read(tables);
        var compatibility = GENERIC_COMPATIBILITY.read(tables);
        var executable = GENERIC_EXECUTABLE.read(tables);
        var arguments = GENERIC_ARGUMENTS.read(tables);
        var errors = GENERIC_ERRORS.read(tables);
        var fairness = GENERIC_FAIRNESS.read(tables);
        var apalache = GENERIC_APALACHE.read(tables);
        var keys = List.of(GENERIC_NAME, GENERIC_COMPATIBILITY, GENERIC_EXECUTABLE, GENERIC_ARGUMENTS);
        var values = List.of(name, compatibility, executable, arguments);
        var missing = new ArrayList<String>();
        for (var index = 0; index < keys.size(); index++) {
            if (values.get(index).isEmpty()) {
                missing.add(keys.get(index).name());
            }
        }
        if (missing.size() == keys.size()) {
            var optional = new ArrayList<String>();
            for (var key : List.of(GENERIC_ERRORS, GENERIC_FAIRNESS, GENERIC_APALACHE, GENERIC_FILES, GENERIC_CONFIG_LINES, GENERIC_PROPERTIES, GENERIC_PARALLELISM,
                    GENERIC_PREPARE, GENERIC_RUN_WORKERS, GENERIC_CACHE_DIR)) {
                if (key.read(tables).isPresent()) {
                    optional.add(key.name());
                }
            }
            if (!optional.isEmpty()) {
                throw new ConfigException(genericPath() + " sets " + String.join(", ", optional)
                        + " without the keys of a checker: " + String.join(", ", missing));
            }
            return Optional.empty();
        }
        if (!missing.isEmpty()) {
            throw new ConfigException("missing " + genericPath() + " keys: " + String.join(", ", missing));
        }
        return Optional.of(new GenericCheckerConfig(name.get(), compatibility.get(),
                new GenericCommand(executable.get(),
                        new GenericPhases(GENERIC_PREPARE.read(tables).orElse(List.of()), arguments.get(),
                                GENERIC_RUN_WORKERS.read(tables)),
                        GENERIC_FILES.read(tables).orElse(List.of()).stream().map(Path::of).toList(),
                        GENERIC_PARALLELISM.read(tables).orElse(GenericParallelism.PROCESSES),
                        GENERIC_CACHE_DIR.read(tables)),
                new GenericCapabilities(errors.orElse(GenericErrors.EXACT), fairness.orElse(true), apalache.orElse(true),
                        GENERIC_PROPERTIES.read(tables).orElse(true)),
                GENERIC_CONFIG_LINES.read(tables).orElse(List.of())));
    }

    private static Map<CorpusStage, CheckerKeys> checkerKeys() {
        var keys = new EnumMap<CorpusStage, CheckerKeys>(CorpusStage.class);
        for (var stage : CorpusStage.checkerBranches()) {
            var profile = CheckerProfile.of(stage);
            var defaults = profile.defaults();
            // A checker table may be omitted, so a corpus that does not run the checker (ADR 0016
            // §5) need not configure it; an omitted setting takes the checker's default.
            var table = new ConfigTableBuilder<>(stagePath(stage), config -> config.workflow().checker(stage));
            keys.put(stage, new CheckerKeys(
                    table.optionalInteger("max_entries", CheckerStageConfig::maximumEntries,
                            WORKFLOW_MAXIMUM_ENTRIES,
                            resultDirectoryDocumentation(stage), INHERITS_MAXIMUM_ENTRIES),
                    table.defaultedInteger("timeout_sec", CheckerStageConfig::timeoutSeconds,
                            defaults.timeoutSeconds(),
                            "Wall-clock limit for checking one generated specification."),
                    table.defaultedInteger("max_heap_mb", CheckerStageConfig::maximumHeapMegabytes,
                            defaults.maximumHeapMegabytes(), profile.heapDocumentation()),
                    table.defaultedInteger("workers", CheckerStageConfig::workers, defaults.workers(),
                            profile.workersDocumentation().toArray(String[]::new))));
            CHECKER_TABLES.put(stage, table.buildOptional());
        }
        return Map.copyOf(keys);
    }

    /** Returns the table path of one stage, so a stage is named the same way everywhere. */
    private static String stagePath(CorpusStage stage) {
        return WORKFLOW_PATH + "." + stage.metadataName();
    }

    private static String resultDirectoryDocumentation(CorpusStage stage) {
        return "Maximum combined occupancy of the " + stage.displayName() + " result directories.";
    }
}
