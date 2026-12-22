package io.github.tlaplus.hardening.cli;

import io.github.tlaplus.hardening.config.FuzzTlaConfig;
import io.github.tlaplus.hardening.corpus.CorpusInputCodec;
import io.github.tlaplus.hardening.workflow.WorkflowException;
import io.github.tlaplus.hardening.workflow.spec.FuzzInputModule;
import io.github.tlaplus.hardening.workflow.spec.SpecDecoders;
import io.github.tlaplus.hardening.workflow.spec.SpecText;
import io.github.tlaplus.hardening.workflow.tlc.TlcConfiguration;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Writes corpus entries as the files TLC checks, all in one JVM: per entry a directory named after
 * the entry's file, with the module and one configuration per TLC invocation, {@code run1.cfg},
 * {@code run2.cfg} and so on.
 */
final class EntryExport {
    static final String MODULE_FILE = FuzzInputModule.MODULE_NAME + ".tla";

    private EntryExport() {}

    static String configurationFile(int run) {
        return "run" + run + ".cfg";
    }

    /**
     * Exports {@code entries} below {@code output}. An entry that cannot be exported is given to
     * {@code onFailure} and does not stop the others; an interruption of the thread does.
     *
     * @return the number of entries that failed
     */
    static int export(
            FuzzTlaConfig config, List<Path> entries, Path output, BiConsumer<Path, Throwable> onFailure)
            throws WorkflowException {
        var decoders = SpecDecoders.prepare(config, config.workflow().technique());
        var failures = 0;
        for (var entry : entries) {
            if (Thread.currentThread().isInterrupted()) {
                throw new WorkflowException("interrupted before entry '" + entry + "'");
            }
            try {
                var artifact = decoders.decode(CorpusInputCodec.decode(Files.readAllBytes(entry)));
                // Rendered first, so that a failure leaves no directory behind.
                write(SpecText.render(artifact), TlcConfiguration.texts(artifact.request()),
                        output.resolve(EntryName.stem(entry)));
            } catch (IOException | RuntimeException | StackOverflowError exception) {
                failures++;
                onFailure.accept(entry, exception);
            }
        }
        return failures;
    }

    static void write(String module, List<String> configurations, Path directory) throws IOException {
        Files.createDirectories(directory);
        Files.writeString(directory.resolve(MODULE_FILE), module);
        for (var index = 0; index < configurations.size(); index++) {
            Files.writeString(directory.resolve(configurationFile(index + 1)), configurations.get(index));
        }
    }
}
