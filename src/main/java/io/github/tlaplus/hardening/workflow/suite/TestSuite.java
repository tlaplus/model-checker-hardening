package io.github.tlaplus.hardening.workflow.suite;

import io.github.tlaplus.hardening.common.ArchRole;
import io.github.tlaplus.hardening.common.Cleanup;
import io.github.tlaplus.hardening.common.FileTrees;
import io.github.tlaplus.hardening.common.Key;
import io.github.tlaplus.hardening.common.Role;
import io.github.tlaplus.hardening.corpus.CorpusEnvelopeCodec;
import io.github.tlaplus.hardening.corpus.CorpusException;
import io.github.tlaplus.hardening.corpus.CorpusFormatException;
import io.github.tlaplus.hardening.corpus.StoredEntry;
import io.github.tlaplus.hardening.workflow.WorkflowException;
import io.github.tlaplus.hardening.workflow.spec.EvaluatedExprs;
import io.github.tlaplus.hardening.workflow.spec.FuzzInputModule;
import io.github.tlaplus.hardening.workflow.spec.SpecDecoders;
import io.github.tlaplus.hardening.workflow.spec.SpecText;
import io.github.tlaplus.hardening.workflow.tlc.TlcConfiguration;
import io.github.tlaplus.hardening.workflow.worker.StandardModuleResources;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;

/**
 * Writes a test suite: a directory of TLA+ modules with TLC's results, which needs neither FuzzTLA
 * nor the corpus it was selected from (ADR 0037).
 *
 * <p>The suite is written beside its destination and moved there once complete, so a failed or
 * interrupted run leaves no partial suite.
 */
@ArchRole(Role.FACADE)
@Key
public final class TestSuite {
    /** The name of the suite in a corpus directory. */
    public static final String DIRECTORY = "99tests";

    static final String SUITE_FILE = "suite.yaml";
    static final String TEST_FILE = "test.yaml";
    static final String LIBRARY = "lib";
    /** The version of the layout and of the YAML files. */
    static final int FORMAT = 1;
    /** Digits of an entry's digest that name its test. */
    static final int NAME_DIGITS = 12;

    /**
     * What {@code suite.yaml} records about the origin of the suite.
     *
     * @param fuzztla the {@code fuzztla --version} string
     * @param tlc the revision of the TLC that gave the expected results
     * @param corpus the name of the corpus
     */
    public record Provenance(String fuzztla, String tlc, String corpus) {
        public Provenance {
            Objects.requireNonNull(fuzztla, "fuzztla");
            Objects.requireNonNull(tlc, "tlc");
            Objects.requireNonNull(corpus, "corpus");
        }
    }

    /**
     * How to select.
     *
     * @param witnesses how many of the smallest tests to keep for each coverage item
     * @param threads the threads that replay entries concurrently
     */
    public record Options(int witnesses, int threads) {}

    /**
     * What was written.
     *
     * @param tests the tests of the suite
     * @param coverageItems the items they cover
     * @param candidates the entries they were selected from
     * @param skipped the entries that could not be read or replayed
     */
    public record Summary(int tests, int coverageItems, int candidates, int skipped) {}

    private final SpecDecoders decoders;
    private final Provenance provenance;

    /** @param decoders decode the entries as the corpus's own run did */
    public TestSuite(SpecDecoders decoders, Provenance provenance) {
        this.decoders = Objects.requireNonNull(decoders, "decoders");
        this.provenance = Objects.requireNonNull(provenance, "provenance");
    }

    /**
     * Selects a suite from {@code entries} and writes it to {@code output}.
     *
     * @param replace whether to replace a suite at {@code output}; anything else there is refused
     * @throws java.util.concurrent.CancellationException if the calling thread is interrupted
     */
    public Summary write(List<StoredEntry> entries, Path output, Options options, boolean replace)
            throws IOException, CorpusException, WorkflowException {
        var destination = output.toAbsolutePath().normalize();
        requireReplaceable(destination, replace);
        var selected = new SuiteSelector(new EvaluatedExprs(decoders)::analyze, options.threads())
                .select(entries, options.witnesses());
        var summary = new Summary(
                selected.tests().size(), selected.coverageItems(), selected.candidates(), selected.skipped());
        Files.createDirectories(destination.getParent());
        var temporary = Files.createTempDirectory(destination.getParent(), "." + destination.getFileName() + "-");
        try {
            var suite = Files.createDirectory(temporary.resolve(DIRECTORY));
            StandardModuleResources.copyApalacheModules(Files.createDirectory(suite.resolve(LIBRARY)));
            for (var test : selected.tests()) {
                write(test, suite);
            }
            Files.writeString(suite.resolve(SUITE_FILE), describe(summary, options));
            if (replace) {
                FileTrees.deleteRecursively(destination);
            }
            Files.move(suite, destination);
        } catch (IOException | CorpusException | WorkflowException | RuntimeException | Error failure) {
            Cleanup.suppressIOException(failure, () -> FileTrees.deleteRecursively(temporary));
            throw failure;
        }
        FileTrees.deleteRecursively(temporary);
        return summary;
    }

    /** Refuses a destination that exists, unless it is a suite that may be replaced. */
    private static void requireReplaceable(Path destination, boolean replace) throws WorkflowException {
        if (!Files.exists(destination, LinkOption.NOFOLLOW_LINKS)) {
            return;
        }
        if (!replace) {
            throw new WorkflowException("the output already exists: " + destination);
        }
        if (!Files.isRegularFile(destination.resolve(SUITE_FILE))) {
            throw new WorkflowException("refusing to replace a directory that is no test suite: " + destination);
        }
    }

    private void write(SelectedTest test, Path suite) throws IOException, CorpusException, WorkflowException {
        try {
            var envelope = CorpusEnvelopeCodec.decodeEnvelope(test.entry().read());
            var artifact = decoders.decode(envelope.corpusInput());
            var directory = Files.createDirectory(
                    suite.resolve(test.size().digest().substring(0, NAME_DIGITS)));
            Files.writeString(directory.resolve(FuzzInputModule.MODULE_NAME + ".tla"), SpecText.render(artifact));
            Files.writeString(directory.resolve(FuzzInputModule.MODULE_NAME + ".cfg"),
                    TlcConfiguration.text(artifact.request()));
            Files.writeString(directory.resolve(TEST_FILE),
                    TestDescription.render(test, envelope, provenance.corpus()));
        } catch (CorpusFormatException exception) {
            throw new WorkflowException("corpus entry changed during the selection: " + test.entry().path(), exception);
        }
    }

    private String describe(Summary summary, Options options) {
        var fields = new LinkedHashMap<String, Object>();
        fields.put("format", FORMAT);
        fields.put("fuzztla", provenance.fuzztla());
        fields.put("tlc", provenance.tlc());
        fields.put("corpus", provenance.corpus());
        fields.put("witnesses", options.witnesses());
        fields.put("tests", summary.tests());
        fields.put("coverageItems", summary.coverageItems());
        fields.put("candidates", summary.candidates());
        return Yaml.document(fields);
    }
}
