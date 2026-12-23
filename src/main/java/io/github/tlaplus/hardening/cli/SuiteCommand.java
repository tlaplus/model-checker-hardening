package io.github.tlaplus.hardening.cli;

import io.github.tlaplus.hardening.common.ArchRole;
import io.github.tlaplus.hardening.common.Key;
import io.github.tlaplus.hardening.common.Role;
import io.github.tlaplus.hardening.config.ConfigException;
import io.github.tlaplus.hardening.config.FuzzTlaConfig;
import io.github.tlaplus.hardening.config.TomlConfig;
import io.github.tlaplus.hardening.corpus.CorpusDirectory;
import io.github.tlaplus.hardening.corpus.CorpusException;
import io.github.tlaplus.hardening.corpus.CorpusPath;
import io.github.tlaplus.hardening.corpus.Technique;
import io.github.tlaplus.hardening.workflow.CorpusTools;
import io.github.tlaplus.hardening.workflow.WorkflowException;
import io.github.tlaplus.hardening.workflow.spec.SpecDecoders;
import io.github.tlaplus.hardening.workflow.suite.TestSuite;
import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Spec;

/** {@code fuzztla suite}: selects a reusable test suite from a corpus with {@code TestSuite} (ADR 0037). */
@ArchRole(Role.ENTRY_POINT)
@Key
@Command(
        name = "suite",
        description = "Select a small, self-contained suite of TLA+ tests from a corpus.")
final class SuiteCommand implements Callable<Integer> {
    @Option(
            names = {"-h", "--help"},
            usageHelp = true,
            description = "Show this help message and exit.")
    private boolean helpRequested;

    @Option(
            names = "--corpus",
            defaultValue = "corpus",
            paramLabel = "DIR",
            description = "Corpus directory (default: ${DEFAULT-VALUE}).")
    private Path corpus;

    @Option(
            names = {"-o", "--output"},
            paramLabel = "DIR",
            description = "Directory of the suite. Default: " + TestSuite.DIRECTORY + " in the corpus directory.")
    private Path output;

    @Option(names = "--force", description = "Replace an existing suite.")
    private boolean force;

    @Option(
            names = "--witnesses",
            defaultValue = "1",
            paramLabel = "N",
            description = "Tests to keep for each coverage item (default: ${DEFAULT-VALUE}).")
    private int witnesses;

    @Option(
            names = "--max-cpus",
            converter = RunCommand.CpuCountConverter.class,
            paramLabel = "N",
            description = "Threads that replay inputs (default: all available processors).")
    private int maximumCpus = Runtime.getRuntime().availableProcessors();

    @Spec private CommandSpec spec;

    @Override
    public Integer call() {
        var err = spec.commandLine().getErr();
        if (witnesses < 1) {
            err.println("fuzztla: --witnesses must be positive");
            return CommandLine.ExitCode.USAGE;
        }
        try (var shutdown = RunShutdownHook.install()) {
            var directory = CorpusDirectory.openExisting(corpus);
            var config = TomlConfig.read(directory.resolve(CorpusPath.CONFIG));
            requireSupported(config);
            var root = directory.resolve(CorpusPath.ROOT);
            var suite = new TestSuite(SpecDecoders.prepare(config, config.workflow().technique()),
                    new TestSuite.Provenance(new FuzzTlaCommand.VersionProvider().getVersion()[0],
                            CorpusTools.tlcRevision(config), root.toAbsolutePath().normalize().getFileName().toString()));
            var destination = output == null ? root.resolve(TestSuite.DIRECTORY) : output;
            try (var lock = directory.acquireExclusiveLock()) {
                var summary = suite.write(directory.storedEntries(), destination,
                        new TestSuite.Options(witnesses, maximumCpus), force);
                spec.commandLine().getOut().printf(
                        "fuzztla: wrote %d tests for %d coverage items to '%s' (%d candidates, %d entries skipped)%n",
                        summary.tests(), summary.coverageItems(), destination, summary.candidates(), summary.skipped());
            }
            return CommandLine.ExitCode.OK;
        } catch (CancellationException exception) {
            err.printf("fuzztla: selection from '%s' interrupted%n", corpus);
            return CommandLine.ExitCode.SOFTWARE;
        } catch (IOException | ConfigException | CorpusException | WorkflowException exception) {
            CommandDiagnostic.print(err, "cannot select a suite from", corpus, exception);
            return CommandLine.ExitCode.SOFTWARE;
        }
    }

    /** Refuses a corpus whose modules would not stand alone or encode an oracle of FuzzTLA. */
    private static void requireSupported(FuzzTlaConfig config) throws WorkflowException {
        if (config.workflow().technique() != Technique.PBT) {
            throw new WorkflowException("only a corpus with technique = \"pbt\" gives a test suite");
        }
        if (!config.libraries().sourceCheckerClasspath().isEmpty()) {
            throw new WorkflowException("the modules of the corpus need the libraries of generator.classpath,"
                    + " which a test suite does not carry");
        }
    }
}
