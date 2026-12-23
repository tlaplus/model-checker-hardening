package io.github.tlaplus.hardening;

import io.github.tlaplus.hardening.checker.CheckerFailure;
import io.github.tlaplus.hardening.checker.CheckerFailureCode;
import io.github.tlaplus.hardening.cli.FuzzTlaCommand;
import io.github.tlaplus.hardening.common.Digests;
import io.github.tlaplus.hardening.common.FileTrees;
import io.github.tlaplus.hardening.config.*;
import io.github.tlaplus.hardening.corpus.*;
import io.github.tlaplus.hardening.gen.InputKind;
import io.github.tlaplus.hardening.gen.IrGenerationConfig;
import io.github.tlaplus.hardening.signature.KnownDefectDatabase;
import java.sql.DriverManager;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class MainTest {
    @Test
    void printsHelpWhenNoArgumentsAreGiven() {
        var result = execute();

        assertEquals(CommandLine.ExitCode.OK, result.exitCode(), result.err());
        assertTrue(result.out().contains("Usage: fuzztla"));
        assertTrue(result.out().contains("export-db"));
        assertTrue(result.out().contains("init"));
        assertTrue(result.out().contains("print"));
        assertTrue(result.out().contains("run"));
        assertEquals("", result.err());
    }

    @Test
    void supportsStandardHelpOption() {
        var result = execute("--help");

        assertEquals(CommandLine.ExitCode.OK, result.exitCode());
        assertTrue(result.out().contains("Usage: fuzztla"));
        assertTrue(result.out().contains("Synthesize TLA+ specifications"));
        assertEquals("", result.err());
    }

    @Test
    void reportsDevelopmentVersionWhenRunningFromClasses() {
        var result = execute("--version");

        assertEquals(CommandLine.ExitCode.OK, result.exitCode());
        assertEquals("fuzztla development" + System.lineSeparator(), result.out());
        assertEquals("", result.err());
    }

    @Test
    void rejectsUnknownOptions() {
        var result = execute("--unknown");

        assertEquals(CommandLine.ExitCode.USAGE, result.exitCode());
        assertEquals("", result.out());
        assertTrue(result.err().contains("Unknown option: '--unknown'"));
        assertTrue(result.err().contains("Usage: fuzztla"));
    }

    @Test
    void printsInitHelp() {
        var result = execute("init", "--help");

        assertEquals(CommandLine.ExitCode.OK, result.exitCode());
        assertTrue(result.out().contains("Usage: fuzztla init"));
        assertTrue(result.out().contains("--corpus=DIR"));
        assertTrue(result.out().contains("--how=TECHNIQUE"));
        assertTrue(result.out().contains("pbt, mt for metamorphic testing"), result.out());
        assertTrue(result.out().contains("gbt for graph-based"), result.out());
        assertFalse(result.out().contains("--version"));
        assertEquals("", result.err());
    }

    @Test
    void initializesDefaultConfigurationAndInputDirectory(@TempDir Path directory)
            throws Exception {
        var corpus = directory.resolve("custom-corpus");

        var result = execute("init", "--how=pbt", "--corpus=" + corpus);

        assertEquals(CommandLine.ExitCode.OK, result.exitCode());
        assertTrue(result.out().contains(corpus.toString()));
        assertEquals("", result.err());
        // The temporary corpus lies outside the project, so init names the database absolutely.
        var database = KnownDefectDatabase.SHIPPED.toAbsolutePath().normalize();
        var configFile = corpus.resolve(CorpusPath.CONFIG.relativePath());
        var config = TomlConfig.read(configFile);
        assertEquals(
                FuzzTlaConfig.defaults().withKnownDefects(List.of(database)),
                config.withTools(ToolsConfig.none()).withSeeds(FuzzTlaConfig.defaults().seeds()));
        // Every seed follows from the generator seed that init drew and printed (ADR 0026).
        var seed = Pattern.compile("with random seed (\\d+)").matcher(result.out());
        assertTrue(seed.find(), result.out());
        assertEquals(SeedConfig.derive(Long.parseLong(seed.group(1))), config.seeds());
        // The corpus runs its own copies of the tools (ADR 0025 §3).
        for (var tool : ToolJar.values()) {
            var jar = corpus.resolve("tools").resolve(tool.fileName());
            assertEquals(Optional.of(jar.toAbsolutePath().normalize()), config.tools().jar(tool));
            assertTrue(Files.isRegularFile(jar), jar.toString());
        }
        assertTrue(Files.readString(configFile).contains("known_defects = [\"" + database + "\"]"));
        assertTrue(Files.isDirectory(corpus.resolve(CorpusPath.INPUT.relativePath())));
        assertTrue(Files.isDirectory(corpus.resolve(CorpusPath.PARSER_PASS.relativePath())));
        assertTrue(Files.isDirectory(corpus.resolve(CorpusPath.PARSER_FAIL.relativePath())));
        assertTrue(Files.isDirectory(corpus.resolve(CorpusPath.PARSER_CRASH.relativePath())));
        assertTrue(Files.isDirectory(corpus.resolve(CorpusPath.TLC_INPUT.relativePath())));
        assertTrue(Files.isDirectory(corpus.resolve(CorpusPath.TLC_PASS.relativePath())));
        assertTrue(Files.isDirectory(corpus.resolve(CorpusPath.TLC_FAIL.relativePath())));
        assertTrue(Files.isDirectory(corpus.resolve(CorpusPath.TLC_CRASH.relativePath())));
        assertTrue(Files.isDirectory(corpus.resolve(CorpusPath.APALACHE_INPUT.relativePath())));
        assertTrue(Files.isDirectory(corpus.resolve(CorpusPath.APALACHE_PASS.relativePath())));
        assertTrue(Files.isDirectory(corpus.resolve(CorpusPath.APALACHE_FAIL.relativePath())));
        assertTrue(Files.isDirectory(corpus.resolve(CorpusPath.APALACHE_CRASH.relativePath())));
    }

    @Test
    void namesTheShippedDatabaseRelativeToACorpusInsideTheProject() throws Exception {
        var parent = Files.createTempDirectory(Path.of("target").toAbsolutePath(), "init");
        try {
            var corpus = parent.resolve("corpus");

            assertEquals(CommandLine.ExitCode.OK, execute("init", "--how=pbt", "--corpus=" + corpus).exitCode());

            var relative = corpus.relativize(KnownDefectDatabase.SHIPPED.toAbsolutePath().normalize());
            assertTrue(relative.startsWith(".."));
            assertTrue(Files.readString(corpus.resolve(CorpusPath.CONFIG.relativePath()))
                    .contains("known_defects = [\"" + relative + "\"]"));
        } finally {
            FileTrees.deleteRecursively(parent);
        }
    }

    @Test
    void initializesInsideAnExistingDirectoryWithoutRemovingContents(@TempDir Path directory)
            throws Exception {
        var corpus = directory.resolve("corpus");
        Files.createDirectories(corpus.resolve(CorpusPath.INPUT.relativePath()));
        var marker = corpus.resolve("keep-me");
        Files.writeString(marker, "preserved");

        var result = execute("init", "--how=pbt", "--corpus=" + corpus);

        assertEquals(CommandLine.ExitCode.OK, result.exitCode());
        assertEquals("preserved", Files.readString(marker));
        assertTrue(Files.isRegularFile(corpus.resolve(CorpusPath.CONFIG.relativePath())));
    }

    @Test
    void refusesToOverwriteExistingConfiguration(@TempDir Path directory) {
        var corpus = directory.resolve("corpus");
        assertEquals(
                CommandLine.ExitCode.OK,
                execute("init", "--how=pbt", "--corpus=" + corpus).exitCode());

        var result = execute("init", "--how=pbt", "--corpus=" + corpus);

        assertEquals(CommandLine.ExitCode.SOFTWARE, result.exitCode());
        assertTrue(result.err().contains("configuration already exists"));
    }

    @Test
    void exportsACorpusToADatabaseOnceWithoutForce(@TempDir Path directory) throws Exception {
        var corpus = directory.resolve("corpus");
        assertEquals(CommandLine.ExitCode.OK, execute("init", "--how=pbt", "--corpus=" + corpus).exitCode());
        var input = new CorpusInput(InputKind.EXPRESSION, new byte[0]);
        Files.write(
                corpus.resolve(CorpusPath.INPUT.relativePath()).resolve(Digests.digest(input.input()) + ".cbor"),
                CorpusInputCodec.encode(input));
        var output = directory.resolve("corpus.sqlite");

        var result = execute("export-db", "--corpus=" + corpus, "--output=" + output, "--max-cpus=1");

        assertEquals(CommandLine.ExitCode.OK, result.exitCode(), result.err());
        assertEquals(
                "exported 1 entries (0 unreadable, 0 replay failures, 0 vanished) to "
                        + output
                        + System.lineSeparator(),
                result.out());
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + output);
                var rows = connection.createStatement().executeQuery(
                        "SELECT e.evaluatedNodes, e.replayError, count(o.name) FROM entry e"
                                + " LEFT JOIN expr o ON o.entryId = e.id GROUP BY e.id")) {
            assertTrue(rows.next());
            assertTrue(rows.getLong(1) > 0);
            assertNull(rows.getString(2));
            assertTrue(rows.getLong(3) > 0);
        }
        var exported = Files.readAllBytes(output);

        var refused = execute("export-db", "--corpus=" + corpus, "--output=" + output);

        assertEquals(CommandLine.ExitCode.SOFTWARE, refused.exitCode());
        assertTrue(refused.err().contains("database already exists"), refused.err());
        assertArrayEquals(exported, Files.readAllBytes(output));
        assertEquals(
                CommandLine.ExitCode.OK,
                execute("export-db", "--corpus=" + corpus, "--output=" + output, "--force").exitCode());
    }

    @Test
    void selectsASuiteIntoTheCorpusOnceWithoutForce(@TempDir Path directory) {
        var corpus = directory.resolve("corpus");
        assertEquals(CommandLine.ExitCode.OK, execute("init", "--how=pbt", "--corpus=" + corpus).exitCode());

        var result = execute("suite", "--corpus=" + corpus);

        assertEquals(CommandLine.ExitCode.OK, result.exitCode(), result.err());
        assertTrue(result.out().contains("wrote 0 tests for 0 coverage items"), result.out());
        assertTrue(Files.isRegularFile(corpus.resolve("99tests/suite.yaml")));
        var refused = execute("suite", "--corpus=" + corpus);
        assertEquals(CommandLine.ExitCode.SOFTWARE, refused.exitCode());
        assertTrue(refused.err().contains("already exists"), refused.err());
        assertEquals(CommandLine.ExitCode.OK, execute("suite", "--corpus=" + corpus, "--force").exitCode());
        assertEquals(CommandLine.ExitCode.USAGE,
                execute("suite", "--corpus=" + corpus, "--witnesses=0").exitCode());
    }

    @Test
    void refusesASuiteOfAMetamorphicCorpus(@TempDir Path directory) {
        var corpus = directory.resolve("corpus");
        assertEquals(CommandLine.ExitCode.OK, execute("init", "--how=mt", "--corpus=" + corpus).exitCode());

        var result = execute("suite", "--corpus=" + corpus);

        assertEquals(CommandLine.ExitCode.SOFTWARE, result.exitCode());
        assertTrue(result.err().contains("technique = \"pbt\""), result.err());
        assertFalse(Files.exists(corpus.resolve("99tests")));
    }

    @Test
    void rejectsArgumentsToInit() {
        var result = execute("init", "--how=pbt", "project");

        assertEquals(CommandLine.ExitCode.USAGE, result.exitCode());
        assertTrue(result.err().contains("Unmatched argument at index 2: 'project'"));
    }

    @Test
    void rejectsUnknownInitOptions() {
        var result = execute("init", "--how=pbt", "--force");

        assertEquals(CommandLine.ExitCode.USAGE, result.exitCode());
        assertTrue(result.err().contains("Unknown option: '--force'"));
    }

    @Test
    void rejectsARetiredSampleOutsideTheUnitInterval() {
        for (var value : List.of("1.5", "-0.1", "NaN", "some")) {
            var result = execute("run", "--validate-retired=" + value);

            assertEquals(CommandLine.ExitCode.USAGE, result.exitCode(), value);
            assertTrue(result.err().contains("expected a number in the range 0..1"), result.err());
        }
    }

    @Test
    void printsRunHelp() {
        var result = execute("run", "--help");

        assertEquals(CommandLine.ExitCode.OK, result.exitCode());
        assertTrue(result.out().contains("Usage: fuzztla run"));
        assertTrue(result.out().contains("--corpus=DIR"));
        assertTrue(result.out().contains("--continue"));
        assertTrue(result.out().contains("--max-cpus=N"));
        assertTrue(result.out().contains("--validate-retired=FRACTION"));
        assertTrue(result.out().contains("not reproducible"));
        assertFalse(result.out().contains("--seed"), result.out());
        assertFalse(result.out().contains("--how"), result.out());
        assertFalse(result.out().contains("--version"));
        assertEquals("", result.err());
    }

    @Test
    void initRequiresTechnique() {
        var result = execute("init");

        assertEquals(CommandLine.ExitCode.USAGE, result.exitCode());
        assertTrue(result.err().contains("Missing required option: '--how=TECHNIQUE'"));
    }

    @Test
    void initRejectsUnsupportedTechnique() {
        var result = execute("init", "--how=random");

        assertEquals(CommandLine.ExitCode.USAGE, result.exitCode());
        assertTrue(result.err().contains("expected one of: pbt, mt, gbt"));
    }

    /** The technique is chosen once, at init; run follows the configuration (ADR 0025 §1). */
    @Test
    void runTakesNoTechnique() {
        var result = execute("run", "--how=pbt");

        assertEquals(CommandLine.ExitCode.USAGE, result.exitCode());
        assertTrue(result.err().contains("Unknown option: '--how=pbt'"), result.err());
    }

    /**
     * An mt corpus over a previous run is one command: it starts from the base's configuration,
     * copies its libraries and tools, and adopts from it (ADR 0025 §5).
     */
    @Test
    void initializesAMetamorphicCorpusOverAGraphCorpus(@TempDir Path directory) throws Exception {
        var base = directory.resolve("base");
        assertEquals(CommandLine.ExitCode.OK, execute("init", "--how=gbt", "--corpus=" + base).exitCode());
        var corpus = directory.resolve("mt");

        var result = execute("init", "--how=mt", "--base-corpus=" + base, "--corpus=" + corpus);

        assertEquals(CommandLine.ExitCode.OK, result.exitCode(), result.err());
        assertTrue(result.out().contains("adopting from '" + base + "'"), result.out());
        var config = TomlConfig.read(corpus.resolve(CorpusPath.CONFIG.relativePath()));
        var baseConfig = TomlConfig.read(base.resolve(CorpusPath.CONFIG.relativePath()));
        assertEquals(Technique.MT, config.workflow().technique());
        assertEquals(InputKind.GRAPH, config.generatedKind());
        assertEquals(baseConfig.generator(), config.generator());
        assertEquals(Optional.of(base.toAbsolutePath().normalize()), config.metamorphic().adoption().baseCorpus());
        assertTrue(Files.isRegularFile(corpus.resolve("tla/rewrites/Rewrites.tla")));
        for (var tool : ToolJar.values()) {
            assertEquals(Files.size(base.resolve("tools").resolve(tool.fileName())),
                    Files.size(corpus.resolve("tools").resolve(tool.fileName())));
        }

        var nested = execute("init", "--how=mt", "--base-corpus=" + corpus, "--corpus=" + directory.resolve("mt2"));
        assertEquals(CommandLine.ExitCode.USAGE, nested.exitCode());
        assertTrue(nested.err().contains("must be a pbt or gbt corpus"), nested.err());
    }

    /** --tool installs a JAR of the user's choice in place of the staged one (ADR 0032 §2). */
    @Test
    void initCopiesAGivenToolJar(@TempDir Path directory) throws Exception {
        var jar = Files.write(directory.resolve("tla2tools-20250314-1a2b3c4d5e6f.jar"), new byte[] {1, 2, 3});
        var corpus = directory.resolve("corpus");

        var result = execute("init", "--how=pbt", "--corpus=" + corpus, "--tool", "tla2tools=" + jar);

        assertEquals(CommandLine.ExitCode.OK, result.exitCode(), result.err());
        var tools = corpus.resolve("tools");
        assertArrayEquals(Files.readAllBytes(jar), Files.readAllBytes(tools.resolve(ToolJar.TLA2TOOLS.fileName())));
        assertTrue(Files.size(tools.resolve(ToolJar.APALACHE.fileName())) > 3);
        var config = TomlConfig.read(corpus.resolve(CorpusPath.CONFIG.relativePath()));
        assertEquals(Optional.of(tools.resolve(ToolJar.TLA2TOOLS.fileName()).toAbsolutePath().normalize()),
                config.tools().jar(ToolJar.TLA2TOOLS));
    }

    /** init --generic writes the file's [generic] table, copies its executable into tools/ and runs it with TLC (ADR 0033). */
    @Test
    void initInstallsAGenericChecker(@TempDir Path directory) throws Exception {
        var bin = Files.createDirectory(directory.resolve("bin"));
        var executable = Files.writeString(bin.resolve("checker-1a2b"), "#!/bin/sh\nexit 0\n");
        assertTrue(executable.toFile().setExecutable(true));
        var file = Files.writeString(directory.resolve("checker.toml"), """
                [generic]
                name = "Checker"
                compatibility = "tlc"
                executable = "bin/checker-1a2b"
                arguments = ["-config", "{config}", "{module}"]
                """);
        var corpus = directory.resolve("corpus");

        var result = execute("init", "--how=pbt", "--corpus=" + corpus, "--generic", file.toString());

        assertEquals(CommandLine.ExitCode.OK, result.exitCode(), result.err());
        var installed = corpus.resolve("tools/checker-1a2b").toAbsolutePath().normalize();
        assertTrue(Files.isExecutable(installed));
        var config = TomlConfig.read(corpus.resolve(CorpusPath.CONFIG.relativePath()));
        assertEquals(Optional.of(new GenericCheckerConfig("Checker", GenericCompatibility.TLC, installed,
                List.of("-config", "{config}", "{module}"))), config.tools().generic());
        assertEquals(CheckerSet.DEFAULT_GENERIC, config.workflow().enabledCheckers());

        var missing = execute("init", "--how=pbt", "--corpus=" + directory.resolve("b"),
                "--generic", directory.resolve("absent.toml").toString());
        assertEquals(CommandLine.ExitCode.USAGE, missing.exitCode());
        assertTrue(missing.err().contains("cannot read generic checker"), missing.err());
        assertFalse(Files.exists(directory.resolve("b")));
    }

    @Test
    void initRefusesAnInvalidToolOption(@TempDir Path directory) throws Exception {
        var jar = Files.write(directory.resolve("apalache.jar"), new byte[] {1});

        var unknown = execute("init", "--how=pbt", "--corpus=" + directory.resolve("a"), "--tool", "tlc=" + jar);
        assertEquals(CommandLine.ExitCode.USAGE, unknown.exitCode());
        assertTrue(unknown.err().contains("expected TOOL to be one of: apalache, tla2tools"), unknown.err());

        var missing = execute("init", "--how=pbt", "--corpus=" + directory.resolve("b"),
                "--tool", "apalache=" + directory.resolve("absent.jar"));
        assertEquals(CommandLine.ExitCode.USAGE, missing.exitCode());
        assertTrue(missing.err().contains("tools.apalache does not exist"), missing.err());
        assertFalse(Files.exists(directory.resolve("b")));

        var twice = execute("init", "--how=pbt", "--corpus=" + directory.resolve("c"),
                "--tool", "apalache=" + jar, "--tool", "apalache=" + jar);
        assertEquals(CommandLine.ExitCode.USAGE, twice.exitCode());
        assertTrue(twice.err().contains("--tool apalache is given more than once"), twice.err());
    }

    @Test
    void onlyAnMtCorpusAdoptsFromABase(@TempDir Path directory) {
        var base = directory.resolve("base");
        var pbt = execute("init", "--how=pbt", "--base-corpus=" + base, "--corpus=" + directory.resolve("c"));
        assertEquals(CommandLine.ExitCode.USAGE, pbt.exitCode());
        assertTrue(pbt.err().contains("--base-corpus requires --how=mt"), pbt.err());
        var library = execute("init", "--how=mt", "--base-corpus=" + base, "--library=lib.toml",
                "--corpus=" + directory.resolve("c"));
        assertEquals(CommandLine.ExitCode.USAGE, library.exitCode());
        assertTrue(library.err().contains("leave out --library"), library.err());
    }

    /** A gbt corpus generates graphs, so init writes the graph kind with the technique. */
    @Test
    void initializesAGraphCorpus(@TempDir Path directory) throws Exception {
        var corpus = directory.resolve("corpus");

        var result = execute("init", "--how=gbt", "--corpus=" + corpus);

        assertEquals(CommandLine.ExitCode.OK, result.exitCode(), result.err());
        assertTrue(result.out().contains("initialized gbt corpus"), result.out());
        var config = TomlConfig.read(corpus.resolve(CorpusPath.CONFIG.relativePath()));
        assertEquals(Technique.GBT, config.workflow().technique());
        assertEquals(InputKind.GRAPH, config.generatedKind());
    }

    @Test
    void generatesAValidHashedCorpus(@TempDir Path directory) throws Exception {
        var corpus = initializeSmallCorpus(directory, 8, 32);

        var result = execute(
                "run",
                "--corpus=" + corpus,
                "--max-cpus=1");

        assertEquals(CommandLine.ExitCode.OK, result.exitCode(), result.err());
        assertEquals("", result.err());
        assertTrue(result.out().startsWith("Random seed: 42" + System.lineSeparator()));
        assertFalse(result.out().contains("Workflow run in progress"));
        assertFalse(result.out().contains("\u001b["));
        assertTrue(result.out().contains("Workflow run finished for '"));
        assertFalse(result.out().contains("random seed"));
        assertTrue(result.out().lines()
                .anyMatch(line -> line.equals("Entries (max_entries): 8/8")));
        assertTrue(result.out().lines()
                .anyMatch(line -> line.equals("Replays: 0")));
        assertTrue(result.out().lines()
                .anyMatch(line -> line.equals("  Generated inputs: 8")));
        var entryCount = 0;
        for (var resultDirectory : List.of(
                CorpusPath.AGGREGATOR_PASS,
                CorpusPath.AGGREGATOR_FAIL,
                CorpusPath.QUALITY_PASS,
                CorpusPath.QUALITY_FAIL,
                CorpusPath.APALACHE_PASS,
                CorpusPath.APALACHE_FAIL,
                CorpusPath.APALACHE_CRASH,
                CorpusPath.PARSER_FAIL,
                CorpusPath.PARSER_CRASH)) {
            try (var paths = Files.list(corpus.resolve(resultDirectory.relativePath()))) {
                for (var entry : paths
                        .filter(path -> path.getFileName().toString().endsWith(".cbor"))
                        .toList()) {
                    entryCount++;
                    var encoded = Files.readAllBytes(entry);
                    var corpusInput = CorpusInputCodec.decode(encoded);
                    var generation = CorpusEnvelopeCodec.decodeEnvelope(encoded)
                            .generation()
                            .orElseThrow();
                    assertEquals(InputKind.EXPRESSION, corpusInput.kind());
                    assertTrue(generation.cohort() >= 0 && generation.cohort() < 10);
                    assertTrue(generation.richness()
                            >= new PbtConfig(32, 10, 2.0, 1.5)
                                    .richnessThreshold(generation.cohort()));
                    assertEquals(
                            hash(corpusInput.input()) + ".cbor",
                            entry.getFileName().toString());
                }
            }
        }
        assertEquals(8, entryCount);
        var config = TomlConfig.read(corpus.resolve(CorpusPath.CONFIG.relativePath()));
        assertEquals(
                8,
                CorpusDirectory.openExisting(corpus)
                        .recoverAndValidate(CorpusEntryValidator.NONE)
                        .totalEntries());
    }

    @Test
    void treatsConfiguredCorpusSizeAsATotalTarget(@TempDir Path directory) throws Exception {
        var corpus = initializeSmallCorpus(directory, 4, 16);
        assertEquals(
                CommandLine.ExitCode.OK,
                execute(
                                "run",
                                "--corpus=" + corpus,
                                "--max-cpus=1")
                        .exitCode());

        var result = execute(
                "run",
                "--corpus=" + corpus,
                "--continue",
                "--max-cpus=1");

        assertEquals(CommandLine.ExitCode.OK, result.exitCode());
        assertTrue(result.out().startsWith("Random seed: 42" + System.lineSeparator()));
        assertTrue(result.out().lines()
                .anyMatch(line -> line.equals("  Generated inputs: 4")));
        assertTrue(result.out().lines()
                .anyMatch(line -> line.contains("Total elapsed")));
        assertTrue(result.out().contains("COMPLETED"));
    }

    @Test
    void reportsAnUninitializedCorpus(@TempDir Path directory) {
        var missing = directory.resolve("missing-corpus");
        var result = execute("run", "--corpus=" + missing);

        assertEquals(CommandLine.ExitCode.SOFTWARE, result.exitCode());
        assertEquals("", result.out());
        assertTrue(result.err().contains("corpus directory does not exist"));
    }

    @Test
    void verifiesExistingEntriesBeforeGenerating(@TempDir Path directory) throws Exception {
        var corpus = initializeSmallCorpus(directory, 3, 16);
        var inputDirectory = corpus.resolve(CorpusPath.INPUT.relativePath());
        Files.write(inputDirectory.resolve("not-a-hash.cbor"), new byte[] {1});

        var result = execute("run", "--corpus=" + corpus, "--continue");

        assertEquals(CommandLine.ExitCode.SOFTWARE, result.exitCode());
        assertTrue(result.err().contains("invalid corpus entry name"));
        try (var entries = Files.list(inputDirectory)) {
            assertEquals(1, entries.count());
        }
    }

    @Test
    void recoverRemovesAnEntryThatAPowerLossLeftEmpty(@TempDir Path directory) throws Exception {
        var corpus = initializeSmallCorpus(directory, 2, 16);
        assertEquals(CommandLine.ExitCode.OK, execute("run", "--corpus=" + corpus, "--max-cpus=1").exitCode());
        var empty = corpus.resolve(CorpusPath.INPUT.relativePath()).resolve("0".repeat(64) + ".cbor");
        Files.write(empty, new byte[0]);
        assertEquals(
                CommandLine.ExitCode.SOFTWARE,
                execute("run", "--corpus=" + corpus, "--continue", "--max-cpus=1").exitCode());

        var result = execute("run", "--corpus=" + corpus, "--recover", "--max-cpus=1");

        assertEquals(CommandLine.ExitCode.OK, result.exitCode(), result.err());
        assertTrue(result.err().contains("fuzztla: recovery: removed " + empty.toAbsolutePath().normalize()
                + ": invalid CBOR corpus entry"), result.err());
        assertTrue(result.err().contains("fuzztla: recovery: removed 1 damaged corpus files"), result.err());
        assertFalse(Files.exists(empty));
        assertTrue(Files.exists(corpus.resolve(CorpusPath.NOT_REPRODUCIBLE.relativePath())));
    }

    @Test
    void rejectsArgumentsToRun() {
        var result = execute("run", "spec.tla");

        assertEquals(CommandLine.ExitCode.USAGE, result.exitCode());
        assertTrue(result.err().contains("Unmatched argument"));
    }

    @Test
    void takesNoSeedOption() {
        var result = execute("run", "--seed=1");

        assertEquals(CommandLine.ExitCode.USAGE, result.exitCode());
        assertTrue(result.err().contains("Unknown option: '--seed=1'"), result.err());
    }

    @Test
    void refusesToRunACorpusThatWasRunBeforeWithoutContinue(@TempDir Path directory) throws Exception {
        var corpus = initializeSmallCorpus(directory, 2, 16);
        assertEquals(CommandLine.ExitCode.OK, execute("run", "--corpus=" + corpus, "--max-cpus=1").exitCode());

        var result = execute("run", "--corpus=" + corpus, "--max-cpus=1");

        assertEquals(CommandLine.ExitCode.USAGE, result.exitCode());
        assertTrue(result.err().contains("has been run before; pass --continue"), result.err());
        assertFalse(Files.exists(corpus.resolve(CorpusPath.NOT_REPRODUCIBLE.relativePath())));
    }

    @Test
    void continuingACorpusMarksItAsNotReproducible(@TempDir Path directory) throws Exception {
        var corpus = initializeSmallCorpus(directory, 2, 16);
        assertEquals(CommandLine.ExitCode.OK, execute("run", "--corpus=" + corpus, "--max-cpus=1").exitCode());

        for (var run = 1; run <= 2; run++) {
            var result = execute("run", "--corpus=" + corpus, "--continue", "--max-cpus=1");

            assertEquals(CommandLine.ExitCode.OK, result.exitCode(), result.err());
            assertTrue(result.err().contains("warning: continuing corpus"), result.err());
            assertTrue(result.err().contains("not reproducible"), result.err());
            var mark = Files.readAllLines(corpus.resolve(CorpusPath.NOT_REPRODUCIBLE.relativePath()));
            assertEquals(run, mark.size(), mark.toString());
        }
    }

    @Test
    void continuingAFreshCorpusLeavesItReproducible(@TempDir Path directory) throws Exception {
        var corpus = initializeSmallCorpus(directory, 0, 0);

        var result = execute("run", "--corpus=" + corpus, "--continue", "--max-cpus=1");

        assertEquals(CommandLine.ExitCode.OK, result.exitCode(), result.err());
        assertEquals("", result.err());
        assertFalse(Files.exists(corpus.resolve(CorpusPath.NOT_REPRODUCIBLE.relativePath())));
    }

    @Test
    void printsPrintHelp() {
        var result = execute("print", "--help");

        assertEquals(CommandLine.ExitCode.OK, result.exitCode());
        assertTrue(result.out().contains("Usage: fuzztla print"));
        assertTrue(result.out().contains("--corpus=DIR"));
        assertTrue(result.out().contains("--apalache-ir"));
        assertTrue(result.out().contains("--envelope"));
        assertTrue(result.out().contains("--spec"));
        assertTrue(result.out().contains("CBOR corpus input"));
        assertEquals("", result.err());
    }

    @Test
    void requiresPrintInput() {
        var result = execute("print");

        assertEquals(CommandLine.ExitCode.USAGE, result.exitCode());
        assertTrue(result.err().contains("Missing required parameter: 'FILE'"));
    }

    @Test
    void printsExpressionFromEmptyFile(@TempDir Path directory) throws Exception {
        var input = directory.resolve("empty.cbor");
        Files.write(input, CorpusInputCodec.encode(new CorpusInput(InputKind.EXPRESSION, new byte[0])));

        var result = execute("print", input.toString());
        var envelope = execute("print", "--envelope", input.toString());

        assertEquals(CommandLine.ExitCode.OK, result.exitCode());
        assertEquals("FALSE" + System.lineSeparator(), result.out());
        assertEquals("", result.err());
        assertEquals(CommandLine.ExitCode.OK, envelope.exitCode());
        assertEquals(
                String.join(
                        System.lineSeparator(), "kind: expr", "input:", "  FALSE", ""),
                envelope.out());
        assertEquals("", envelope.err());
    }

    @Test
    void printsEnvelopeStageMetadataWithElapsedDuration(@TempDir Path directory)
            throws Exception {
        var input = directory.resolve("metadata.cbor");
        var startTime = Instant.parse("2026-08-13T14:26:07Z");
        var endTime = startTime.plusSeconds(93_784);
        var encoded = CorpusEnvelopeCodec.withStageMetadata(
                CorpusInputCodec.encode(new CorpusInput(InputKind.EXPRESSION, new byte[0])),
                new StageMetadata("parser", CorpusVerdict.PASS, startTime, endTime));
        Files.write(input, encoded);

        var result = execute("print", "--envelope", input.toString());

        assertEquals(CommandLine.ExitCode.OK, result.exitCode());
        assertEquals(
                String.join(
                        System.lineSeparator(),
                        "kind: expr",
                        "stages:",
                        "  parser:",
                        "    verdict: pass",
                        "    startTime: 2026-08-13T14:26:07Z",
                        "    endTime: 2026-08-14T16:29:11Z (duration: 1d 2h 3m 4s)",
                        "input:",
                        "  FALSE",
                        ""),
                result.out());
        assertEquals("", result.err());
    }

    @Test
    void printsCheckerFailureCodeAndDetail(@TempDir Path directory) throws Exception {
        var input = directory.resolve("metadata.cbor");
        var startTime = Instant.parse("2026-08-13T14:26:07Z");
        var encoded = CorpusEnvelopeCodec.withStageMetadata(
                CorpusInputCodec.encode(new CorpusInput(InputKind.EXPRESSION, new byte[0])),
                new StageMetadata(
                        "tlc",
                        CorpusVerdict.FAIL,
                        startTime,
                        startTime.plusSeconds(2),
                        Optional.of(new CheckerFailure(
                                CheckerFailureCode.SPEC_EVAL,
                                Optional.of("Attempted to apply Head to the empty sequence.")))));
        Files.write(input, encoded);

        var result = execute("print", "--envelope", input.toString());

        assertEquals(CommandLine.ExitCode.OK, result.exitCode());
        assertTrue(result.out().contains("    code: 75 (spec_eval)"));
        assertTrue(result.out().contains(
                "    detail: Attempted to apply Head to the empty sequence."));
        assertEquals("", result.err());
    }

    @Test
    void printsCompactGenerationMetadataInTheEnvelope(@TempDir Path directory)
            throws Exception {
        var input = directory.resolve("metadata.cbor");
        Files.write(
                input,
                CorpusInputCodec.encode(
                        new CorpusInput(InputKind.EXPRESSION, new byte[0]),
                        GenerationMetadata.generated(0, 6, 12.5)));

        var result = execute("print", "--envelope", input.toString());

        assertEquals(CommandLine.ExitCode.OK, result.exitCode());
        assertEquals(
                String.join(
                        System.lineSeparator(),
                        "kind: expr",
                        "gen:",
                        "  generation: 0",
                        "  cohort: 6",
                        "  richness: 12.5",
                        "input:",
                        "  FALSE",
                        ""),
                result.out());
    }

    @Test
    void printsTheKnownDefectsOfAQuarantinedEntry(@TempDir Path directory) throws Exception {
        var input = directory.resolve("quarantined.cbor");
        Files.write(
                input,
                CorpusInputCodec.encode(
                        new CorpusInput(InputKind.EXPRESSION, new byte[0]),
                        GenerationMetadata.generated(0, 6, 12.5).withKnownDefects(List.of("string-set"))));

        var result = execute("print", "--envelope", input.toString());

        assertEquals(CommandLine.ExitCode.OK, result.exitCode());
        assertEquals(
                String.join(
                        System.lineSeparator(),
                        "kind: expr",
                        "gen:",
                        "  generation: 0",
                        "  cohort: 6",
                        "  richness: 12.5",
                        "  knownDefects: string-set",
                        "input:",
                        "  FALSE",
                        ""),
                result.out());
    }

    @Test
    void printsTheKnownDefectSignaturesAnEntryMatches(@TempDir Path directory) throws Exception {
        var input = directory.resolve("empty.cbor");
        Files.write(input, CorpusInputCodec.encode(new CorpusInput(InputKind.EXPRESSION, new byte[0])));
        var database = Files.writeString(directory.resolve("known-defects.toml"), """
                [[signature]]
                id = "false-literal"
                references = ["none"]
                description = "The literal FALSE."
                status = "open"
                match = ['FALSE']
                """);

        var matched = execute("print", "--known-defects", database.toString(), input.toString());
        var combined = execute(
                "print", "--spec", "--known-defects", database.toString(), input.toString());
        var missing = execute(
                "print", "--known-defects", directory.resolve("missing.toml").toString(), input.toString());

        assertEquals(CommandLine.ExitCode.OK, matched.exitCode());
        assertEquals(
                String.join(
                        System.lineSeparator(),
                        "false-literal: The literal FALSE.",
                        "  status: open",
                        "  reference: none",
                        "  matched:",
                        "    FALSE",
                        ""),
                matched.out());
        assertEquals(CommandLine.ExitCode.USAGE, combined.exitCode());
        assertTrue(combined.err().contains("--known-defects cannot be combined with an output mode"));
        assertEquals(CommandLine.ExitCode.SOFTWARE, missing.exitCode());
        assertTrue(missing.err().contains("cannot read known-defect database"));
    }

    @Test
    void printsZeroEnvelopeDuration(@TempDir Path directory) throws Exception {
        var input = directory.resolve("metadata.cbor");
        var timestamp = Instant.parse("2026-08-13T14:26:07Z");
        var encoded = CorpusEnvelopeCodec.withStageMetadata(
                CorpusInputCodec.encode(new CorpusInput(InputKind.EXPRESSION, new byte[0])),
                new StageMetadata("parser", CorpusVerdict.FAIL, timestamp, timestamp));
        Files.write(input, encoded);

        var result = execute("print", "--envelope", input.toString());

        assertEquals(CommandLine.ExitCode.OK, result.exitCode());
        assertTrue(result.out().contains(
                "endTime: 2026-08-13T14:26:07Z (duration: 0s)"));
        assertEquals("", result.err());
    }

    @Test
    void indentsEveryLineOfMultilineEnvelopeInput(@TempDir Path directory) throws Exception {
        var input = directory.resolve("multiline.cbor");
        var generatorInput = Base64.getDecoder()
                .decode("oWlbu/lcICTmLYuLehhsmLirN+8aGYYJ7mQ=");
        Files.write(
                input, CorpusInputCodec.encode(new CorpusInput(InputKind.EXPRESSION, generatorInput)));

        var result = execute("print", "--envelope", input.toString());

        assertEquals(CommandLine.ExitCode.OK, result.exitCode());
        var marker = "input:" + System.lineSeparator();
        var renderedInput = result.out().substring(result.out().indexOf(marker) + marker.length());
        assertTrue(renderedInput.lines().count() > 1);
        assertTrue(renderedInput.lines().allMatch(line -> line.startsWith("  ")));
        assertEquals("", result.err());
    }

    @Test
    void printsTheCompleteParserSpecification(@TempDir Path directory) throws Exception {
        var input = directory.resolve("empty.cbor");
        Files.write(input, CorpusInputCodec.encode(new CorpusInput(InputKind.EXPRESSION, new byte[0])));

        var result = execute("print", "--spec", input.toString());

        assertEquals(CommandLine.ExitCode.OK, result.exitCode());
        assertTrue(result.out().contains("MODULE FuzzInput"));
        assertTrue(result.out()
                .contains("EXTENDS Integers, Sequences, FiniteSets, TLC, Apalache, Variants"));
        assertTrue(result.out().contains("@type: Bool;"), result.out());
        assertTrue(result.out().contains("VARIABLE"));
        assertTrue(result.out().contains("exprValue"));
        assertTrue(result.out().contains("Init == exprValue = FALSE"));
        assertTrue(result.out().contains("Next == UNCHANGED exprValue"));
        assertTrue(result.out().contains("Inv == exprValue = FALSE"));
        assertEquals("", result.err());
    }

    @Test
    void printsTheTypedApalacheIr(@TempDir Path directory) throws Exception {
        var input = directory.resolve("empty.cbor");
        Files.write(input, CorpusInputCodec.encode(new CorpusInput(InputKind.EXPRESSION, new byte[0])));

        var result = execute("print", "--apalache-ir", input.toString());

        assertEquals(CommandLine.ExitCode.OK, result.exitCode());
        assertTrue(result.out().contains("\"name\": \"ApalacheIR\""), result.out());
        assertTrue(result.out().contains("\"name\": \"FuzzInput\""), result.out());
        assertTrue(result.out().contains("\"type\": \"Bool\""), result.out());
        assertEquals("", result.err());
    }

    @Test
    void rejectsRawPrintInput(@TempDir Path directory) throws Exception {
        var raw = directory.resolve("raw.bin");
        Files.write(raw, new byte[] {0});

        var rawResult = execute("print", raw.toString());
        var rawEnvelopeResult = execute("print", "--envelope", raw.toString());

        assertEquals(CommandLine.ExitCode.SOFTWARE, rawResult.exitCode());
        assertTrue(rawResult.err().contains("cannot decode"));
        assertEquals(CommandLine.ExitCode.SOFTWARE, rawEnvelopeResult.exitCode());
        assertTrue(rawEnvelopeResult.err().contains("cannot decode"));
    }

    @Test
    void printsAModuleInputAsItsModule(@TempDir Path directory) throws Exception {
        // A module input has no single expression to print, so the default output is the module
        // that an expression input reaches only through --spec.
        var module = directory.resolve("module.cbor");
        Files.write(
                module,
                CorpusInputCodec.encode(
                        new CorpusInput(InputKind.MODULE, new byte[] {0})));

        var result = execute("print", module.toString());
        var envelopeResult = execute("print", "--envelope", module.toString());

        assertEquals(CommandLine.ExitCode.OK, result.exitCode(), result.err());
        assertTrue(result.out().contains("MODULE FuzzInput"), result.out());
        assertTrue(result.out().contains("step < 5 /\\ var0' = FALSE"), result.out());
        assertEquals(CommandLine.ExitCode.OK, envelopeResult.exitCode(), envelopeResult.err());
        assertTrue(envelopeResult.out().contains("kind: module"), envelopeResult.out());
    }

    @Test
    void printsUsingCorpusGeneratorConfiguration(@TempDir Path directory) throws Exception {
        var corpus = initializeSmallCorpus(directory, 0, 0);
        var input = directory.resolve("empty.cbor");
        Files.write(input, CorpusInputCodec.encode(new CorpusInput(InputKind.EXPRESSION, new byte[0])));

        var result = execute("print", "--corpus=" + corpus, input.toString());
        var envelope = execute(
                "print", "--envelope", "--corpus=" + corpus, input.toString());

        assertEquals(CommandLine.ExitCode.OK, result.exitCode());
        assertEquals("FALSE" + System.lineSeparator(), result.out());
        assertEquals("", result.err());
        assertEquals(CommandLine.ExitCode.OK, envelope.exitCode());
        assertTrue(envelope.out().endsWith(
                "input:" + System.lineSeparator() + "  FALSE" + System.lineSeparator()));
        assertEquals("", envelope.err());
    }

    @Test
    void rejectsCombiningSpecificationAndEnvelopeOutput(@TempDir Path directory)
            throws Exception {
        var input = directory.resolve("input.cbor");
        Files.write(input, CorpusInputCodec.encode(new CorpusInput(InputKind.EXPRESSION, new byte[0])));

        var result = execute("print", "--spec", "--envelope", input.toString());

        assertEquals(CommandLine.ExitCode.USAGE, result.exitCode());
        assertEquals("", result.out());
        assertTrue(result.err().contains("mutually exclusive"));
    }

    @Test
    void rejectsCombiningApalacheIrWithAnotherOutputMode(@TempDir Path directory)
            throws Exception {
        var input = directory.resolve("input.cbor");
        Files.write(input, CorpusInputCodec.encode(new CorpusInput(InputKind.EXPRESSION, new byte[0])));

        var result = execute("print", "--apalache-ir", "--spec", input.toString());

        assertEquals(CommandLine.ExitCode.USAGE, result.exitCode());
        assertEquals("", result.out());
        assertTrue(result.err().contains("mutually exclusive"));
    }

    @Test
    void reportsUnreadablePrintInput(@TempDir Path directory) {
        var missing = directory.resolve("missing.cbor");

        var result = execute("print", missing.toString());

        assertEquals(CommandLine.ExitCode.SOFTWARE, result.exitCode());
        assertEquals("", result.out());
        assertTrue(result.err().contains("fuzztla: cannot read"));
        assertTrue(result.err().contains("missing.cbor"));
    }

    @Test
    void reportsUnreadablePrintCorpus(@TempDir Path directory) throws Exception {
        var input = directory.resolve("input.cbor");
        Files.write(input, CorpusInputCodec.encode(new CorpusInput(InputKind.EXPRESSION, new byte[0])));

        var result = execute("print", "--corpus=" + directory.resolve("missing"), input.toString());

        assertEquals(CommandLine.ExitCode.SOFTWARE, result.exitCode());
        assertTrue(result.err().contains("cannot read corpus"));
    }

    /** One JVM writes every entry; a broken one is reported and does not stop the others. */
    @Test
    void exportsSeveralEntriesOfACorpus(@TempDir Path directory) throws Exception {
        var corpus = initializeSmallCorpus(directory, 1, 16);
        var encoded = CorpusInputCodec.encode(new CorpusInput(InputKind.EXPRESSION, new byte[0]));
        var first = Files.write(directory.resolve("first.cbor"), encoded);
        var broken = Files.write(directory.resolve("broken.cbor"), new byte[] {1});
        var last = Files.write(directory.resolve("last.cbor"), encoded);
        var output = directory.resolve("out");
        var list = Files.writeString(directory.resolve("list.txt"),
                String.join(System.lineSeparator(), first.toString(), broken.toString(), last.toString()));

        var result = execute("print", "--corpus=" + corpus, "--output-dir=" + output, "@" + list);
        var single = execute("print", "--corpus=" + corpus, "--spec", first.toString());

        assertEquals(CommandLine.ExitCode.SOFTWARE, result.exitCode());
        assertTrue(result.err().contains("cannot export '" + broken + "'"), result.err());
        assertTrue(result.out().contains("wrote 2 of 3 entries"), result.out());
        for (var name : List.of("first", "last")) {
            var entry = output.resolve(name);
            assertEquals(single.out().stripTrailing(),
                    Files.readString(entry.resolve("FuzzInput.tla")).stripTrailing());
            assertTrue(Files.readString(entry.resolve("run1.cfg")).contains("INVARIANT"));
            assertFalse(Files.exists(entry.resolve("run2.cfg")));
        }
        assertFalse(Files.exists(output.resolve("broken")));
    }

    @Test
    void rejectsPrintExportsWithoutACorpusOrWithAnOutputMode(@TempDir Path directory) {
        var output = "--output-dir=" + directory.resolve("out");

        var withoutCorpus = execute("print", output, "entry.cbor");
        var withMode = execute("print", output, "--corpus=" + directory, "--envelope", "entry.cbor");

        assertEquals(CommandLine.ExitCode.USAGE, withoutCorpus.exitCode());
        assertTrue(withoutCorpus.err().contains("--output-dir needs --corpus"));
        assertEquals(CommandLine.ExitCode.USAGE, withMode.exitCode());
        assertTrue(withMode.err().contains("--output-dir cannot be combined"));
    }

    @Test
    void rejectsExtraPrintArguments(@TempDir Path directory) throws Exception {
        var input = directory.resolve("input.cbor");
        Files.write(input, CorpusInputCodec.encode(new CorpusInput(InputKind.EXPRESSION, new byte[0])));

        var result = execute("print", input.toString(), "extra");

        assertEquals(CommandLine.ExitCode.USAGE, result.exitCode());
        assertTrue(result.err().contains("several files need --output-dir"));
    }

    private Path initializeSmallCorpus(Path directory, int entries, int maximumInputBytes)
            throws Exception {
        var corpus = directory.resolve("corpus");
        assertEquals(
                CommandLine.ExitCode.OK,
                execute("init", "--how=pbt", "--corpus=" + corpus).exitCode());
        var config = new FuzzTlaConfig(
                InputKind.EXPRESSION,
                IrGenerationConfig.defaults(),
                new WorkflowConfig(
                        entries,
                        InputStageConfig.of(entries),
                        new ParserStageConfig(entries, 10),
                        Map.of(
                                CorpusStage.TLC,
                                new CheckerStageConfig(entries, 10, 512, 1),
                                CorpusStage.TLCN,
                                new CheckerStageConfig(entries, 10, 512, 1),
                                CorpusStage.APALACHE,
                                new CheckerStageConfig(entries, 10, 512, 1),
                                CorpusStage.GENERIC,
                                new CheckerStageConfig(entries, 10, 512, 1))),
                new PbtConfig(maximumInputBytes, 10, 2.0, 1.5), MutatorConfig.defaults(), OperatorLibraryConfig.empty())
                .withSeeds(SeedConfig.derive(42));
        Files.writeString(
                corpus.resolve(CorpusPath.CONFIG.relativePath()),
                TomlConfig.render(config),
                StandardCharsets.UTF_8);
        return corpus;
    }

    private String hash(byte[] input) throws Exception {
        return Digests.digest(input);
    }

    private Result execute(String... args) {
        var out = new ByteArrayOutputStream();
        var err = new ByteArrayOutputStream();
        var commandLine = new CommandLine(new FuzzTlaCommand());
        commandLine.setOut(new PrintWriter(out, true, StandardCharsets.UTF_8));
        commandLine.setErr(new PrintWriter(err, true, StandardCharsets.UTF_8));

        var exitCode = commandLine.execute(args);
        return new Result(
                exitCode,
                out.toString(StandardCharsets.UTF_8),
                err.toString(StandardCharsets.UTF_8));
    }

    private record Result(int exitCode, String out, String err) {}
}
