package io.github.tlaplus.hardening.workflow.generic;

import io.github.tlaplus.hardening.workflow.library.LibrarySources;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/**
 * The TLA+ modules of the operator library's classpath, which a generated module instantiates
 * through an instance- or diff-linked operator. The parser and TLC resolve them from their class
 * path; a generic checker resolves modules only beside the generated module, so each invocation gets
 * a copy. The classpath is snapshotted once per stage, on first use, and the snapshot is copied.
 */
public final class GenericLibraryModules {
    private static final GenericLibraryModules NONE = new GenericLibraryModules(List.of(), Path.of(""));

    private final List<Path> classpath;
    private final Path distribution;
    /** The snapshot's modules, once taken; guarded by {@code this}. */
    private List<Path> modules;

    private GenericLibraryModules(List<Path> classpath, Path distribution) {
        this.classpath = List.copyOf(classpath);
        this.distribution = Objects.requireNonNull(distribution, "distribution");
    }

    /** No library modules, for a corpus whose generated modules name none. */
    public static GenericLibraryModules none() {
        return NONE;
    }

    /**
     * The modules of {@code classpath}, except those named like a standard module of {@code
     * distribution}, which the tool provides or FuzzTLA bundles.
     */
    public static GenericLibraryModules of(List<Path> classpath, Path distribution) {
        return classpath.isEmpty() ? NONE : new GenericLibraryModules(classpath, distribution);
    }

    /**
     * Copies every module into {@code directory}, except one of the same name already there. The
     * first call snapshots the classpath into a fresh directory under {@code scratchDirectory}.
     */
    void copyInto(Path directory, Path scratchDirectory) throws IOException {
        for (var module : modules(scratchDirectory)) {
            var target = directory.resolve(module.getFileName().toString());
            if (!Files.exists(target)) {
                Files.copy(module, target);
            }
        }
    }

    private synchronized List<Path> modules(Path scratchDirectory) throws IOException {
        if (modules == null) {
            if (classpath.isEmpty()) {
                modules = List.of();
            } else {
                Files.createDirectories(scratchDirectory);
                var snapshot = Files.createTempDirectory(scratchDirectory, "library-");
                LibrarySources.snapshot(classpath, snapshot, distribution);
                try (var files = Files.list(snapshot)) {
                    modules = files.sorted().toList();
                }
            }
        }
        return modules;
    }
}
