package io.github.tlaplus.hardening.corpus;

import static io.github.tlaplus.hardening.corpus.CorpusLayout.NO_FOLLOW_LINKS;

import io.github.tlaplus.hardening.common.ArchRole;
import io.github.tlaplus.hardening.common.Diagnostics;
import io.github.tlaplus.hardening.common.Key;
import io.github.tlaplus.hardening.common.Role;
import io.github.tlaplus.hardening.gen.InputKind;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Owns the on-disk layout and integrity checks for one FuzzTLA corpus.
 *
 * <p>A {@code CorpusDirectory} is a path handle, not an open operating-system resource. Use it in
 * one of these flows:
 *
 * <p><strong>Initialization</strong>
 *
 * <ol>
 *   <li>Call {@link #initialize(Path, String)} once to create the required layout and write the
 *       configuration.
 * </ol>
 *
 * <p><strong>Read-only access</strong>
 *
 * <ol>
 *   <li>Call {@link #openExisting(Path)} to check the fixed corpus layout.
 *   <li>Read {@link CorpusPath#CONFIG} through {@link #resolve(CorpusPath)} and perform the
 *       required read-only operation.
 * </ol>
 *
 * <p><strong>Export</strong>
 *
 * <ol>
 *   <li>Call {@link #openExisting(Path)} and, for a consistent snapshot, acquire {@link
 *       #acquireExclusiveLock()}.
 *   <li>Call {@link #storedEntries()} and decode each listed file with {@link
 *       CorpusEnvelopeCodec#decodeEnvelope(byte[])}.
 * </ol>
 *
 * <p><strong>Workflow run</strong>
 *
 * <ol>
 *   <li>Call {@link #openExisting(Path)}, read the configuration, and construct the corresponding
 *       generator.
 *   <li>Acquire {@link #acquireExclusiveLock()} and hold the returned {@link CorpusLock} for the
 *       remainder of the run.
 *   <li>Call {@link #isFresh()}; a run that continues a corpus that is not fresh calls {@link
 *       #markNotReproducible(Instant)}.
 *   <li>Only on request, after a power loss, call {@link #removeDamagedEntries(int)} to delete the
 *       entries that cannot be read back.
 *   <li>Call {@link #recoverAndValidate(CorpusEntryValidator)} to finish interrupted transitions,
 *       validate every entry, and obtain the initial {@link CorpusInventory}.
 *   <li>Call {@link #readRunStatistics()}, create the stage scratch directories, and run the
 *       stages while keeping the lock held for all corpus mutations.
 *   <li>Close the scratch handles and atomically call {@link
 *       #writeRunStatistics(CorpusRunStatistics)} before releasing the corpus lock.
 * </ol>
 *
 * <p>{@code openExisting} performs only the bounded layout check. It neither scans entries nor
 * changes the corpus. Recovery validates every stored payload, scans the complete corpus, and may
 * move entries; it therefore belongs inside the locked workflow run. Workflow statistics are a
 * separate aggregate and are never reconstructed from per-entry stage timestamps.
 *
 * <p>This class is the only entry point to the corpus. It serializes every mutation it performs,
 * and delegates to {@link CorpusLayout} for paths, layout checks, and file writes, {@link
 * CorpusLock} for locking, {@link CorpusEntries} for reading and validating entries, {@link
 * CorpusEntryStore} for admitting generated inputs, {@link StageTransition} for moving an entry
 * between stage directories, {@link TransitionRecovery} and {@link InventoryScan} for startup
 * recovery and inventory, and {@link DamagedEntrySweep} for deleting entries a power loss damaged.
 */
@ArchRole(Role.FACADE)
@Key
public final class CorpusDirectory {
    public static final String CRASH_REPORT_EXTENSION = CorpusLayout.CRASH_REPORT_EXTENSION;

    private final CorpusLayout layout;
    private final CorpusEntryStore store;
    private final StageTransition transitions;
    private final AggregationTransition aggregations;
    private CheckingPolicy checkingPolicy = CheckingPolicy.DEFAULT;

    private CorpusDirectory(Path root) {
        layout = new CorpusLayout(root);
        store = new CorpusEntryStore(layout);
        transitions = new StageTransition(layout, entries(CorpusEntryValidator.NONE));
        aggregations = new AggregationTransition(layout, entries(CorpusEntryValidator.NONE));
    }

    /**
     * Initializes the complete workflow layout, writing {@code configuration} as the corpus
     * configuration file. The corpus decides where that file lives and refuses to overwrite one
     * that already exists; its caller decides what the file says.
     */
    public static CorpusDirectory initialize(Path root, String configuration)
            throws IOException, CorpusException {
        Objects.requireNonNull(root, "root");
        Objects.requireNonNull(configuration, "configuration");
        var corpus = new CorpusDirectory(root);
        corpus.layout.initialize(root, configuration);
        return corpus;
    }

    /** Opens an initialized corpus and checks every required workflow path. */
    public static CorpusDirectory openExisting(Path root) throws CorpusException {
        Objects.requireNonNull(root, "root");
        var corpus = new CorpusDirectory(root);
        corpus.layout.requireInitialized(root);
        return corpus;
    }

    /** Reads cumulative workflow statistics, or returns zero statistics before the first save. */
    public synchronized CorpusRunStatistics readRunStatistics()
            throws IOException, CorpusException {
        var encoded =
                layout.readIfPresent(CorpusPath.WORKFLOW_STATISTICS, "workflow statistics path");
        if (encoded.isEmpty()) {
            return CorpusRunStatistics.empty();
        }
        try {
            return CorpusRunStatisticsCodec.decode(encoded.orElseThrow());
        } catch (CorpusFormatException exception) {
            throw new CorpusException(
                    "invalid workflow statistics file '"
                            + resolve(CorpusPath.WORKFLOW_STATISTICS)
                            + "': "
                            + Diagnostics.message(exception),
                    exception);
        }
    }

    /** Atomically replaces cumulative workflow statistics. The caller must hold the corpus lock. */
    public synchronized void writeRunStatistics(CorpusRunStatistics statistics)
            throws IOException {
        var encoded = CorpusRunStatisticsCodec.encode(
                Objects.requireNonNull(statistics, "statistics"));
        layout.replaceAtomically(
                resolve(CorpusPath.WORKFLOW_STATISTICS), "workflow-stats-", encoded);
    }

    /** Whether no run has left an entry or workflow statistics in this corpus (ADR 0026). */
    public synchronized boolean isFresh() throws IOException {
        return Files.notExists(resolve(CorpusPath.WORKFLOW_STATISTICS), NO_FOLLOW_LINKS) && !hasStoredInputs();
    }

    /** Appends {@code started} to {@link CorpusPath#NOT_REPRODUCIBLE}. The caller must hold the lock. */
    public synchronized void markNotReproducible(Instant started) throws IOException, CorpusException {
        var line = Objects.requireNonNull(started, "started") + "\n";
        layout.appendAtomically(CorpusPath.NOT_REPRODUCIBLE, "not-reproducible mark", line.getBytes(StandardCharsets.UTF_8));
    }

    /** Whether any stage directory contains an input; does not decode or recover entries. */
    public synchronized boolean hasStoredInputs() throws IOException {
        for (var path : CorpusPath.values()) {
            if (!path.storesEntries() || Files.notExists(resolve(path), NO_FOLLOW_LINKS)) {
                continue;
            }
            try (var entries = Files.list(resolve(path))) {
                if (entries.anyMatch(entry ->
                        entry.getFileName().toString().endsWith(CorpusLayout.ENTRY_EXTENSION))) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Lists the entry files of every entry directory, in layout order and by name within a
     * directory, without reading them. Crash reports are skipped, and a foreign file name is
     * rejected. Listing needs no lock; without one, the listing reflects whatever a concurrent run
     * has moved by the time each directory is read.
     */
    public synchronized List<StoredEntry> storedEntries() throws IOException, CorpusException {
        var result = new ArrayList<StoredEntry>();
        for (var location : CorpusPath.values()) {
            if (location.storesEntries()) {
                result.addAll(list(location));
            }
        }
        return result;
    }

    /**
     * Lists the entry files of one stage's result directory for one verdict, by name, without
     * reading them. The caller must hold the corpus lock for a listing that stays current.
     */
    public synchronized List<StoredEntry> resultEntries(CorpusStage stage, CorpusVerdict verdict)
            throws IOException, CorpusException {
        return list(Objects.requireNonNull(stage, "stage").result(verdict));
    }

    private List<StoredEntry> list(CorpusPath location) throws IOException, CorpusException {
        var directory = resolve(location);
        if (Files.notExists(directory, NO_FOLLOW_LINKS)) {
            return List.of();
        }
        var result = new ArrayList<StoredEntry>();
        var paths = entries(CorpusEntryValidator.NONE).entryPathsAndReports(
                directory, new HashSet<>(), location.relativePath().toString());
        for (var path : paths) {
            result.add(new StoredEntry(location, CorpusLayout.entryDigest(path), path));
        }
        return result;
    }

    /** Acquires the process-wide exclusive lock for this corpus. */
    public CorpusLock acquireExclusiveLock() throws IOException, CorpusException {
        return CorpusLock.acquire(resolve(CorpusPath.LOCK), resolve(CorpusPath.ROOT));
    }

    /** Creates the stage-owned transient storage for one locked workflow invocation. */
    public StageScratchSet createScratch() throws IOException, CorpusException {
        return StageScratchSet.create(this);
    }

    /**
     * Recovers durable transitions and returns a validated snapshot of the corpus under the
     * current policy, which is {@link CheckingPolicy#DEFAULT} until a run supplies its own.
     */
    public synchronized CorpusInventory recoverAndValidate(CorpusEntryValidator validator)
            throws IOException, CorpusException {
        return recoverAndValidate(validator, checkingPolicy);
    }

    /**
     * Recovers durable transitions and returns a validated snapshot of the corpus, reading entries
     * on every available processor; see {@link #recoverAndValidate(CorpusEntryValidator,
     * CheckingPolicy, int)}.
     */
    public synchronized CorpusInventory recoverAndValidate(
            CorpusEntryValidator validator, CheckingPolicy policy)
            throws IOException, CorpusException {
        return recoverAndValidate(validator, policy, Runtime.getRuntime().availableProcessors());
    }

    /**
     * Recovers durable transitions and returns a validated snapshot of the corpus. The validator
     * decides whether a stored payload is still usable by this build; it must be safe to call
     * concurrently, since up to {@code parallelism} entries are read and validated at a time. The
     * entries are still checked against each other in path order, so the outcome and the first
     * reported failure do not depend on {@code parallelism}. {@code policy} names the checker
     * branches the corpus runs and judges the aggregator results found here; it also governs every
     * fan-out and aggregation that follows on this handle.
     */
    public synchronized CorpusInventory recoverAndValidate(
            CorpusEntryValidator validator, CheckingPolicy policy, int parallelism)
            throws IOException, CorpusException {
        Objects.requireNonNull(validator, "validator");
        checkingPolicy = Objects.requireNonNull(policy, "policy");
        var validatedEntries = new CorpusEntries(layout, validator, store, parallelism);
        new TransitionRecovery(layout, validatedEntries, transitions, checkingPolicy.checkers()).recover();
        var aggregationRecovery =
                new AggregationRecovery(layout, validatedEntries, aggregations, checkingPolicy);
        return new InventoryScan(layout, validatedEntries, aggregationRecovery, checkingPolicy.checkers())
                .scan();
    }

    /**
     * Deletes every entry that is not a regular file, does not decode, or is not named by the
     * digest of its input, together with its copies and crash sidecars in every entry directory,
     * and returns the deleted files. Reads entries on up to {@code parallelism} threads. Run it
     * before {@link #recoverAndValidate}, which refuses such entries. The caller must hold the
     * corpus lock.
     */
    public synchronized List<DamagedEntry> removeDamagedEntries(int parallelism)
            throws IOException, CorpusException {
        return new DamagedEntrySweep(
                        layout,
                        new CorpusEntries(layout, CorpusEntryValidator.NONE, store, parallelism))
                .sweep();
    }

    /**
     * Reports whether the corpus holds {@code input} in any directory that stores entries, the
     * known-defect quarantine included, as {@link #store} would report a duplicate.
     */
    public synchronized boolean contains(byte[] input) throws IOException, CorpusException {
        return store.contains(input);
    }

    /** Stores an input of the given kind under its payload digest in {@code 00-inputs}. */
    public synchronized StoreResult store(InputKind kind, byte[] input)
            throws IOException, CorpusException {
        return store.store(kind, input, null);
    }

    /** Stores an input of the given kind and its admission-time PBT metadata. */
    public synchronized StoreResult store(
            InputKind kind, byte[] input, GenerationMetadata generation)
            throws IOException, CorpusException {
        return store.store(kind, input, Objects.requireNonNull(generation, "generation"));
    }

    /**
     * Stores a candidate that matched known-defect signatures in {@code 00-known-defects}, where no
     * stage processes it.
     */
    public synchronized StoreResult quarantine(
            InputKind kind, byte[] input, GenerationMetadata generation)
            throws IOException, CorpusException {
        return store.quarantine(kind, input, generation);
    }

    /**
     * Counts the quarantined entries by primary known-defect signature, so that a run continues
     * each per-signature cap where the previous run stopped.
     */
    public synchronized Map<String, Long> knownDefectSamples() throws IOException, CorpusException {
        return store.knownDefectSamples();
    }

    /** Preserves an input and stack trace for an unexpected generator failure. */
    synchronized Path recordGeneratorCrash(
            InputKind kind, byte[] input, Throwable failure)
            throws IOException, CorpusException {
        return store.recordGeneratorCrash(kind, input, failure);
    }

    /**
     * Tries to preserve a generator failure without replacing it when writing the artifact fails.
     * A recording failure is attached as suppressed to {@code failure} and returned for diagnostics.
     */
    public synchronized GeneratorCrashRecording preserveGeneratorCrash(
            InputKind kind, byte[] input, Throwable failure) {
        return store.preserveGeneratorCrash(kind, input, failure);
    }

    /** Returns the canonical input-stage path for the supplied payload. */
    public Path inputPath(byte[] input) {
        return store.inputPath(input);
    }

    /** Reads an entry owned by the input directory of the parser stage. */
    public synchronized CorpusInput readParserInput(Path path)
            throws IOException, CorpusException {
        return entries(CorpusEntryValidator.NONE)
                .readOwnedInput(path, CorpusStage.PARSER);
    }

    /** Reads an entry owned by one checker's input directory. */
    public synchronized CorpusInput readCheckerInput(Path path)
            throws IOException, CorpusException {
        return entries(CorpusEntryValidator.NONE)
                .readOwnedInput(path, checkerStageFor(path));
    }

    /** Records a parser result and atomically moves it to its result directory. */
    public synchronized Path completeParser(Path source, StageResult result)
            throws IOException, CorpusException {
        return transitions.complete(source, CorpusStage.PARSER, result);
    }

    /** Records a checker result and atomically moves it to its result directory. */
    public synchronized Path completeChecker(Path source, StageResult result)
            throws IOException, CorpusException {
        return transitions.complete(source, checkerStageFor(source), result);
    }

    /** Finds the non-crash checker pair named by a completion notification, when both are ready. */
    public synchronized Optional<AggregationInput> aggregationInput(Path candidate)
            throws IOException, CorpusException {
        return aggregations.find(candidate, checkingPolicy);
    }

    /** Merges a ready checker pair and records the aggregator's verdict. */
    public synchronized Path completeAggregation(AggregationInput input, StageResult result)
            throws IOException, CorpusException {
        return aggregations.complete(input, result);
    }

    /**
     * Records the quality gate's verdict on an entry of {@code 03aggregator-pass} and moves it to
     * the quality directory the verdict names.
     */
    public synchronized Path completeQuality(Path source, StageResult result)
            throws IOException, CorpusException {
        return transitions.complete(source, CorpusStage.QUALITY, result);
    }

    /** Copies one parser pass into every checker branch the corpus runs, then removes the source. */
    public synchronized void fanOutParserPass(Path source)
            throws IOException, CorpusException {
        transitions.fanOutParserPass(source, checkingPolicy.checkers());
    }

    /**
     * Returns the input directory of one checker stage, which is where the parser's fan-out places
     * a passed entry for that branch. This is the inverse of the ownership check that {@link
     * #completeChecker} applies, so a caller queues work under the same directory the corpus reads
     * it back from.
     */
    public Path checkerInputPath(CorpusStage stage) {
        Objects.requireNonNull(stage, "stage");
        if (!CorpusStage.checkerBranches().contains(stage)) {
            throw new IllegalArgumentException(stage + " is not a checker stage");
        }
        return resolve(stage.input());
    }

    /** Resolves a fixed corpus location. */
    public Path resolve(CorpusPath corpusPath) {
        return layout.resolve(Objects.requireNonNull(corpusPath, "corpusPath"));
    }

    private CorpusEntries entries(CorpusEntryValidator validator) {
        return new CorpusEntries(layout, validator, store, 1);
    }

    synchronized StageScratch createScratch(CorpusStage stage)
            throws IOException, CorpusException {
        var directory = resolve(stage.scratch());
        if (Files.exists(directory, NO_FOLLOW_LINKS)
                && !Files.isDirectory(directory, NO_FOLLOW_LINKS)) {
            throw new CorpusException(
                    stage.displayName() + " scratch path is not a directory: " + directory);
        }
        return StageScratch.create(directory);
    }

    private CorpusStage checkerStageFor(Path path) throws CorpusException {
        Objects.requireNonNull(path, "path");
        var parent = path.toAbsolutePath().normalize().getParent();
        for (var checker : CorpusStage.checkerBranches()) {
            if (resolve(checker.input()).equals(parent)) {
                return checker;
            }
        }
        throw new CorpusException("entry is not owned by a checker input stage: " + path);
    }
}
