package io.github.tlaplus.hardening.workflow.suite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tlaplus.hardening.checker.CheckerFailure;
import io.github.tlaplus.hardening.checker.CheckerFailureCode;
import io.github.tlaplus.hardening.checker.ExplorationCount;
import io.github.tlaplus.hardening.checker.ExplorationMetrics;
import io.github.tlaplus.hardening.checker.ExplorationPhase;
import io.github.tlaplus.hardening.common.Digests;
import io.github.tlaplus.hardening.corpus.CorpusDirectory;
import io.github.tlaplus.hardening.corpus.CorpusEnvelopeCodec;
import io.github.tlaplus.hardening.corpus.CorpusInput;
import io.github.tlaplus.hardening.corpus.CorpusInputCodec;
import io.github.tlaplus.hardening.corpus.CorpusPath;
import io.github.tlaplus.hardening.corpus.CorpusStage;
import io.github.tlaplus.hardening.corpus.CorpusVerdict;
import io.github.tlaplus.hardening.corpus.GenerationMetadata;
import io.github.tlaplus.hardening.corpus.Mutation;
import io.github.tlaplus.hardening.corpus.StageMetadata;
import io.github.tlaplus.hardening.corpus.StageRecord;
import io.github.tlaplus.hardening.gen.IrGenerationConfig;
import io.github.tlaplus.hardening.gen.InputKind;
import io.github.tlaplus.hardening.mutation.MutationOperator;
import io.github.tlaplus.hardening.workflow.WorkflowException;
import io.github.tlaplus.hardening.workflow.spec.SpecDecoders;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TestSuiteTest {
    private static final Instant TIME = Instant.parse("2026-12-23T10:00:00Z");
    private static final TestSuite.Options OPTIONS = new TestSuite.Options(1, 2);
    private static final StageRecord PASS = record(CorpusVerdict.PASS, null, metrics(ExplorationPhase.COMPLETE)
            .count(ExplorationCount.DATA_ACTIONS, 1).count(ExplorationCount.DISTINCT_STATES, 7));
    private static final StageRecord VIOLATION = record(CorpusVerdict.COUNTEREXAMPLE, null,
            metrics(ExplorationPhase.INIT).count(ExplorationCount.TRACE_LENGTH, 0));
    private static final StageRecord ERROR = record(CorpusVerdict.FAIL,
            new CheckerFailure(CheckerFailureCode.SPEC_EVAL, Optional.of("Attempted to access index 3 of tuple")),
            metrics(ExplorationPhase.INIT));

    @TempDir private Path directory;
    private Path root;
    private Path output;

    @BeforeEach
    void initialize() throws Exception {
        root = directory.resolve("corpus");
        output = directory.resolve("suite");
        CorpusDirectory.initialize(root, "");
    }

    @Test
    void writesPassingAndFailingTestsWithTheirCoverage() throws Exception {
        var parent = Digests.digest(new byte[] {42});
        var pass = store(CorpusPath.QUALITY_FAIL, InputKind.MODULE, new byte[] {0}, PASS);
        var violation = store(CorpusPath.QUALITY_PASS, InputKind.MODULE, new byte[] {0, 0}, VIOLATION);
        var error = store(CorpusPath.AGGREGATOR_FAIL, InputKind.MODULE, new byte[] {0, 0, 0}, ERROR,
                Optional.of(GenerationMetadata.mutated(
                        4, 0, 1.0, new Mutation(parent, List.of(MutationOperator.BITFLIP)))));

        var summary = write(false);

        assertEquals(3, summary.tests());
        assertEquals(3, summary.candidates());
        assertEquals(0, summary.skipped());
        assertEquals(Set.of("suite.yaml", "lib", name(pass), name(violation), name(error)), files(output));
        assertEquals(Set.of("Apalache.tla", "Variants.tla"), files(output.resolve("lib")));
        assertEquals(Set.of("FuzzInput.tla", "FuzzInput.cfg", "test.yaml"), files(output.resolve(name(pass))));
        assertTrue(read(pass, "FuzzInput.tla").contains("MODULE FuzzInput"));
        assertTrue(read(pass, "FuzzInput.cfg").contains("SPECIFICATION Spec"));

        assertTrue(read(pass, "test.yaml").startsWith("expected: {verdict: pass, distinctStates: 7}\nwhy: "));
        assertTrue(read(violation, "test.yaml").startsWith("expected: {verdict: counterexample, traceLength: 0}\n"));
        var failing = read(error, "test.yaml");
        assertTrue(failing.startsWith("expected: {verdict: fail, error: spec_eval,"
                + " message: Attempted to access index 3 of tuple}\n"
                + "why: \"Smallest test on which TLC reports \\\"Attempted to access index N of tuple\\\""
                + " before the first step; and "), failing);
        assertTrue(failing.contains("\ncoverage:\n"
                + "  - {error: spec_eval, message: Attempted to access index N of tuple, phase: init, features: []}\n"), failing);
        assertTrue(read(pass, "test.yaml").contains("\n  - {verdict: pass, features: ["));
        assertTrue(read(violation, "test.yaml").contains(
                "\n  - {verdict: counterexample, phase: init, features: ["));
        assertTrue(failing.endsWith("origin: {corpus: corpus118, digest: " + yaml(error)
                + ", generation: 4, parent: " + yaml(parent) + ", root: " + yaml(parent) + "}\n"), failing);
        assertEquals("""
                format: 1
                fuzztla: fuzztla test
                tlc: abc
                corpus: corpus118
                witnesses: 1
                tests: 3
                coverageItems: %d
                candidates: 3
                """.formatted(summary.coverageItems()), Files.readString(output.resolve("suite.yaml")));
    }

    /** ADR 0037 §1: only modules that TLC judged are candidates. */
    @Test
    void leavesOutOtherKindsAndEntriesWithoutAVerdictOfTlc() throws Exception {
        store(CorpusPath.QUALITY_PASS, InputKind.EXPRESSION, new byte[] {0}, PASS);
        store(CorpusPath.TLC_CRASH, InputKind.MODULE, new byte[] {1}, record(CorpusVerdict.CRASH));
        Files.write(entry(CorpusPath.INPUT, Digests.digest(new byte[] {2})),
                CorpusInputCodec.encode(new CorpusInput(InputKind.MODULE, new byte[] {2})));
        Files.write(entry(CorpusPath.QUALITY_FAIL, Digests.digest(new byte[] {3})), new byte[] {1, 2, 3});

        assertEquals(new TestSuite.Summary(0, 0, 0, 1), write(false));
    }

    @Test
    void replacesASuiteOnlyOnRequest() throws Exception {
        var old = store(CorpusPath.QUALITY_FAIL, InputKind.MODULE, new byte[] {0, 0}, PASS);
        write(false);
        assertTrue(assertThrows(WorkflowException.class, () -> write(false)).getMessage().contains("already exists"));

        var smaller = store(CorpusPath.QUALITY_FAIL, InputKind.MODULE, new byte[] {0}, PASS);
        write(true);

        assertTrue(Files.isDirectory(output.resolve(name(smaller))));
        assertFalse(Files.exists(output.resolve(name(old))));
        assertEquals(Set.of("corpus", "suite"), files(directory));
    }

    @Test
    void neverReplacesADirectoryThatIsNoSuite() throws Exception {
        Files.createDirectory(output);
        var precious = Files.writeString(output.resolve("notes.txt"), "keep");

        var refused = assertThrows(WorkflowException.class, () -> write(true));

        assertTrue(refused.getMessage().contains("no test suite"), refused.getMessage());
        assertEquals("keep", Files.readString(precious));
    }

    private TestSuite.Summary write(boolean replace) throws Exception {
        var suite = new TestSuite(SpecDecoders.of(IrGenerationConfig.defaults()),
                new TestSuite.Provenance("fuzztla test", "abc", "corpus118"));
        return suite.write(CorpusDirectory.openExisting(root).storedEntries(), output, OPTIONS, replace);
    }

    private String store(CorpusPath location, InputKind kind, byte[] bytes, StageRecord tlc) throws Exception {
        return store(location, kind, bytes, tlc, Optional.empty());
    }

    private String store(CorpusPath location, InputKind kind, byte[] bytes, StageRecord tlc,
            Optional<GenerationMetadata> generation) throws Exception {
        var input = new CorpusInput(kind, bytes);
        var encoded = generation.isPresent()
                ? CorpusInputCodec.encode(input, generation.get()) : CorpusInputCodec.encode(input);
        var digest = Digests.digest(bytes);
        Files.write(entry(location, digest), CorpusEnvelopeCodec.withStageMetadata(
                encoded, new StageMetadata(CorpusStage.TLC.metadataName(), tlc)));
        return digest;
    }

    private Path entry(CorpusPath location, String digest) throws Exception {
        return Files.createDirectories(root.resolve(location.relativePath())).resolve(digest + ".cbor");
    }

    private String read(String digest, String file) throws Exception {
        return Files.readString(output.resolve(name(digest)).resolve(file));
    }

    private static String name(String digest) {
        return digest.substring(0, 12);
    }

    /** A digest that starts with a digit is quoted: YAML could read one as a number. */
    private static String yaml(String digest) {
        return Character.isDigit(digest.charAt(0)) ? '"' + digest + '"' : digest;
    }

    private static Set<String> files(Path directory) throws Exception {
        try (var files = Files.list(directory)) {
            return files.map(file -> file.getFileName().toString()).collect(Collectors.toCollection(TreeSet::new));
        }
    }

    private static ExplorationMetrics.Builder metrics(ExplorationPhase phase) {
        return ExplorationMetrics.builder().phase(phase);
    }

    private static StageRecord record(CorpusVerdict verdict) {
        return new StageRecord(verdict, TIME, TIME);
    }

    private static StageRecord record(
            CorpusVerdict verdict, CheckerFailure failure, ExplorationMetrics.Builder metrics) {
        return new StageRecord(
                verdict, TIME, TIME, Optional.ofNullable(failure), Optional.of(metrics.build()));
    }
}
