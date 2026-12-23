package io.github.tlaplus.hardening.workflow;

import io.github.tlaplus.hardening.config.FuzzTlaConfig;
import io.github.tlaplus.hardening.config.ToolJar;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.jar.JarFile;

/**
 * The tool JARs a corpus runs (ADR 0025 §3): those of its {@code [tools]} table, or the ones staged
 * with FuzzTLA for a tool the table leaves out.
 */
public final class CorpusTools {
    private static final String REVISION_ATTRIBUTE = "X-Git-Revision";

    private CorpusTools() {}

    /**
     * Refuses a configured JAR that does not exist, and a generic checker whose executable is not an
     * executable file, before any worker starts.
     */
    public static void require(FuzzTlaConfig config) throws WorkflowException {
        for (var tool : ToolJar.values()) {
            var jar = config.tools().jar(tool);
            if (jar.isPresent() && !Files.isRegularFile(jar.get())) {
                throw new WorkflowException("tools." + tool.configKey() + " does not exist: " + jar.get());
            }
        }
        var generic = config.tools().generic();
        if (generic.isPresent()) {
            for (var file : generic.get().command().files()) {
                if (!Files.isRegularFile(file)) throw new WorkflowException("generic.files is not a regular file: " + file);
            }
            var executable = generic.get().executable();
            if (!Files.isRegularFile(executable) || !Files.isExecutable(executable)) {
                throw new WorkflowException("generic.executable is not an executable file: " + executable);
            }
        }
    }

    /** Returns the Apalache JAR that checks and types libraries and rules. */
    public static Path apalache(FuzzTlaConfig config) throws WorkflowException {
        return jar(config, ToolJar.APALACHE);
    }

    private static Path jar(FuzzTlaConfig config, ToolJar tool) throws WorkflowException {
        var configured = Objects.requireNonNull(config, "config").tools().jar(tool);
        return configured.isPresent() ? configured.get() : StagedTools.locate(tool);
    }

    /** Returns the git revision of the TLC that checks the corpus, from the manifest of its JAR. */
    public static String tlcRevision(FuzzTlaConfig config) throws WorkflowException {
        var jar = jar(config, ToolJar.TLA2TOOLS);
        try (var file = new JarFile(jar.toFile())) {
            var manifest = file.getManifest();
            var revision = manifest == null ? null : manifest.getMainAttributes().getValue(REVISION_ATTRIBUTE);
            if (revision == null || revision.isBlank()) {
                throw new WorkflowException("the manifest of " + jar + " names no " + REVISION_ATTRIBUTE);
            }
            return revision;
        } catch (IOException exception) {
            throw new WorkflowException("cannot read the revision of TLC from " + jar, exception);
        }
    }

    /**
     * Returns what goes in front of the class path of the workers that read TLA+ source, the parser
     * and TLC: the library classpath they resolve linked modules and TLC overrides from, as before,
     * then the corpus's {@code tla2tools} JAR, so its TLC wins over FuzzTLA's own copy.
     */
    public static List<Path> sourceCheckerClasspath(FuzzTlaConfig config) {
        var classpath = new ArrayList<>(Objects.requireNonNull(config, "config").libraries().sourceCheckerClasspath());
        config.tools().jar(ToolJar.TLA2TOOLS).ifPresent(classpath::add);
        return List.copyOf(classpath);
    }
}
