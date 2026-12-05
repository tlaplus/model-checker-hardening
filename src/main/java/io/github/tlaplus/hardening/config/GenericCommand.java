package io.github.tlaplus.hardening.config;

import io.github.tlaplus.hardening.common.ArchRole;
import io.github.tlaplus.hardening.common.Role;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;

/**
 * Executable, argument templates of its phases, companion files, scheduling and persistent cache
 * root of a generic tool.
 *
 * @param cacheDirectory the root of the per-slot directories that {@code {cache}} names; absent
 *     selects the user's cache directory
 */
@ArchRole(Role.CONFIG)
@SuppressWarnings("OptionalUsedAsFieldOrParameterType")
public record GenericCommand(Path executable, GenericPhases phases, List<Path> files,
                             GenericParallelism parallelism, Optional<Path> cacheDirectory) {
    public GenericCommand {
        Objects.requireNonNull(executable, "executable");
        Objects.requireNonNull(phases, "phases");
        files = List.copyOf(files);
        Objects.requireNonNull(parallelism, "parallelism");
        Objects.requireNonNull(cacheDirectory, "cacheDirectory");
    }

    /**
     * A one-phase command whose {@code {cache}} directories live in the user's cache directory.
     */
    public GenericCommand(Path executable, List<String> arguments, List<Path> files, GenericParallelism parallelism) {
        this(executable, new GenericPhases(arguments), files, parallelism, Optional.empty());
    }

    /** The arguments of the run phase. */
    public List<String> arguments() {
        return phases.run();
    }

    /**
     * Maps the executable and the companion files, which {@code init} installs; the cache root is
     * not installed and stays as it is.
     */
    public GenericCommand mapPaths(UnaryOperator<Path> mapping) {
        return new GenericCommand(mapping.apply(executable), phases,
                files.stream().map(mapping).toList(), parallelism, cacheDirectory);
    }

    /** Returns this command with {@code replacement} as its executable. */
    public GenericCommand withExecutable(Path replacement) {
        return new GenericCommand(replacement, phases, files, parallelism, cacheDirectory);
    }

    /** Returns this command with {@code root} as the root of its cache directories. */
    public GenericCommand withCacheDirectory(Path root) {
        return new GenericCommand(executable, phases, files, parallelism,
                Optional.of(Objects.requireNonNull(root, "root")));
    }

    /** Resolves every path relative to the directory of the configuration file. */
    GenericCommand relativeTo(Path directory) {
        UnaryOperator<Path> resolve = path -> directory.resolve(path).toAbsolutePath().normalize();
        var mapped = mapPaths(resolve);
        return new GenericCommand(mapped.executable, phases, mapped.files, parallelism,
                cacheDirectory.map(resolve));
    }
}
