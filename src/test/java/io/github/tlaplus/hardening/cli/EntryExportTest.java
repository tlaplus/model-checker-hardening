package io.github.tlaplus.hardening.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tlaplus.hardening.config.FuzzTlaConfig;
import io.github.tlaplus.hardening.workflow.WorkflowException;
import io.github.tlaplus.hardening.workflow.tlc.TlcConfiguration;
import io.github.tlaplus.hardening.workflow.worker.CheckKind;
import io.github.tlaplus.hardening.workflow.worker.CheckRequest;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EntryExportTest {
    /** A temporal relation takes three TLC runs (ADR 0027 §4), numbered in the order they run. */
    @Test
    void writesOneConfigurationPerTlcRun(@TempDir Path directory) throws Exception {
        var texts = TlcConfiguration.texts(new CheckRequest(3, CheckKind.RELATION_AND_PROPERTIES));

        EntryExport.write("module", texts, directory);

        assertEquals(3, texts.size());
        assertEquals("module", Files.readString(directory.resolve(EntryExport.MODULE_FILE)));
        for (var index = 0; index < texts.size(); index++) {
            assertEquals(texts.get(index), Files.readString(directory.resolve(EntryExport.configurationFile(index + 1))));
        }
    }

    /** Ctrl-C interrupts the thread, which must not go on with the remaining entries. */
    @Test
    void anInterruptionStopsTheExport(@TempDir Path directory) {
        Thread.currentThread().interrupt();
        try {
            var failure = assertThrows(WorkflowException.class, () -> EntryExport.export(FuzzTlaConfig.defaults(),
                    List.of(Path.of("entry.cbor")), directory, (entry, exception) -> {}));
            assertTrue(failure.getMessage().contains("interrupted"), failure.getMessage());
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void theDirectoryOfAnEntryDropsTheExtensionOnly() {
        assertEquals("ab12", EntryName.stem(Path.of("corpus/03aggregator-fail/ab12.cbor")));
        assertEquals("notes.txt", EntryName.stem(Path.of("notes.txt")));
    }
}
