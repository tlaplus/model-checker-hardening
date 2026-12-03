package io.github.tlaplus.hardening.config;

import io.github.tlaplus.hardening.common.ArchRole;
import io.github.tlaplus.hardening.common.Role;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;

/**
 * Executable, literal argument templates, companion files, scheduling and persistent cache root of
 * a generic tool.
 *
 * @param cacheDirectory the root of the per-slot directories that {@code {cache}} names; absent
 *     selects the user's cache directory
 */
@ArchRole(Role.CONFIG)
@SuppressWarnings("OptionalUsedAsFieldOrParameterType")
public record GenericCommand(Path executable, List<String> arguments, List<Path> files,
                             GenericParallelism parallelism, Optional<Path> cacheDirectory) {
    public GenericCommand {
        Objects.requireNonNull(executable, "executable");
        arguments = List.copyOf(arguments);
        files = List.copyOf(files);
        Objects.requireNonNull(parallelism, "parallelism");
        Objects.requireNonNull(cacheDirectory, "cacheDirectory");
    }

    /** A command whose {@code {cache}} directories live in the user's cache directory. */
    public GenericCommand(Path executable, List<String> arguments, List<Path> files, GenericParallelism parallelism) {
        this(executable, arguments, files, parallelism, Optional.empty());
    }

    /**
     * Maps the executable and the companion files, which {@code init} installs; the cache root is
     * not installed and stays as it is.
     */
    public GenericCommand mapPaths(UnaryOperator<Path> mapping) {
        return new GenericCommand(mapping.apply(executable), arguments,
                files.stream().map(mapping).toList(), parallelism, cacheDirectory);
    }

    /** Returns this command with {@code root} as the root of its cache directories. */
    public GenericCommand withCacheDirectory(Path root) {
        return new GenericCommand(executable, arguments, files, parallelism,
                Optional.of(Objects.requireNonNull(root, "root")));
    }

    /** Resolves every path relative to the directory of the configuration file. */
    GenericCommand relativeTo(Path directory) {
        UnaryOperator<Path> resolve = path -> directory.resolve(path).toAbsolutePath().normalize();
        var mapped = mapPaths(resolve);
        return new GenericCommand(mapped.executable, arguments, mapped.files, parallelism,
                cacheDirectory.map(resolve));
    }
}
