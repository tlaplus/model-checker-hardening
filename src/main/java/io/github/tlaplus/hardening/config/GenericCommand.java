package io.github.tlaplus.hardening.config;

import io.github.tlaplus.hardening.common.ArchRole;
import io.github.tlaplus.hardening.common.Role;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.function.UnaryOperator;

/** Executable, literal argument templates, companion files and scheduling of a generic tool. */
@ArchRole(Role.CONFIG)
public record GenericCommand(Path executable, List<String> arguments, List<Path> files,
                             GenericParallelism parallelism) {
    public GenericCommand {
        Objects.requireNonNull(executable, "executable");
        arguments = List.copyOf(arguments);
        files = List.copyOf(files);
        Objects.requireNonNull(parallelism, "parallelism");
    }

    public GenericCommand mapPaths(UnaryOperator<Path> mapping) {
        return new GenericCommand(mapping.apply(executable), arguments,
                files.stream().map(mapping).toList(), parallelism);
    }
}
