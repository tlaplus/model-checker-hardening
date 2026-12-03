package io.github.tlaplus.hardening.config;

import io.github.tlaplus.hardening.common.ArchRole;
import io.github.tlaplus.hardening.common.Preconditions;
import io.github.tlaplus.hardening.common.Role;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.function.UnaryOperator;

/**
 * The {@code [generic]} table (ADR 0033 §1): a model checker that claims compatibility with TLC or
 * Apalache, run as a native process for each input.
 *
 * @param name the tool's name in progress output, diagnostics and reports
 * @param compatibility the reference checker whose conventions the tool follows
 * @param command the executable, companion files, argument templates and scheduling
 * @param configLines literal lines appended to each generated tool configuration
 * @param capabilities what the tool supports of the reference checker's conventions
 */
@ArchRole(Role.CONFIG)
public record GenericCheckerConfig(
        String name, GenericCompatibility compatibility, GenericCommand command,
        GenericCapabilities capabilities, List<String> configLines) {
    /** The table a configuration without a generic checker shows, commented out: Manyan, against TLC. */
    static final GenericCheckerConfig EXAMPLE = new GenericCheckerConfig(
            "Manyan", GenericCompatibility.TLC, ToolsConfig.DIRECTORY.resolve("manyan-928f503ae8be"),
            List.of("-workers", "1", "-deadlock", "-config", GenericPlaceholder.CONFIG.token(),
                    GenericPlaceholder.MODULE.token()), GenericCapabilities.FULL);

    public GenericCheckerConfig {
        Preconditions.require(!Objects.requireNonNull(name, "name").isBlank(), "generic.name must not be blank");
        Objects.requireNonNull(compatibility, "compatibility");
        Objects.requireNonNull(command, "command");
        Objects.requireNonNull(capabilities, "capabilities");
        configLines = List.copyOf(configLines);
        for (var line : configLines) {
            Preconditions.require(!line.isBlank() && !line.contains("\n") && !line.contains("\r"),
                    "generic.config_lines requires nonblank single lines");
        }
        var arguments = command.arguments();
        for (var argument : arguments) {
            var unknown = GenericPlaceholder.unknownNames(argument);
            Preconditions.require(unknown.isEmpty(),
                    "generic.arguments: unknown placeholder {" + String.join("}, {", unknown) + "} in '" + argument + "'");
        }
        // A stage passes one rendering of the module: TLA+ source or Apalache's JSON IR.
        Preconditions.require(!(names(arguments, GenericPlaceholder.MODULE) && names(arguments, GenericPlaceholder.IR)),
                "generic.arguments: name the module as {module} or as {ir}, not both");
    }

    /** A checker with the reference checker's capabilities. */
    public GenericCheckerConfig(
            String name, GenericCompatibility compatibility, Path executable, List<String> arguments) {
        this(name, compatibility, executable, arguments, GenericCapabilities.FULL);
    }

    public GenericCheckerConfig(String name, GenericCompatibility compatibility, Path executable,
                                List<String> arguments, GenericCapabilities capabilities) {
        this(name, compatibility, new GenericCommand(executable, arguments, List.of(), GenericParallelism.PROCESSES),
                capabilities, List.of());
    }

    public Path executable() { return command.executable(); }
    public List<String> arguments() { return command.arguments(); }

    public GenericCheckerConfig mapPaths(UnaryOperator<Path> mapping) {
        return new GenericCheckerConfig(name, compatibility, command.mapPaths(mapping), capabilities, configLines);
    }

    /** Reports whether an argument names {@code placeholder}. */
    public boolean names(GenericPlaceholder placeholder) {
        return names(arguments(), placeholder);
    }

    private static boolean names(List<String> arguments, GenericPlaceholder placeholder) {
        return arguments.stream().anyMatch(argument -> argument.contains(placeholder.token()));
    }

    /** Returns this checker with {@code replacement} as its executable. */
    public GenericCheckerConfig withExecutable(Path replacement) {
        return new GenericCheckerConfig(name, compatibility, new GenericCommand(replacement, arguments(),
                command.files(), command.parallelism(), command.cacheDirectory()), capabilities, configLines);
    }

    /** Returns this checker with {@code root} as the root of its {@code {cache}} directories. */
    public GenericCheckerConfig withCacheDirectory(Path root) {
        return new GenericCheckerConfig(name, compatibility, command.withCacheDirectory(root), capabilities, configLines);
    }

    /** Resolves the executable, companion files and cache root relative to the configuration file's directory. */
    GenericCheckerConfig relativeTo(Path directory) {
        return new GenericCheckerConfig(name, compatibility, command.relativeTo(directory), capabilities, configLines);
    }
}
