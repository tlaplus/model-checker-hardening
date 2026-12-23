package io.github.tlaplus.hardening.workflow.worker;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Finds and copies the packaged standard modules that generated specifications extend. */
public final class StandardModuleResources {
    /** Where SANY looks for the modules bundled with a TLA+ distribution. */
    public static final String PREFIX = "tla2sany/StandardModules/";

    /** The bundled standard modules a rendered specification may extend. */
    public static final List<String> BUNDLED = List.of("Integers.tla", "Apalache.tla", "Variants.tla");

    /**
     * The bundled modules a generated module extends and a TLC-compatible tool may lack: Manyan
     * resolves neither (ADR 0033, probe P1). Integers is left to the tool.
     */
    public static final List<String> APALACHE_MODULES = List.of("Apalache.tla", "Variants.tla");

    private StandardModuleResources() {}

    /** Copies {@link #APALACHE_MODULES} into {@code directory}, for a tool that has only TLC's modules. */
    public static void copyApalacheModules(Path directory) throws IOException {
        for (var name : APALACHE_MODULES) {
            try (var resource = StandardModuleResources.class.getClassLoader().getResourceAsStream(PREFIX + name)) {
                if (resource == null) {
                    throw new IOException("missing standard module: " + PREFIX + name);
                }
                Files.copy(resource, directory.resolve(name));
            }
        }
    }

    public static void require(Class<?> owner, String... names) throws IOException {
        for (var name : names) {
            var resource = PREFIX + name;
            if (owner.getClassLoader().getResource(resource) == null) {
                throw new IOException("missing standard module: " + resource);
            }
        }
    }

    /** Requires every module of {@link #BUNDLED} on the class path of {@code owner}. */
    public static void requireBundled(Class<?> owner) throws IOException {
        require(owner, BUNDLED.toArray(String[]::new));
    }
}
