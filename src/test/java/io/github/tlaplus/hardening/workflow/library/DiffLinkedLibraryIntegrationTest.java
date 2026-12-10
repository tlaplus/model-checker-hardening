package io.github.tlaplus.hardening.workflow.library;

import io.github.tlaplus.hardening.config.CheckerStageConfig;
import io.github.tlaplus.hardening.config.FuzzTlaConfig;
import io.github.tlaplus.hardening.config.OperatorLibraryConfig;
import io.github.tlaplus.hardening.config.SeedConfig;
import io.github.tlaplus.hardening.config.TomlConfig;
import io.github.tlaplus.hardening.corpus.CorpusStage;
import io.github.tlaplus.hardening.gen.library.LibraryLinkage;
import io.github.tlaplus.hardening.gen.library.ModuleLink;
import io.github.tlaplus.hardening.workflow.spec.FuzzInputModule;
import io.github.tlaplus.hardening.workflow.tlc.TlcCheckerBackend;
import io.github.tlaplus.hardening.workflow.tlc.TlcSettings;
import io.github.tlaplus.hardening.workflow.worker.StageOutcome;
import io.github.tlaplus.hardening.workflow.worker.ToolInput;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Keeps the shipped diff-linked libraries valid (ADR 0015, ADR 0035 §5): each prepares, and TLC
 * finds both definitions of every operator equal on the domains of its pairwise self-test.
 */
class DiffLinkedLibraryIntegrationTest {
    /**
     * A shipped diff-linked library.
     *
     * @param pairs its pairwise self-test, whose assumptions compare the two modules
     * @param tlcModule the module the parser and TLC evaluate
     * @param polymorphic the operators whose signatures have type variables; every other one is
     *     monomorphic
     */
    record Shipped(String name, Path library, Path pairs, String tlcModule, Set<String> polymorphic) {
        @Override
        public String toString() {
            return name;
        }
    }

    static Stream<Shipped> libraries() {
        return Stream.of(
                new Shipped("recursion", Path.of("libraries/recursion.toml"),
                        Path.of("src/test/resources/recursion/RecursionPairs.tla"), "RecursionTLC",
                        Set.of("SetCount", "SetUnionAll", "SetPowerset", "SetPowersetFun", "SeqReverse",
                                "SeqReverseFun", "SeqToSet", "SeqFlatten", "SeqCountOf", "SeqEvenLength",
                                "FunSumValues", "FunIncrementAll", "FunIncrementAllFun", "TransitiveClosure",
                                "TransitiveClosureFun", "Reachable")),
                new Shipped("bags", Path.of("libraries/bags.toml"),
                        Path.of("src/test/resources/bags/BagsPairs.tla"), "BagsTLC",
                        Set.of("SetOfBag", "BagOfSet", "InBag", "CopiesOf", "BagSum", "BagMinus", "BagUnionAll",
                                "IsSubBag", "BagSize")));
    }

    @ParameterizedTest
    @MethodSource("libraries")
    void everyOperatorIsDiffLinkedAndPassesPreparation(Shipped shipped) throws Exception {
        var libraries = TomlConfig.readLibrary(shipped.library());
        var library = LibraryPreparation.prepare(FuzzTlaConfig.defaults().withLibraries(libraries))
                .generator().library();
        assertEquals(libraries.operators().size(), library.exports().size());
        for (var export : library.exports()) {
            assertEquals(new ModuleLink(LibraryLinkage.DIFF, shipped.tlcModule()), export.link(), export.id().toString());
            // Snowcat generalizes a parameter that only LET definitions constrain
            // (apalache-typechecker-001), so a missing @type would let the generator pass any
            // value to an integer operator.
            assertEquals(shipped.polymorphic().contains(export.id().operator()), !export.signature().isMono(),
                    export.id() + ": " + export.signature());
        }
    }

    @ParameterizedTest
    @MethodSource("libraries")
    void theSelfTestCoversEveryOperator(Shipped shipped) throws Exception {
        var pairs = Files.readString(shipped.pairs());
        for (var id : TomlConfig.readLibrary(shipped.library()).operators()) {
            assertTrue(pairs.contains("T!" + id.operator() + "(") && pairs.contains("A!" + id.operator() + "("),
                    id + " is missing from " + shipped.pairs());
        }
    }

    @ParameterizedTest
    @MethodSource("libraries")
    void tlcFindsBothDefinitionsOfEveryOperatorEqual(Shipped shipped, @TempDir Path directory) throws Exception {
        OperatorLibraryConfig libraries = TomlConfig.readLibrary(shipped.library());
        // The TLC worker checks FuzzInput.tla against Spec and Inv; the assumptions are the test.
        var text = Files.readString(shipped.pairs())
                .replaceFirst("MODULE \\w+", "MODULE " + FuzzInputModule.MODULE_NAME);
        // TLC overflows while evaluating all assumptions as one conjunction on CI-sized stacks.
        // Each assertion is independent, so check it in isolation and report its operator on error.
        var assertions = text.lines().filter(line -> line.startsWith("ASSUME ")).toList();
        var backend = new TlcCheckerBackend(CorpusStage.TLC, new TlcSettings(new CheckerStageConfig(10, 120, 1024, 1), SeedConfig.derive(0)), 1, directory,
                libraries.classpath().stream().map(Path::toAbsolutePath).toList());
        try (var worker = backend.startWorker()) {
            for (var assertion : assertions) {
                var isolated = text.lines()
                        .map(line -> line.startsWith("ASSUME ") && !line.equals(assertion)
                                ? "\\* omitted for isolated pairwise check"
                                : line)
                        .collect(Collectors.joining("\n"));
                var result = worker.check(new ToolInput(isolated, 0));
                assertEquals(StageOutcome.PASS, result.outcome(), assertion + "\n" + result.diagnostic());
            }
        }
    }
}
