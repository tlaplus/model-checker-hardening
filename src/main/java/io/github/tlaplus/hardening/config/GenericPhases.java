package io.github.tlaplus.hardening.config;

import io.github.tlaplus.hardening.common.ArchRole;
import io.github.tlaplus.hardening.common.Preconditions;
import io.github.tlaplus.hardening.common.Role;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * The argument templates of a generic tool's two phases (ADR 0033, revision of 2026-12-04). An
 * optional prepare phase runs first and concurrently across the stage's invocations, such as a
 * build; the run phase checks the model, and at most {@code runWorkers} run phases execute at once,
 * such as on one GPU.
 *
 * @param prepare the arguments of the prepare phase; empty when the tool has none
 * @param run the arguments of the run phase, the {@code arguments} key
 * @param runWorkers the most run phases that execute at once; absent leaves them unlimited
 */
@ArchRole(Role.CONFIG)
@SuppressWarnings("OptionalUsedAsFieldOrParameterType")
public record GenericPhases(List<String> prepare, List<String> run, Optional<Integer> runWorkers) {
    public GenericPhases {
        prepare = List.copyOf(prepare);
        run = List.copyOf(run);
        Objects.requireNonNull(runWorkers, "runWorkers");
        runWorkers.ifPresent(limit -> Preconditions.require(limit >= 1, "generic.run_workers must be at least 1"));
        check("generic.prepare", prepare);
        check("generic.arguments", run);
        // A stage passes one rendering of the module: TLA+ source or Apalache's JSON IR.
        Preconditions.require(!(names(prepare, run, GenericPlaceholder.MODULE) && names(prepare, run, GenericPlaceholder.IR)),
                "generic.prepare and generic.arguments: name the module as {module} or as {ir}, not both");
    }

    /** A tool with one phase and no limit on concurrent runs. */
    public GenericPhases(List<String> run) {
        this(List.of(), run, Optional.empty());
    }

    /** Reports whether an argument of either phase names {@code placeholder}. */
    public boolean names(GenericPlaceholder placeholder) {
        return names(prepare, run, placeholder);
    }

    private static boolean names(List<String> prepare, List<String> run, GenericPlaceholder placeholder) {
        return Stream.concat(prepare.stream(), run.stream()).anyMatch(argument -> argument.contains(placeholder.token()));
    }

    private static void check(String key, List<String> arguments) {
        for (var argument : arguments) {
            var unknown = GenericPlaceholder.unknownNames(argument);
            Preconditions.require(unknown.isEmpty(),
                    key + ": unknown placeholder {" + String.join("}, {", unknown) + "} in '" + argument + "'");
        }
    }
}
