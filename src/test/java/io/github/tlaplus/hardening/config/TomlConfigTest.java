package io.github.tlaplus.hardening.config;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tlaplus.hardening.corpus.CorpusStage;
import io.github.tlaplus.hardening.corpus.ShallowPattern;
import io.github.tlaplus.hardening.gen.CollectionLimits;
import io.github.tlaplus.hardening.gen.ExpressionCategory;
import io.github.tlaplus.hardening.gen.GraphLimits;
import io.github.tlaplus.hardening.gen.engine.ExpressionKind;
import io.github.tlaplus.hardening.gen.engine.GeneralExpressionKind;
import io.github.tlaplus.hardening.gen.engine.IntegerExpressionKind;
import io.github.tlaplus.hardening.gen.rewrite.RewriteLimits;
import io.github.tlaplus.hardening.mutation.MutationOperator;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TomlConfigTest {
    private static final String DEFAULT_OPERATOR_WEIGHTS = "weights = { random_byte = 8, bitflip = 8,"
            + " parity_flip = 8, copy = 4, duplicate = 1, insert = 1, erase = 1, splice = 1 }";
    private static final String DEFAULT_SHALLOW_PATTERNS = "shallow_patterns = [\"vacuous_pass\","
            + " \"initial_state_violation\", \"early_failure\", \"no_discovering_action\","
            + " \"counter_only_progress\"]";

    @Test
    void renderedDefaultsMatchThePreRefactorFixture() throws Exception {
        try (var fixture = getClass().getResourceAsStream("/config/default.toml.template")) {
            // Only the Apalache and generic worker defaults are host-dependent. WorkflowConfigTest pins its
            // CPU-count formula; all other defaults and formatting remain fixed byte-for-byte.
            var expected = new String(fixture.readAllBytes(), UTF_8)
                    .replace("${APALACHE_WORKERS}", Integer.toString(CheckerProfile.APALACHE.defaults().workers()))
                    .replace("${GENERIC_WORKERS}", Integer.toString(CheckerProfile.GENERIC.defaults().workers()));
            assertArrayEquals(expected.getBytes(UTF_8),
                    TomlConfig.render(FuzzTlaConfig.defaults()).getBytes(UTF_8));
        }
    }

    @Test
    void renderedDefaultsRoundTripThroughTheStrictParser(@TempDir Path directory) throws Exception {
        var path = directory.resolve("config.toml");
        TomlConfig.writeNew(path, FuzzTlaConfig.defaults());

        assertEquals(FuzzTlaConfig.defaults(), TomlConfig.read(path));
        assertTrue(Files.readString(path)
                .contains("[workflow]\n"
                        + "# Maximum number of unique entries across every workflow directory.\n"
                        + "# A stage table that omits max_entries inherits this value.\n"
                        + "max_entries = 1000"));
        assertTrue(Files.readString(path).contains("timeout_sec = 30"));
        assertTrue(Files.readString(path).contains("max_nodes = 128"));
        assertTrue(Files.readString(path).contains("max_action_operators = 2"));
        assertTrue(Files.readString(path).contains("max_action_depth = 3"));
        assertTrue(Files.readString(path)
                .contains("weights = { name = 8, always = 16, eventually = 16, leads_to = 16, enum_set = 16 }"));
        assertTrue(Files.readString(path)
                .contains("ignore = [\"unbound\", \"exotic\"]"));
        assertTrue(Files.readString(path).contains("max_input_bytes = 10240"));
        assertTrue(Files.readString(path).contains("max_heap_mb = 512"));
        assertTrue(Files.readString(path).contains("workers = 1"));
        assertTrue(Files.readString(path)
                .contains("[workflow.apalache]\n"
                        + "# Maximum combined occupancy of the Apalache result directories.\n"
                        + "# Defaults to workflow.max_entries.\n"
                        + "# max_entries = 1000\n"
                        + "# Wall-clock limit for checking one generated specification.\n"
                        + "timeout_sec = 30\n"
                        + "# Maximum heap allocated to each persistent Apalache worker JVM.\n"
                        + "max_heap_mb = 1024\n"
                        + "# Number of concurrent FuzzTLA Apalache workers.\n"
                        + "# Initialized to half the available processors, rounded down (at least one).\n"
                        + "workers = "
                        + CheckerProfile.APALACHE.defaults().workers()));
        assertTrue(Files.readString(path).contains("richness_cohorts = 10"));
        assertTrue(Files.readString(path).contains("richness_nesting_base = 2.0"));
        assertTrue(Files.readString(path).contains("richness_threshold_base = 1.5"));
    }

    /** adopt is provenance of the adoption source (ADR 0016 §6), not an edit the mutator could draw. */
    @Test
    void rejectsAWeightForAdopt(@TempDir Path directory) throws Exception {
        var document = TomlConfig.render(FuzzTlaConfig.defaults()).replace("splice = 1 }", "splice = 1, adopt = 1 }");
        var failure = assertInvalid(directory, document);
        assertTrue(failure.getMessage().contains("unknown mutation operator 'adopt'"), failure.getMessage());
    }

    /** The rule module's classpath resolves against the config file, like the generator's. */
    @Test
    void readsTheRuleModuleAndItsWeights(@TempDir Path directory) throws Exception {
        var document = withRules(TomlConfig.render(FuzzTlaConfig.defaults()), "metamorphic");
        var metamorphic = readConfig(directory, document).metamorphic();
        assertEquals(new RuleLibraryConfig.RuleModule("Rewrites", List.of(directory.resolve("rules").toAbsolutePath().normalize())),
                metamorphic.rules().module().orElseThrow());
        assertEquals(Map.of("AddSub", 3, "DoubleNeg", 0), metamorphic.rules().weights());
        assertEquals(RewriteLimits.defaults(), metamorphic.limits());
        var withoutTable = TomlConfig.render(FuzzTlaConfig.defaults());
        withoutTable = withoutTable.substring(0, withoutTable.indexOf("\n[metamorphic]"));
        assertEquals(MetamorphicConfig.defaults(), readConfig(directory, withoutTable).metamorphic());
    }

    /** The temporal rule module (ADR 0027 §1) is read like the rewrite rules, under prefixed keys. */
    @Test
    void readsTheTemporalRuleModuleAndItsWeights(@TempDir Path directory) throws Exception {
        var defaults = TomlConfig.render(FuzzTlaConfig.defaults());
        var document = defaults
                .replace("# temporal_rules = { module = \"TemporalRewrites\", classpath = [\"../libraries/rewrites\"] }",
                        "temporal_rules = { module = \"TemporalRewrites\", classpath = [\"rules\"] }")
                .replace("temporal_weights = {}", "temporal_weights = { WFDef = 4 }");
        var metamorphic = readConfig(directory, document).metamorphic();
        assertEquals(new RuleLibraryConfig(Optional.of(new RuleLibraryConfig.RuleModule(
                        "TemporalRewrites", List.of(directory.resolve("rules").toAbsolutePath().normalize()))),
                        Map.of("WFDef", 4)),
                metamorphic.temporalRules());
        assertEquals(RuleLibraryConfig.none(), metamorphic.rules(), "the two rule modules are independent");
        assertEquals(RuleLibraryConfig.none(), readConfig(directory, defaults).metamorphic().temporalRules());
    }

    /** [graph] names the rule module of the edge guards as [metamorphic] names its rewrites. */
    @Test
    void readsTheGuardRuleModuleAndItsWeights(@TempDir Path directory) throws Exception {
        var defaults = TomlConfig.render(FuzzTlaConfig.defaults());
        var config = readConfig(directory, withRules(defaults, "graph"));
        assertEquals(new RuleLibraryConfig(Optional.of(new RuleLibraryConfig.RuleModule(
                        "Rewrites", List.of(directory.resolve("rules").toAbsolutePath().normalize()))),
                        Map.of("AddSub", 3, "DoubleNeg", 0)),
                config.graphGuards());
        assertEquals(RuleLibraryConfig.none(), config.metamorphic().rules(), "the tables are independent");
        assertEquals(RuleLibraryConfig.none(), readConfig(directory, defaults).graphGuards());
    }

    /** [tools] names the corpus's tool JARs relative to the file; a missing key runs the staged release. */
    @Test
    void readsTheToolJars(@TempDir Path directory) throws Exception {
        var defaults = TomlConfig.render(FuzzTlaConfig.defaults());
        assertEquals(ToolsConfig.none(), readConfig(directory, defaults).tools());
        var installed = TomlConfig.render(FuzzTlaConfig.defaults().withTools(ToolsConfig.none().installed()));
        assertTrue(installed.contains("\napalache = \"tools/apalache.jar\"\n"), installed);
        var tools = readConfig(directory, installed).tools();
        for (var tool : ToolJar.values()) {
            assertEquals(Optional.of(directory.resolve("tools").resolve(tool.fileName()).toAbsolutePath().normalize()),
                    tools.jar(tool));
        }
    }

    /**
     * [generic] names the generic checker with its executable relative to the file, and a fresh
     * configuration shows Manyan commented out (ADR 0033).
     */
    @Test
    void readsTheGenericChecker(@TempDir Path directory) throws Exception {
        var defaults = TomlConfig.render(FuzzTlaConfig.defaults());
        assertTrue(defaults.contains("\n# executable = \"tools/manyan\"\n"), defaults);
        assertEquals(Optional.empty(), readConfig(directory, defaults).tools().generic());

        var checker = new GenericCheckerConfig("Manyan", GenericCompatibility.APALACHE, Path.of("tools/manyan"),
                List.of("-symbolic", "-length", "{length}", "{module}"));
        var rendered = TomlConfig.render(FuzzTlaConfig.defaults().withTools(ToolsConfig.none().withGeneric(checker)));
        assertTrue(rendered.contains("\ncompatibility = \"apalache\"\n"), rendered);
        assertEquals(Optional.of(checker.withExecutable(directory.resolve("tools/manyan").toAbsolutePath().normalize())),
                readConfig(directory, rendered).tools().generic());
    }

    /** The four [generic] keys go together, and an argument names only known placeholders. */
    @Test
    void rejectsAPartialOrUnknownGenericChecker(@TempDir Path directory) throws Exception {
        var defaults = TomlConfig.render(FuzzTlaConfig.defaults());

        var partial = assertInvalid(directory, defaults.replace("# name = \"Manyan\"", "name = \"Manyan\""));
        assertEquals("missing generic keys: compatibility, executable, arguments", partial.getMessage());

        var complete = defaults.replace("# name = ", "name = ").replace("# compatibility = ", "compatibility = ")
                .replace("# executable = ", "executable = ").replace("# arguments = ", "arguments = ");
        var unknown = assertInvalid(directory, complete.replace("\"{config}\"", "\"{cfg}\""));
        assertTrue(unknown.getMessage().contains("unknown placeholder {cfg} in '{cfg}'"), unknown.getMessage());
        var compatibility = assertInvalid(directory, complete.replace("compatibility = \"tlc\"", "compatibility = \"tlc2\""));
        assertTrue(compatibility.getMessage().contains("unknown compatibility 'tlc2'"), compatibility.getMessage());
    }

    /** Running generic needs its table, and the arguments name the module in one representation. */
    @Test
    void rejectsAGenericCheckerItCannotRun(@TempDir Path directory) throws Exception {
        var defaults = TomlConfig.render(FuzzTlaConfig.defaults());
        var listed = defaults.replace("checkers = [\"tlc\", \"apalache\"]", "checkers = [\"tlc\", \"generic\"]");
        assertTrue(assertInvalid(directory, listed).getMessage().contains("there is no [generic] table"));

        var complete = listed.replace("# name = ", "name = ").replace("# compatibility = ", "compatibility = ")
                .replace("# executable = ", "executable = ").replace("# arguments = ", "arguments = ");
        assertEquals(List.of(CorpusStage.TLC, CorpusStage.GENERIC),
                readConfig(directory, complete).workflow().enabledCheckers().stages());
        var both = assertInvalid(directory, complete.replace("\"{config}\"", "\"{ir}\""));
        assertTrue(both.getMessage().contains("{module} or as {ir}, not both"), both.getMessage());

        // corpus115-manyan: the generic checker alone ran a generation, then the quality gate failed.
        var alone = complete.replace("checkers = [\"tlc\", \"generic\"]", "checkers = [\"generic\"]");
        assertEquals("workflow.checkers omits tlc, whose metadata the quality gate selects parents by;"
                + " set mutator.enabled = false", assertInvalid(directory, alone).getMessage());
        var unmutated = readConfig(directory, alone.replace("\nenabled = true\n", "\nenabled = false\n"));
        assertEquals(List.of(CorpusStage.GENERIC), unmutated.workflow().enabledCheckers().stages());
        assertEquals(0.0, unmutated.mutator().mutantRatio());
    }

    /**
     * prepare and run_workers describe a tool in two phases; they round-trip, take the placeholders
     * of arguments, and need the checker's keys (ADR 0033, revision of 2026-12-04).
     */
    @Test
    void readsTheGenericPhases(@TempDir Path directory) throws Exception {
        var defaults = TomlConfig.render(FuzzTlaConfig.defaults());
        assertTrue(defaults.contains("\n# prepare = []\n") && defaults.contains("\n# run_workers = 1\n"), defaults);
        var alone = assertInvalid(directory, defaults.replace("# prepare = []", "prepare = [\"build\"]"));
        assertTrue(alone.getMessage().startsWith("generic sets prepare without the keys of a checker"), alone.getMessage());

        var complete = defaults.replace("# name = ", "name = ").replace("# compatibility = ", "compatibility = ")
                .replace("# executable = ", "executable = ").replace("# arguments = ", "arguments = ");
        var phases = complete.replace("# prepare = []", "prepare = [\"build\", \"{cache}\", \"{module}\"]")
                .replace("# run_workers = 1", "run_workers = 2");
        var read = readConfig(directory, phases).tools().generic().orElseThrow();
        assertEquals(new GenericPhases(List.of("build", "{cache}", "{module}"), read.arguments(), Optional.of(2)),
                read.command().phases());
        assertTrue(read.names(GenericPlaceholder.CACHE), "a placeholder of prepare alone counts");
        assertEquals(read, readConfig(directory, TomlConfig.render(FuzzTlaConfig.defaults()
                .withTools(ToolsConfig.none().withGeneric(read)))).tools().generic().orElseThrow());

        var zero = assertInvalid(directory, phases.replace("run_workers = 2", "run_workers = 0"));
        assertTrue(zero.getMessage().contains("generic.run_workers must be at least 1"), zero.getMessage());
        var unknown = assertInvalid(directory, phases.replace("\"build\"", "\"{cfg}\""));
        assertTrue(unknown.getMessage().contains("generic.prepare: unknown placeholder {cfg}"), unknown.getMessage());
        var both = assertInvalid(directory, phases.replace("\"build\"", "\"{ir}\""));
        assertTrue(both.getMessage().contains("{module} or as {ir}, not both"), both.getMessage());
    }

    /** Only the generic checker, a native process, takes max_heap_mb = 0: no memory limit (ADR 0033 §9). */
    @Test
    void acceptsAZeroMemoryLimitForTheGenericCheckerAlone(@TempDir Path directory) throws Exception {
        var defaults = TomlConfig.render(FuzzTlaConfig.defaults());
        var unlimited = withHeap(defaults, CorpusStage.GENERIC, 0);
        assertEquals(0, readConfig(directory, unlimited).workflow().checker(CorpusStage.GENERIC).maximumHeapMegabytes());

        var tlc = assertInvalid(directory, withHeap(defaults, CorpusStage.TLC, 0));
        assertEquals("workflow.tlc.max_heap_mb must be at least 1", tlc.getMessage());
    }

    /** Sets max_heap_mb in the table of one checker of a rendered configuration. */
    private static String withHeap(String rendered, CorpusStage stage, int megabytes) {
        var table = rendered.indexOf("[workflow." + stage.metadataName() + "]\n");
        var key = rendered.indexOf("\nmax_heap_mb = ", table) + 1;
        var end = rendered.indexOf('\n', key);
        return rendered.substring(0, key) + "max_heap_mb = " + megabytes + rendered.substring(end);
    }

    /**
     * errors is optional and "exact" when omitted; "nonzero" compares the exit status alone, which
     * the graph oracle cannot use (ADR 0033 §7).
     */
    @Test
    void readsTheErrorsModeOfAGenericChecker(@TempDir Path directory) throws Exception {
        var defaults = TomlConfig.render(FuzzTlaConfig.defaults());
        assertTrue(defaults.contains("\n# errors = \"exact\"\n"), defaults);
        var complete = defaults.replace("checkers = [\"tlc\", \"apalache\"]", "checkers = [\"tlc\", \"generic\"]")
                .replace("# name = ", "name = ").replace("# compatibility = ", "compatibility = ")
                .replace("# executable = ", "executable = ").replace("# arguments = ", "arguments = ");
        assertEquals(GenericErrors.EXACT, readConfig(directory, complete).tools().generic().orElseThrow().capabilities().errors());

        var nonzero = complete.replace("# errors = \"exact\"", "errors = \"nonzero\"");
        assertEquals(GenericErrors.NONZERO, readConfig(directory, nonzero).tools().generic().orElseThrow().capabilities().errors());
        var unknown = assertInvalid(directory, complete.replace("# errors = \"exact\"", "errors = \"zero\""));
        assertTrue(unknown.getMessage().contains("unknown errors mode 'zero'"), unknown.getMessage());
        var alone = assertInvalid(directory, defaults.replace("# errors = \"exact\"", "errors = \"nonzero\""));
        assertEquals("generic sets errors without the keys of a checker: name, compatibility, executable, arguments",
                alone.getMessage());
        var graph = assertInvalid(directory, nonzero.replace("technique = \"pbt\"", "technique = \"gbt\""));
        assertTrue(graph.getMessage().contains("does not apply to gbt"), graph.getMessage());
        var replay = assertInvalid(directory, nonzero.replace("replay = false", "replay = true"));
        assertTrue(replay.getMessage().contains("does not apply to workflow.replay"), replay.getMessage());
    }

    /** replay is off unless asked for, and needs a technique whose counterexamples it can replay (ADR 0034 §7). */
    @Test
    void readsReplay(@TempDir Path directory) throws Exception {
        var defaults = TomlConfig.render(FuzzTlaConfig.defaults());
        assertTrue(defaults.contains("\nreplay = false\n"), defaults);
        assertFalse(readConfig(directory, defaults).workflow().replay());

        var enabled = defaults.replace("replay = false", "replay = true");
        assertTrue(readConfig(directory, enabled).workflow().replay());
        var metamorphic = assertInvalid(directory, enabled.replace("technique = \"pbt\"", "technique = \"mt\""));
        assertEquals("workflow.replay does not apply to technique = \"mt\"", metamorphic.getMessage());
    }

    /**
     * fairness = false and apalache = false shape what every checker gets (ADR 0033 §8), but only
     * while the generic checker runs.
     */
    @Test
    void restrictsGenerationToTheCapabilitiesOfTheGenericChecker(@TempDir Path directory) throws Exception {
        var defaults = TomlConfig.render(FuzzTlaConfig.defaults());
        assertTrue(defaults.contains("\n# fairness = true\n"), defaults);
        assertTrue(defaults.contains("\n# apalache = true\n"), defaults);
        var table = defaults.replace("# name = ", "name = ").replace("# compatibility = ", "compatibility = ")
                .replace("# executable = ", "executable = ").replace("# arguments = ", "arguments = ")
                .replace("# fairness = true", "fairness = false").replace("# apalache = true", "apalache = false");

        var idle = readConfig(directory, table);
        assertEquals(new GenericCapabilities(GenericErrors.EXACT, false, false),
                idle.tools().generic().orElseThrow().capabilities());
        assertEquals(FuzzTlaConfig.defaults().generator(), idle.generator(), "generic does not run");

        var generator = readConfig(directory,
                table.replace("checkers = [\"tlc\", \"apalache\"]", "checkers = [\"tlc\", \"generic\"]")).generator();
        assertEquals(0, generator.modules().maximumFairnessConditions());
        assertTrue(generator.ignoredCategories().containsAll(
                Set.of(ExpressionCategory.FAIRNESS, ExpressionCategory.FOLD, ExpressionCategory.VARIANT)));
        assertTrue(generator.ignoredCategories().containsAll(FuzzTlaConfig.defaults().generator().ignoredCategories()));
    }

    /** A generic checker file holds exactly the [generic] table; the shipped examples are such files. */
    @Test
    void readsAGenericCheckerFile(@TempDir Path directory) throws Exception {
        var examples = Path.of("generic").toAbsolutePath();
        var manyan = TomlConfig.readGeneric(examples.resolve("manyan.toml"));
        assertEquals(GenericCompatibility.TLC, manyan.compatibility());
        var staged = examples.resolveSibling("target/checkers/manyan").normalize();
        assertEquals(staged.resolve("manyan"), manyan.executable());
        assertEquals(List.of(staged.resolve("VERSION")), manyan.command().files());
        assertEquals(GenericCompatibility.APALACHE,
                TomlConfig.readGeneric(examples.resolve("manyan-symbolic.toml")).compatibility());
        assertEquals(GenericCapabilities.FULL, manyan.capabilities());
        assertEquals(new GenericCapabilities(GenericErrors.NONZERO, true, false),
                TomlConfig.readGeneric(examples.resolve("tla-rs.toml")).capabilities());

        var extra = Files.writeString(directory.resolve("extra.toml"),
                "[generic]\nname = \"X\"\ncompatibility = \"tlc\"\nexecutable = \"x\"\narguments = []\n\n[tools]\n");
        assertTrue(assertThrows(ConfigException.class, () -> TomlConfig.readGeneric(extra)).getMessage()
                .contains("unknown root keys: tools"));
        var partial = Files.writeString(directory.resolve("partial.toml"), "[generic]\nname = \"X\"\n");
        assertTrue(assertThrows(ConfigException.class, () -> TomlConfig.readGeneric(partial)).getMessage()
                .contains("missing generic keys"));
    }

    /** Names the rule module {@code rules} and weighs two rules, in table {@code [table]} only. */
    private static String withRules(String document, String table) {
        var start = document.indexOf("\n[" + table + "]");
        var next = document.indexOf("\n[", start + 1);
        var end = next < 0 ? document.length() : next;
        var section = document.substring(start, end)
                .replace("# rules = { module = \"Rewrites\", classpath = [\"../libraries/rewrites\"] }",
                        "rules = { module = \"Rewrites\", classpath = [\"rules\"] }")
                .replace("\nweights = {}", "\nweights = { AddSub = 3, DoubleNeg = 0 }");
        return document.substring(0, start) + section + document.substring(end);
    }

    /** The [graph] table bounds the generator's graphs, and an omitted table reads the defaults. */
    @Test
    void readsTheGraphLimits(@TempDir Path directory) throws Exception {
        var document = TomlConfig.render(FuzzTlaConfig.defaults())
                .replace("min_graph_nodes = 20", "min_graph_nodes = 2")
                .replace("max_graph_nodes = 32", "max_graph_nodes = 40")
                .replace("max_extra_successors = 2", "max_extra_successors = 1")
                .replace("max_guards = 2", "max_guards = 3");
        // max_steps is commented out, so it inherits max_graph_nodes.
        assertEquals(new GraphLimits(2, 40, 1, 40, 3, false), readConfig(directory, document).generator().graphs());
        var capped = document.replace("# max_steps = 32", "max_steps = 12");
        assertEquals(new GraphLimits(2, 40, 1, 12, 3, false), readConfig(directory, capped).generator().graphs());
        var withoutTable = TomlConfig.render(FuzzTlaConfig.defaults());
        withoutTable = withoutTable.substring(0, withoutTable.indexOf("\n[graph]"));
        assertEquals(GraphLimits.defaults(), readConfig(directory, withoutTable).generator().graphs());
        var invalid = TomlConfig.render(FuzzTlaConfig.defaults()).replace("min_graph_nodes = 20", "min_graph_nodes = 40");
        assertThrows(ConfigException.class, () -> readConfig(directory, invalid));
    }

    /** A checker table may be omitted entirely; every one of its settings takes its default. */
    @Test
    void omittedCheckerTableReadsTheCheckerDefaults(@TempDir Path directory) throws Exception {
        var defaults = FuzzTlaConfig.defaults();
        for (var stage : CorpusStage.checkerBranches()) {
            var heading = "[workflow." + stage.metadataName() + "]";
            var document = Arrays.stream(TomlConfig.render(defaults).split("\n\n"))
                    .filter(block -> !block.startsWith(heading + "\n"))
                    .collect(Collectors.joining("\n\n"));
            assertFalse(document.contains(heading));
            assertEquals(defaults, readConfig(directory, document), "omitting " + heading);
        }
    }

    /**
     * Pins the three views of a key together: a key declared in the schema must be rendered, and
     * dropping its rendered line must be rejected as a missing key when the key is required, or
     * read back as the inherited value when the key declares a fallback. A key that drifts out of
     * validation, out of reading, or out of rendering fails here.
     */
    @Test
    void everyDeclaredKeyIsRenderedAndValidated(@TempDir Path directory) throws Exception {
        var defaults = FuzzTlaConfig.defaults();
        var blocks = new ArrayList<>(
                List.of(TomlConfig.render(defaults).split("\n\n")));
        assertEquals(ConfigSchema.TABLES.size(), blocks.size());

        for (var index = 0; index < ConfigSchema.TABLES.size(); index++) {
            var table = ConfigSchema.TABLES.get(index);
            var block = blocks.get(index);
            assertTrue(
                    block.startsWith("[" + table.path() + "]\n"),
                    "block " + index + " is not table " + table.path());

            for (var key : table.keys()) {
                var assignment = block.lines()
                        .filter(line -> line.startsWith(key.name() + " = ")
                                || line.startsWith("# " + key.name() + " = "))
                        .toList();
                assertEquals(
                        1, assignment.size(), key.path() + " is not rendered exactly once");

                var withoutKey = new ArrayList<>(blocks);
                withoutKey.set(
                        index,
                        block.lines()
                                .filter(line -> !line.equals(assignment.get(0)))
                                .collect(Collectors.joining("\n")));
                var document = String.join("\n\n", withoutKey);
                if (!key.isOptional()) {
                    var failure = assertInvalid(directory, document);
                    assertTrue(
                            failure.getMessage()
                                    .contains("missing " + table.path() + " keys: " + key.name()),
                            "dropping " + key.path() + " reported: " + failure.getMessage());
                } else {
                    assertEquals(
                            defaults, readConfig(directory, document),
                            "dropping " + key.path() + " changed the configuration");
                }
            }
        }
    }

    @Test
    void stageLimitsInheritTheWorkflowLimit(@TempDir Path directory) throws Exception {
        // The rendered defaults comment the inherited stage limits out, so raising the global
        // limit alone retunes every stage.
        var config = readConfig(
                directory,
                TomlConfig.render(FuzzTlaConfig.defaults())
                        .replace(
                                "# A stage table that omits max_entries inherits this value.\nmax_entries = 1000",
                                "# A stage table that omits max_entries inherits this value.\nmax_entries = 5000"));

        assertEquals(5000, config.workflow().maximumEntries());
        assertEquals(5000, config.workflow().inputs().maximumEntries());
        assertEquals(5000, config.workflow().limits(CorpusStage.PARSER).maximumEntries());
        for (var stage : CorpusStage.checkerBranches()) {
            assertEquals(5000, config.workflow().checker(stage).maximumEntries());
        }
    }

    @Test
    void aDeviatingStageLimitOverridesAndRoundTrips(@TempDir Path directory) throws Exception {
        var inheritedParserLimit = "# Maximum combined occupancy of the parser result directories.\n"
                + "# Defaults to workflow.max_entries.\n"
                + "# max_entries = 1000";
        var deviatingParserLimit = inheritedParserLimit.replace("# max_entries", "max_entries")
                .replace("1000", "500");
        var config = readConfig(
                directory,
                TomlConfig.render(FuzzTlaConfig.defaults())
                        .replace(inheritedParserLimit, deviatingParserLimit));

        assertEquals(500, config.workflow().limits(CorpusStage.PARSER).maximumEntries());
        assertEquals(1000, config.workflow().inputs().maximumEntries());
        assertEquals(1000, config.workflow().limits(CorpusStage.TLC).maximumEntries());
        assertEquals(1000, config.workflow().limits(CorpusStage.APALACHE).maximumEntries());

        // A deviating value renders live while the inheriting stages stay commented out.
        var rendered = TomlConfig.render(config);
        assertTrue(rendered.contains(deviatingParserLimit));
        assertTrue(rendered.contains(inheritedParserLimit.replace(
                "parser result directories", "TLC result directories")));
        assertEquals(config, readConfig(directory, rendered));

        // A stage limit may not exceed the global one.
        var aboveGlobal = assertInvalid(
                directory, rendered.replace(deviatingParserLimit, deviatingParserLimit.replace("500", "5000")));
        assertTrue(
                aboveGlobal.getMessage().contains("must not exceed workflow.maximumEntries"),
                aboveGlobal.getMessage());
    }

    @Test
    void readsEmptyAndPartialIgnoreLists(@TempDir Path directory) throws Exception {
        var rendered = TomlConfig.render(FuzzTlaConfig.defaults());

        var empty = readConfig(
                directory,
                rendered.replace(
                        "ignore = [\"unbound\", \"exotic\"]",
                        "ignore = []"));
        var partial = readConfig(
                directory,
                rendered.replace(
                        "ignore = [\"unbound\", \"exotic\"]",
                        "ignore = [\"quantifier\", \"bool_logic\", \"finite_set\", \"label\"]"));

        assertEquals(Set.of(), empty.generator().ignoredCategories());
        assertEquals(
                Set.of(
                        ExpressionCategory.QUANTIFIER,
                        ExpressionCategory.BOOL_LOGIC,
                        ExpressionCategory.FINITE_SET,
                        ExpressionCategory.LABEL),
                partial.generator().ignoredCategories());
    }

    @Test
    void readsFormWeightsAsATableOrAHeader(@TempDir Path directory) throws Exception {
        var rendered = TomlConfig.render(FuzzTlaConfig.defaults());
        var defaultWeights = "weights = { name = 8, always = 16, eventually = 16, leads_to = 16, enum_set = 16 }";

        var none = readConfig(directory, rendered.replace(defaultWeights, "weights = {}"));
        var one = readConfig(
                directory, rendered.replace(defaultWeights, "weights = { name = 3 }"));
        var arbitrary = readConfig(
                directory, rendered.replace(defaultWeights, "weights = { plus = 5 }"));
        // The inline table is how the config renders, but a reader may spell it as a header.
        var header = readConfig(
                directory,
                rendered.replace(defaultWeights, "")
                        + "\n[generator.weights]\nname = 3\n");

        assertEquals(Map.of(), none.generator().formWeights());
        assertEquals(
                ExpressionKind.DEFAULT_WEIGHT,
                none.generator().weightOf(GeneralExpressionKind.NAME));
        assertEquals(Map.of(GeneralExpressionKind.NAME, 3), one.generator().formWeights());
        assertEquals(Map.of(IntegerExpressionKind.PLUS, 5), arbitrary.generator().formWeights());
        assertEquals(Map.of(GeneralExpressionKind.NAME, 3), header.generator().formWeights());
    }

    /** No run generates a derived kind: the workflow derives it from checker output (ADR 0034). */
    @Test
    void rejectsADerivedInputKind(@TempDir Path directory) throws Exception {
        var rendered = TomlConfig.render(FuzzTlaConfig.defaults());

        var trace = assertInvalid(directory, rendered.replace("kind = \"module\"", "kind = \"trace\""));

        assertTrue(trace.getMessage().contains("unknown input kind 'trace'"), trace.getMessage());
        assertTrue(trace.getMessage().contains("expected one of expr, module, graph"), trace.getMessage());
    }

    @Test
    void rejectsUnusableFormWeights(@TempDir Path directory) throws Exception {
        var rendered = TomlConfig.render(FuzzTlaConfig.defaults());
        var defaultWeights = "weights = { name = 8, always = 16, eventually = 16, leads_to = 16, enum_set = 16 }";

        var missing = assertInvalid(directory, rendered.replace(defaultWeights + "\n", ""));
        assertTrue(missing.getMessage().contains("missing generator keys: weights"));

        var notATable =
                assertInvalid(directory, rendered.replace(defaultWeights, "weights = 4"));
        assertTrue(notATable.getMessage().contains("expected 'generator.weights' to be a table"));

        var unknownKind = assertInvalid(
                directory, rendered.replace(defaultWeights, "weights = { unknown_kind = 4 }"));
        assertTrue(unknownKind.getMessage().contains("unknown expression kind 'unknown_kind'"));

        var notAnInteger = assertInvalid(
                directory, rendered.replace(defaultWeights, "weights = { name = \"8\" }"));
        assertTrue(
                notAnInteger.getMessage().contains("expected 'generator.weights.name'"),
                notAnInteger.getMessage());

        var outOfRange = assertInvalid(
                directory, rendered.replace(defaultWeights, "weights = { name = 0 }"));
        assertTrue(outOfRange.getMessage().contains("weight of 'name'"), outOfRange.getMessage());
    }

    @Test
    void readsCollectionSizesAndRejectsABaseAboveTheMaximum(@TempDir Path directory) throws Exception {
        var rendered = TomlConfig.render(FuzzTlaConfig.defaults());
        var config = readConfig(directory, rendered
                .replace("collection_base_size = 3", "collection_base_size = 2")
                .replace("collection_size_spread = 4", "collection_size_spread = 2")
                .replace("max_value_atoms = 64", "max_value_atoms = 27"));
        assertEquals(new CollectionLimits(8, 2, 2, 27), config.generator().expressions().collections());

        var tooLarge = assertInvalid(
                directory, rendered.replace("collection_base_size = 3", "collection_base_size = 9"));
        assertTrue(tooLarge.getMessage().contains("collection_base_size"), tooLarge.getMessage());

        var tooWide = assertInvalid(
                directory, rendered.replace("collection_size_spread = 4", "collection_size_spread = 128"));
        assertTrue(tooWide.getMessage().contains("collection_size_spread"), tooWide.getMessage());
    }

    @Test
    void readsMutatorSettingsAndTreatsAnOmittedOperatorAsDisabled(@TempDir Path directory)
            throws Exception {
        var rendered = TomlConfig.render(FuzzTlaConfig.defaults());
        var config = readConfig(directory, rendered
                .replace(DEFAULT_OPERATOR_WEIGHTS, "weights = { splice = 2 }")
                .replace(DEFAULT_SHALLOW_PATTERNS, "shallow_patterns = [\"early_failure\"]")
                .replace("select_fraction = 0.05", "select_fraction = 1")
                .replace("cell_capacity = 4", "cell_capacity = 0")
                .replace("feature_coverage = true", "feature_coverage = false"));

        var weights = config.mutator().weights();
        assertEquals(2, weights.get(MutationOperator.SPLICE));
        assertEquals(0, weights.get(MutationOperator.RANDOM_BYTE));
        assertEquals(
                new QualityGateConfig(1.0, Set.of(ShallowPattern.EARLY_FAILURE), 0, false),
                config.mutator().gate());
        assertEquals(config, readConfig(directory, TomlConfig.render(config)));
    }

    @Test
    void rejectsUnusableMutatorSettings(@TempDir Path directory) throws Exception {
        var rendered = TomlConfig.render(FuzzTlaConfig.defaults());

        var unknownOperator = assertInvalid(
                directory, rendered.replace(DEFAULT_OPERATOR_WEIGHTS, "weights = { interesting = 1 }"));
        assertTrue(unknownOperator.getMessage().contains("unknown mutation operator 'interesting'"),
                unknownOperator.getMessage());

        var allZero = assertInvalid(
                directory, rendered.replace(DEFAULT_OPERATOR_WEIGHTS, "weights = { copy = 0 }"));
        assertTrue(allZero.getMessage().contains("must not all be zero"), allZero.getMessage());

        var unknownPattern = assertInvalid(directory, rendered.replace(
                DEFAULT_SHALLOW_PATTERNS, "shallow_patterns = [\"degenerate\"]"));
        assertTrue(unknownPattern.getMessage().contains("unknown shallow pattern 'degenerate'"),
                unknownPattern.getMessage());

        var noSelection = assertInvalid(
                directory, rendered.replace("select_fraction = 0.05", "select_fraction = 0"));
        assertTrue(noSelection.getMessage().contains("selectFraction"), noSelection.getMessage());

        var capacity = assertInvalid(
                directory, rendered.replace("cell_capacity = 4", "cell_capacity = -1"));
        assertTrue(capacity.getMessage().contains("cellCapacity"), capacity.getMessage());

        var coverage = assertInvalid(directory, rendered.replace("feature_coverage = true", "feature_coverage = 1"));
        assertTrue(coverage.getMessage().contains("to be a boolean"), coverage.getMessage());

        var ratio = assertInvalid(
                directory, rendered.replace("feedback_ratio = 0.5", "feedback_ratio = 1.5"));
        assertTrue(ratio.getMessage().contains("feedbackRatio"), ratio.getMessage());
    }

    @Test
    void resolvesKnownDefectDatabasesAgainstTheConfigDirectory(@TempDir Path directory)
            throws Exception {
        var rendered = TomlConfig.render(FuzzTlaConfig.defaults());

        var config = readConfig(
                directory,
                rendered.replace(
                                "known_defects = []",
                                "known_defects = [\"../signatures/db.toml\", \"local.toml\"]")
                        .replace("known_defect_samples = 100", "known_defect_samples = 7"));
        var negative = assertInvalid(
                directory, rendered.replace("known_defect_samples = 100", "known_defect_samples = -1"));

        assertEquals(
                List.of(
                        directory.resolve("../signatures/db.toml").toAbsolutePath().normalize(),
                        directory.resolve("local.toml").toAbsolutePath().normalize()),
                config.workflow().inputs().knownDefects());
        assertEquals(7, config.workflow().inputs().knownDefectSamples());
        assertTrue(negative.getMessage().contains("knownDefectSamples must be nonnegative"));
    }

    @Test
    void reportsMalformedToml(@TempDir Path directory) throws Exception {
        var failure = assertInvalid(directory, "[generator\n");

        assertTrue(failure.getMessage().contains("invalid TOML"));
    }

    @Test
    void rejectsMissingAndUnknownKeys(@TempDir Path directory) throws Exception {
        var missing = assertInvalid(
                directory,
                TomlConfig.render(FuzzTlaConfig.defaults())
                        .replace("max_nodes = 128\n", ""));
        assertTrue(missing.getMessage().contains("missing generator keys: max_nodes"));

        var missingIgnore = assertInvalid(
                directory,
                TomlConfig.render(FuzzTlaConfig.defaults())
                        .replace(
                                "ignore = [\"unbound\", \"exotic\"]\n",
                                ""));
        assertTrue(missingIgnore.getMessage().contains("missing generator keys: ignore"));

        var missingRichness = assertInvalid(
                directory,
                TomlConfig.render(FuzzTlaConfig.defaults())
                        .replace("richness_cohorts = 10\n", ""));
        assertTrue(missingRichness.getMessage().contains("missing pbt keys: richness_cohorts"));

        var unknown = assertInvalid(
                directory,
                        TomlConfig.render(FuzzTlaConfig.defaults())
                        .replace("[workflow]", "unexpected = 1\n\n[workflow]"));
        assertTrue(unknown.getMessage().contains("unknown generator keys: unexpected"));
    }

    @Test
    void rejectsMissingTablesAndUnexpectedRootKeys(@TempDir Path directory) throws Exception {
        var missing = assertInvalid(
                directory,
                TomlConfig.render(FuzzTlaConfig.defaults())
                        .replace("[pbt]", "[not_pbt]"));
        assertTrue(missing.getMessage().contains("missing root keys: pbt"));

        // A checker table may be omitted, but not replaced by a value of another shape.
        var current = TomlConfig.render(FuzzTlaConfig.defaults());
        var tlcStart = current.indexOf("[workflow.tlc]");
        var pbtStart = current.indexOf("[pbt]");
        var withoutCheckers = current.substring(0, tlcStart) + current.substring(pbtStart);
        var notATable = assertInvalid(
                directory,
                withoutCheckers.replace("[workflow.inputs]", "tlc = 1\n\n[workflow.inputs]"));
        assertTrue(notATable.getMessage().contains("expected 'tlc' to be a table"),
                notATable.getMessage());

        var unexpected = assertInvalid(
                directory,
                TomlConfig.render(FuzzTlaConfig.defaults()) + "\n[extra]\nvalue = 1\n");
        assertTrue(unexpected.getMessage().contains("unknown root keys: extra"));
    }

    /** Every seed is required, so a corpus never runs with a seed it does not record (ADR 0026). */
    @Test
    void readsAndValidatesTheSeeds(@TempDir Path directory) throws Exception {
        var seeds = new SeedConfig(Long.MAX_VALUE, SeedConfig.TLC_FINGERPRINT_POLYNOMIALS - 1, Long.MIN_VALUE);
        var path = directory.resolve("seeds.toml");
        TomlConfig.writeNew(path, FuzzTlaConfig.defaults().withSeeds(seeds));
        assertEquals(seeds, TomlConfig.read(path).seeds());

        var rendered = TomlConfig.render(FuzzTlaConfig.defaults());
        var missingTable = assertInvalid(directory, rendered.substring(rendered.indexOf("[generator]")));
        assertTrue(missingTable.getMessage().contains("missing root keys: seeds"), missingTable.getMessage());

        var missingKey = assertInvalid(directory, rendered.replace("tlc_fp = 10\n", ""));
        assertTrue(missingKey.getMessage().contains("missing seeds keys: tlc_fp"), missingKey.getMessage());

        var negative = assertInvalid(directory, rendered.replace("generator = 0", "generator = -1"));
        assertTrue(negative.getMessage().contains("seeds.generator"), negative.getMessage());

        var polynomial = assertInvalid(directory, rendered.replace("tlc_fp = 10", "tlc_fp = 131"));
        assertTrue(polynomial.getMessage().contains("seeds.tlc_fp must lie in 0..130"), polynomial.getMessage());
    }

    @Test
    void rejectsWrongTypesAndOutOfRangeIntegers(@TempDir Path directory) throws Exception {
        var wrongType = assertInvalid(
                directory,
                TomlConfig.render(FuzzTlaConfig.defaults())
                        .replace(
                                "# A stage table that omits max_entries inherits this value.\nmax_entries = 1000",
                                "# A stage table that omits max_entries inherits this value.\nmax_entries = \"many\""));
        assertTrue(wrongType.getMessage().contains("workflow.max_entries"));

        var tooLarge = assertInvalid(
                directory,
                TomlConfig.render(FuzzTlaConfig.defaults())
                        .replace("max_input_bytes = 10240", "max_input_bytes = 2147483648"));
        assertTrue(tooLarge.getMessage().contains("outside the supported integer range"));

        var wrongRichnessType = assertInvalid(
                directory,
                TomlConfig.render(FuzzTlaConfig.defaults())
                        .replace("richness_nesting_base = 2.0", "richness_nesting_base = \"two\""));
        assertTrue(wrongRichnessType.getMessage().contains("pbt.richness_nesting_base"));

        var wrongIgnoreShape = assertInvalid(
                directory,
                TomlConfig.render(FuzzTlaConfig.defaults())
                        .replace(
                                "ignore = [\"unbound\", \"exotic\"]",
                                "ignore = \"action\""));
        assertTrue(wrongIgnoreShape.getMessage().contains("generator.ignore"));

        var wrongIgnoreElement = assertInvalid(
                directory,
                TomlConfig.render(FuzzTlaConfig.defaults())
                        .replace(
                                "ignore = [\"unbound\", \"exotic\"]",
                                "ignore = [\"action\", 1]"));
        assertTrue(wrongIgnoreElement.getMessage().contains("generator.ignore[1]"));

        var unknownCategory = assertInvalid(
                directory,
                TomlConfig.render(FuzzTlaConfig.defaults())
                        .replace(
                                "ignore = [\"unbound\", \"exotic\"]",
                                "ignore = [\"state\"]"));
        assertTrue(unknownCategory.getMessage().contains("unknown expression category 'state'"));
    }

    @Test
    void reportsRecordValidationFailuresAsConfigurationErrors(@TempDir Path directory)
            throws Exception {
        var invalidGenerator = assertInvalid(
                directory,
                TomlConfig.render(FuzzTlaConfig.defaults())
                        .replace("max_nodes = 128", "max_nodes = 0"));
        assertTrue(invalidGenerator.getMessage().contains("maximumNodes must be positive"));

        var impossibleCorpus = assertInvalid(
                directory,
                TomlConfig.render(FuzzTlaConfig.defaults())
                        .replace("max_input_bytes = 10240", "max_input_bytes = 0"));
        assertTrue(impossibleCorpus.getMessage().contains("distinct bounded inputs"));

        var invalidCohorts = assertInvalid(
                directory,
                TomlConfig.render(FuzzTlaConfig.defaults())
                        .replace("richness_cohorts = 10", "richness_cohorts = 0"));
        assertTrue(invalidCohorts.getMessage().contains("richnessCohorts must be positive"));

        var ignoredCore = assertInvalid(
                directory,
                TomlConfig.render(FuzzTlaConfig.defaults())
                        .replace(
                                "ignore = [\"unbound\", \"exotic\"]",
                                "ignore = [\"core\"]"));
        assertTrue(ignoredCore.getMessage().contains("core expression category cannot be ignored"));
    }

    private ConfigException assertInvalid(Path directory, String contents) throws Exception {
        var path = directory.resolve("config-" + System.nanoTime() + ".toml");
        Files.writeString(path, contents);
        return assertThrows(ConfigException.class, () -> TomlConfig.read(path));
    }

    private FuzzTlaConfig readConfig(Path directory, String contents) throws Exception {
        var path = directory.resolve("config-" + System.nanoTime() + ".toml");
        Files.writeString(path, contents);
        return TomlConfig.read(path);
    }
}
