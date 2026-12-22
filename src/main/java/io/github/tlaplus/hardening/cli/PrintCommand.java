package io.github.tlaplus.hardening.cli;

import io.github.tlaplus.hardening.common.ArchRole;
import io.github.tlaplus.hardening.common.Key;
import io.github.tlaplus.hardening.common.Role;
import io.github.tlaplus.hardening.config.ConfigException;
import io.github.tlaplus.hardening.config.TomlConfig;
import io.github.tlaplus.hardening.corpus.CorpusDirectory;
import io.github.tlaplus.hardening.corpus.CorpusEnvelope;
import io.github.tlaplus.hardening.corpus.CorpusEnvelopeCodec;
import io.github.tlaplus.hardening.corpus.CorpusException;
import io.github.tlaplus.hardening.corpus.CorpusInput;
import io.github.tlaplus.hardening.corpus.CorpusInputCodec;
import io.github.tlaplus.hardening.corpus.CorpusFormatException;
import io.github.tlaplus.hardening.corpus.CorpusPath;
import io.github.tlaplus.hardening.config.FuzzTlaConfig;
import io.github.tlaplus.hardening.signature.KnownDefectDatabase;
import io.github.tlaplus.hardening.signature.KnownDefectDatabaseException;
import io.github.tlaplus.hardening.workflow.WorkflowException;
import io.github.tlaplus.hardening.workflow.spec.SpecDecoders;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import picocli.CommandLine.ArgGroup;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;
import picocli.CommandLine;

/**
 * {@code fuzztla print}: decodes a payload or corpus envelope and renders it, with the known
 * defects it matches.
 */
@ArchRole(Role.ENTRY_POINT)
@Key
@Command(
        name = "print",
        description =
                "Print a TLA+ expression, tool specification, or decoded corpus envelope.")
final class PrintCommand implements Callable<Integer> {
    @Option(
            names = {"-h", "--help"},
            usageHelp = true,
            description = "Show this help message and exit.")
    private boolean helpRequested;

    @Option(
            names = "--corpus",
            paramLabel = "DIR",
            description = "Use generator settings from this corpus.")
    private Path corpus;

    @ArgGroup(exclusive = true, multiplicity = "0..1")
    private OutputMode outputMode;

    @Option(
            names = "--known-defects",
            paramLabel = "FILE",
            description = "Report the signatures of this known-defect database that match the"
                    + " input. Repeatable; relative to the current directory.")
    private List<Path> knownDefects = List.of();

    @Option(
            names = "--output-dir",
            paramLabel = "DIR",
            description = "Write the module and TLC's configurations of every FILE to a directory"
                    + " of its own below DIR. Needs --corpus.")
    private Path outputDirectory;

    @Parameters(
            arity = "1..*",
            paramLabel = "FILE",
            description = "CBOR corpus input; several only with --output-dir. @LIST reads the"
                    + " arguments from the file LIST.")
    private List<Path> inputs;

    @Spec private CommandSpec spec;

    @Override
    public Integer call() {
        var misuse = misuse();
        if (misuse.isPresent()) {
            spec.commandLine().getErr().printf("fuzztla: %s%n", misuse.get());
            return CommandLine.ExitCode.USAGE;
        }
        final KnownDefectDatabase database;
        try {
            database = KnownDefectDatabase.load(knownDefects);
        } catch (KnownDefectDatabaseException exception) {
            spec.commandLine().getErr().printf("fuzztla: %s%n", exception.getMessage());
            return CommandLine.ExitCode.SOFTWARE;
        }

        final FuzzTlaConfig config;
        if (corpus == null) {
            config = FuzzTlaConfig.defaults();
        } else {
            try {
                config = TomlConfig.read(CorpusDirectory.openExisting(corpus).resolve(CorpusPath.CONFIG));
            } catch (IOException | ConfigException | CorpusException exception) {
                CommandDiagnostic.print(spec.commandLine().getErr(), "cannot read corpus", corpus, exception);
                return CommandLine.ExitCode.SOFTWARE;
            }
        }
        return outputDirectory == null ? print(config, database, inputs.getFirst()) : export(config);
    }

    /** What is wrong with the combination of options, if anything. */
    private Optional<String> misuse() {
        if (!knownDefects.isEmpty() && outputMode != null) {
            return Optional.of("--known-defects cannot be combined with an output mode");
        }
        if (outputDirectory == null) {
            return inputs.size() > 1
                    ? Optional.of("several files need --output-dir") : Optional.empty();
        }
        if (!knownDefects.isEmpty() || outputMode != null) {
            return Optional.of("--output-dir cannot be combined with --known-defects or an output mode");
        }
        return corpus == null ? Optional.of("--output-dir needs --corpus") : Optional.empty();
    }

    private int export(FuzzTlaConfig config) {
        var err = spec.commandLine().getErr();
        try (var shutdown = RunShutdownHook.install()) {
            var failures = EntryExport.export(config, inputs, outputDirectory,
                    (entry, failure) -> CommandDiagnostic.print(err, "cannot export", entry, failure));
            spec.commandLine().getOut().printf("fuzztla: wrote %d of %d entries to '%s'%n",
                    inputs.size() - failures, inputs.size(), outputDirectory);
            return failures == 0 ? CommandLine.ExitCode.OK : CommandLine.ExitCode.SOFTWARE;
        } catch (WorkflowException | RuntimeException exception) {
            CommandDiagnostic.print(err, "cannot decode the entries of", corpus, exception);
            return CommandLine.ExitCode.SOFTWARE;
        }
    }

    private int print(FuzzTlaConfig config, KnownDefectDatabase database, Path input) {
        final byte[] encoded;
        try {
            encoded = Files.readAllBytes(input);
        } catch (IOException exception) {
            CommandDiagnostic.print(spec.commandLine().getErr(), "cannot read", input, exception);
            return CommandLine.ExitCode.SOFTWARE;
        }

        final CorpusInput corpusInput;
        final CorpusEnvelope envelope;
        try {
            if (printsEnvelope()) {
                envelope = CorpusEnvelopeCodec.decodeEnvelope(encoded);
                corpusInput = envelope.corpusInput();
            } else {
                envelope = null;
                corpusInput = CorpusInputCodec.decode(encoded);
            }
        } catch (CorpusFormatException exception) {
            CommandDiagnostic.print(spec.commandLine().getErr(), "cannot decode", input, exception);
            return CommandLine.ExitCode.SOFTWARE;
        }
        try (var shutdown = RunShutdownHook.install()) {
            // Without a corpus, the default configuration decodes the input as a pbt entry.
            var decoders = SpecDecoders.prepare(config, config.workflow().technique());
            var artifact = decoders.decode(corpusInput);
            if (!knownDefects.isEmpty()) {
                print(KnownDefectReport.render(
                        database.matches(artifact.module(), artifact.entryPoints())));
                return CommandLine.ExitCode.OK;
            }
            var rendered = DecodedInputRenderer.render(artifact, renderMode());
            // Every rendering can be reported inside its envelope, so the wrapping is decided
            // once here rather than in each branch.
            print(envelope == null ? rendered : EnvelopeReport.render(envelope, rendered));
            return CommandLine.ExitCode.OK;
        } catch (WorkflowException | RuntimeException | StackOverflowError exception) {
            CommandDiagnostic.print(
                    spec.commandLine().getErr(), "cannot generate a specification from", input, exception);
            return CommandLine.ExitCode.SOFTWARE;
        }
    }

    private DecodedInputRenderer.Mode renderMode() {
        if (outputMode == null || outputMode.envelope) {
            return DecodedInputRenderer.Mode.DEFAULT;
        }
        return outputMode.apalacheIr
                ? DecodedInputRenderer.Mode.APALACHE_IR
                : DecodedInputRenderer.Mode.SPECIFICATION;
    }

    private boolean printsEnvelope() {
        return outputMode != null && outputMode.envelope;
    }

    private void print(String output) {
        var writer = spec.commandLine().getOut();
        writer.print(output);
        if (!output.endsWith("\n")) {
            writer.println();
        }
        writer.flush();
    }

    private static final class OutputMode {
        @Option(
                names = "--apalache-ir",
                description = "Print the typed JSON specification passed to Apalache.")
        private boolean apalacheIr;

        @Option(
                names = "--spec",
                description = "Print the TLA+ specification passed to the parser and TLC.")
        private boolean specification;

        @Option(
                names = "--envelope",
                description = "Print supported envelope fields with input rendered as TLA+.")
        private boolean envelope;
    }
}
