package io.github.tlaplus.hardening.corpus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tlaplus.hardening.common.Digests;
import io.github.tlaplus.hardening.config.FuzzTlaConfig;
import io.github.tlaplus.hardening.config.TomlConfig;
import io.github.tlaplus.hardening.gen.InputKind;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DamagedEntrySweepTest {
    private static final String EMPTY_FILE_REASON =
            "invalid CBOR corpus entry: top-level value must be a map";

    @Test
    void removesAnInputThatAPowerLossLeftEmpty(@TempDir Path directory) throws Exception {
        var corpus = corpus(directory);
        var damaged = new byte[] {1, 2};
        var intact = new byte[] {3, 4};
        corpus.store(InputKind.EXPRESSION, damaged);
        corpus.store(InputKind.EXPRESSION, intact);
        Files.write(corpus.inputPath(damaged), new byte[0]);
        assertThrows(CorpusException.class, () -> corpus.recoverAndValidate(CorpusEntryValidator.NONE));

        var removed = corpus.removeDamagedEntries(2);

        assertEquals(List.of(new DamagedEntry(corpus.inputPath(damaged), EMPTY_FILE_REASON)), removed);
        assertTrue(Files.exists(corpus.inputPath(intact)));
        assertEquals(1, corpus.recoverAndValidate(CorpusEntryValidator.NONE).totalEntries());
    }

    @Test
    void removesEveryCheckerCopyOfADamagedEntry(@TempDir Path directory) throws Exception {
        var corpus = corpus(directory);
        var input = new byte[] {5, 6};
        corpus.store(InputKind.EXPRESSION, input);
        var name = fanOut(corpus, input);
        var tlc = corpus.resolve(CorpusPath.TLC_INPUT).resolve(name);
        var apalache = corpus.resolve(CorpusPath.APALACHE_INPUT).resolve(name);
        Files.write(tlc, new byte[0]);

        var removed = corpus.removeDamagedEntries(1);

        assertEquals(
                Map.of(tlc, EMPTY_FILE_REASON, apalache, "copy of a damaged entry"),
                byPath(removed));
        assertEquals(0, corpus.recoverAndValidate(CorpusEntryValidator.NONE).totalEntries());
    }

    @Test
    void removesTheCrashReportOfADamagedCrashEntry(@TempDir Path directory) throws Exception {
        var corpus = corpus(directory);
        var input = new byte[] {7, 8};
        corpus.store(InputKind.EXPRESSION, input);
        var name = fanOut(corpus, input);
        var crash = corpus.completeChecker(
                corpus.resolve(CorpusPath.TLC_INPUT).resolve(name),
                new StageResult(CorpusVerdict.CRASH, Instant.ofEpochSecond(3), Instant.ofEpochSecond(4),
                        Optional.empty(), "checker crashed"));
        var pass = corpus.completeChecker(
                corpus.resolve(CorpusPath.APALACHE_INPUT).resolve(name),
                new StageResult(CorpusVerdict.PASS, Instant.ofEpochSecond(5), Instant.ofEpochSecond(6)));
        var report = corpus.resolve(CorpusPath.TLC_CRASH)
                .resolve(Digests.digest(input) + CorpusDirectory.CRASH_REPORT_EXTENSION);
        Files.write(crash, new byte[0]);

        var removed = corpus.removeDamagedEntries(1);

        assertEquals(
                Map.of(
                        crash, EMPTY_FILE_REASON,
                        report, "crash report of a damaged entry",
                        pass, "copy of a damaged entry"),
                byPath(removed));
        assertEquals(0, corpus.recoverAndValidate(CorpusEntryValidator.NONE).totalEntries());
    }

    @Test
    void removesAnEntryNotNamedByItsDigest(@TempDir Path directory) throws Exception {
        var corpus = corpus(directory);
        var input = new byte[] {9};
        corpus.store(InputKind.EXPRESSION, input);
        var misnamed = corpus.inputPath(new byte[] {10});
        Files.copy(corpus.inputPath(input), misnamed);

        var removed = corpus.removeDamagedEntries(1);

        assertEquals(
                List.of(new DamagedEntry(misnamed, "corpus entry hash does not match its input")),
                removed);
        assertEquals(1, corpus.recoverAndValidate(CorpusEntryValidator.NONE).totalEntries());
    }

    @Test
    void leavesAnUndamagedCorpusUnchanged(@TempDir Path directory) throws Exception {
        var corpus = corpus(directory);
        var input = new byte[] {11, 12};
        corpus.store(InputKind.EXPRESSION, input);
        fanOut(corpus, input);
        corpus.store(InputKind.EXPRESSION, new byte[] {13});

        assertEquals(List.of(), corpus.removeDamagedEntries(4));
        assertEquals(2, corpus.recoverAndValidate(CorpusEntryValidator.NONE).totalEntries());
    }

    private static CorpusDirectory corpus(Path directory) throws Exception {
        return CorpusDirectory.initialize(
                directory.resolve("corpus"), TomlConfig.render(FuzzTlaConfig.defaults()));
    }

    /** Passes a stored input through the parser into both checker branches. */
    private static Path fanOut(CorpusDirectory corpus, byte[] input) throws Exception {
        var parserPass = corpus.completeParser(
                corpus.inputPath(input),
                new StageResult(CorpusVerdict.PASS, Instant.ofEpochSecond(1), Instant.ofEpochSecond(2)));
        corpus.fanOutParserPass(parserPass);
        return parserPass.getFileName();
    }

    private static Map<Path, String> byPath(List<DamagedEntry> removed) {
        return removed.stream().collect(Collectors.toMap(DamagedEntry::path, DamagedEntry::reason));
    }
}
