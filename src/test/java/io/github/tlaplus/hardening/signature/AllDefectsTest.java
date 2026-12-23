package io.github.tlaplus.hardening.signature;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import at.forsyte.apalache.tla.lir.TlaEx;
import at.forsyte.apalache.tla.lir.TlaType1;
import at.forsyte.apalache.tla.lir.VariantT1;
import io.github.tlaplus.hardening.gen.library.OperatorId;
import io.github.tlaplus.hardening.gen.library.OperatorLibrary;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.apalache_mc.tla.jir.ExpressionPair;
import org.apalache_mc.tla.jir.NamedExpression;
import org.apalache_mc.tla.jir.NamedType;
import org.apalache_mc.tla.jir.TlaTypedScopeUncheckedBuilder;
import org.apalache_mc.tla.jir.TlaTypes;
import org.junit.jupiter.api.Test;
import org.tomlj.Toml;

/** Checks the recall-first database {@code signatures/all-defects.toml}. */
class AllDefectsTest {
    private static final Path DATABASE = KnownDefectDatabase.ALL;

    /** Documents that no signature can express; the database header gives the reasons. */
    private static final Set<String> UNCOVERED = Set.of(
            "conformance/constant-false-invariant.md",
            "conformance/constant-property-tlc-rejects.md",
            "conformance/empty-function-set.md",
            "conformance/label-inside-except.md",
            "conformance/lazy-function-constructor.md",
            "conformance/let-operand-grouping.md",
            "conformance/liveness-tableau-node-limit.md",
            "conformance/order-sensitive-set-fold.md",
            "conformance/tlc-periodic-liveness-check.md",
            "conformance/vacuous-initial-predicate.md",
            "findings/SANY/sany-002.md",
            "findings/apalache-bmc/apalache-bmc-002.md",
            "findings/apalache-bmc/apalache-bmc-011.md",
            "findings/apalache-bmc/apalache-bmc-013.md",
            "findings/apalache-bmc/apalache-bmc-017.md",
            "findings/apalache-bmc/apalache-bmc-018.md",
            "findings/apalache-bmc/apalache-bmc-021.md",
            "findings/apalache-bmc/apalache-bmc-025.md",
            "findings/apalache-builder/apalache-builder-001.md",
            "findings/apalache-json/apalache-json-001.md",
            "findings/apalache-json/apalache-json-002.md",
            "findings/apalache-json/apalache-json-003.md",
            "findings/apalache-printer/apalache-printer-001.md",
            "findings/apalache-printer/apalache-printer-002.md",
            "findings/apalache-printer/apalache-printer-003.md",
            "findings/apalache-printer/apalache-printer-004.md",
            "findings/apalache-printer/apalache-printer-005.md",
            "findings/apalache-printer/apalache-printer-006.md",
            "findings/apalache-printer/apalache-printer-007.md",
            "findings/apalache-printer/apalache-printer-008.md",
            "findings/apalache-printer/apalache-printer-010.md",
            "findings/apalache-printer/apalache-printer-011.md",
            "findings/apalache-typechecker/apalache-typechecker-001.md",
            "findings/everystate/everystate-001.md",
            "findings/everystate/everystate-002.md",
            "findings/everystate/everystate-003.md",
            "findings/everystate/everystate-004.md",
            "findings/everystate/everystate-005.md",
            "findings/everystate/everystate-006.md",
            "findings/everystate/everystate-007.md",
            "findings/everystate/everystate-008.md",
            "findings/everystate/everystate-009.md",
            "findings/everystate/everystate-010.md",
            "findings/everystate/everystate-011.md",
            "findings/everystate/everystate-012.md",
            "findings/everystate/everystate-013.md",
            "findings/everystate/everystate-015.md",
            "findings/everystate/everystate-016.md",
            "findings/everystate/everystate-017.md",
            "findings/everystate/everystate-018.md",
            "findings/everystate/everystate-019.md",
            "findings/irontla/irontla-001.md",
            "findings/irontla/irontla-002.md",
            "findings/irontla/irontla-003.md",
            "findings/irontla/irontla-004.md",
            "findings/irontla/irontla-005.md",
            "findings/irontla/irontla-006.md",
            "findings/irontla/irontla-007.md",
            "findings/irontla/irontla-009.md",
            "findings/irontla/irontla-010.md",
            "findings/irontla/irontla-011.md",
            "findings/irontla/irontla-012.md",
            "findings/irontla/irontla-013.md",
            "findings/irontla/irontla-014.md",
            "findings/irontla/irontla-015.md",
            "findings/irontla/irontla-016.md",
            "findings/irontla/irontla-017.md",
            "findings/irontla/irontla-018.md",
            "findings/irontla/irontla-019.md",
            "findings/irontla/irontla-020.md",
            "findings/irontla/irontla-021.md",
            "findings/irontla/irontla-022.md",
            "findings/irontla/irontla-023.md",
            "findings/irontla/irontla-025.md",
            "findings/irontla/irontla-026.md",
            "findings/irontla/irontla-027.md",
            "findings/irontla/irontla-028.md",
            "findings/irontla/irontla-029.md",
            "findings/irontla/irontla-030.md",
            "findings/irontla/irontla-031.md",
            "findings/irontla/irontla-033.md",
            "findings/irontla/irontla-034.md",
            "findings/irontla/irontla-037.md",
            "findings/irontla/irontla-038.md",
            "findings/irontla/irontla-039.md",
            "findings/irontla/irontla-040.md",
            "findings/irontla/irontla-041.md",
            "findings/irontla/irontla-042.md",
            "findings/irontla/irontla-043.md",
            "findings/irontla/irontla-044.md",
            "findings/irontla/irontla-045.md",
            "findings/irontla/irontla-046.md",
            "findings/manyan/manyan-001.md",
            "findings/manyan/manyan-002.md",
            "findings/manyan/manyan-003.md",
            "findings/manyan/manyan-004.md",
            "findings/manyan/manyan-005.md",
            "findings/manyan/manyan-006.md",
            "findings/manyan/manyan-007.md",
            "findings/manyan/manyan-008.md",
            "findings/manyan/manyan-009.md",
            "findings/manyan/manyan-010.md",
            "findings/manyan/manyan-011.md",
            "findings/manyan/manyan-012.md",
            "findings/manyan/manyan-013.md",
            "findings/manyan/manyan-014.md",
            "findings/manyan/manyan-015.md",
            "findings/manyan/manyan-016.md",
            "findings/manyan/manyan-017.md",
            "findings/manyan/manyan-018.md",
            "findings/manyan/manyan-019.md",
            "findings/manyan/manyan-020.md",
            "findings/manyan/manyan-021.md",
            "findings/manyan/manyan-022.md",
            "findings/manyan/manyan-023.md",
            "findings/manyan/manyan-024.md",
            "findings/manyan/manyan-025.md",
            "findings/manyan/manyan-026.md",
            "findings/manyan/manyan-027.md",
            "findings/manyan/manyan-028.md",
            "findings/manyan/manyan-029.md",
            "findings/manyan/manyan-030.md",
            "findings/manyan/manyan-031.md",
            "findings/manyan/manyan-032.md",
            "findings/manyan/manyan-034.md",
            "findings/manyan/manyan-036.md",
            "findings/manyan/manyan-037.md",
            "findings/manyan/manyan-038.md",
            "findings/manyan/manyan-039.md",
            "findings/manyan/manyan-040.md",
            "findings/manyan/manyan-041.md",
            "findings/manyan/manyan-042.md",
            "findings/manyan/manyan-043.md",
            "findings/manyan/manyan-044.md",
            "findings/TLC/tlc-013.md",
            "findings/TLC/tlc-018.md",
            "findings/TLC/tlc-019.md",
            "findings/TLC/tlc-020.md",
            "findings/TLC/tlc-022.md",
            "findings/TLC/tlc-024.md",
            "findings/TLC/tlc-026.md",
            "findings/TLC/tlc-027.md",
            "findings/TLC/tlc-028.md",
            "findings/TLC/tlc-029.md",
            "findings/TLC/tlc-030.md",
            "findings/tlc-performance/tlc-performance-001.md",
            "findings/tlc-performance/tlc-performance-002.md",
            "findings/tlc-performance/tlc-performance-003.md",
            "findings/tla-rs/tla-rs-001.md",
            "findings/tla-rs/tla-rs-002.md",
            "findings/tla-rs/tla-rs-004.md",
            "findings/tla-rs/tla-rs-005.md",
            "findings/tla-rs/tla-rs-006.md",
            "findings/tla-rs/tla-rs-007.md",
            "findings/tla-rs/tla-rs-008.md",
            "findings/tla-rs/tla-rs-009.md",
            "findings/tla-rs/tla-rs-010.md",
            "findings/tla-rs/tla-rs-011.md",
            "findings/tla-rs/tla-rs-012.md",
            "findings/tla-rs/tla-rs-013.md",
            "findings/tla-rs/tla-rs-014.md",
            "findings/tla-rs/tla-rs-015.md",
            "findings/tla-rs/tla-rs-016.md",
            "findings/tla-rs/tla-rs-017.md",
            "findings/tla-rs/tla-rs-018.md",
            "findings/tla-rs/tla-rs-019.md",
            "findings/tla-rs/tla-rs-020.md",
            "findings/tla-rs/tla-rs-021.md",
            "findings/tla-rs/tla-rs-022.md",
            "findings/tla-rs/tla-rs-023.md",
            "findings/tla-rs/tla-rs-024.md",
            "findings/tla-rs/tla-rs-025.md",
            "findings/tlx/tlx-001.md",
            "findings/tlx/tlx-002.md",
            "findings/tlx/tlx-003.md",
            "findings/tlx/tlx-004.md",
            "findings/tlx/tlx-005.md",
            "findings/tlx/tlx-006.md",
            "findings/tlx/tlx-007.md",
            "findings/tlx/tlx-008.md",
            "findings/tlx/tlx-009.md",
            "findings/tlx/tlx-010.md",
            "findings/tlx/tlx-011.md",
            "findings/tlx/tlx-012.md",
            "findings/tlx/tlx-013.md",
            "findings/tlx/tlx-014.md",
            "findings/tlx/tlx-015.md",
            "findings/tlx/tlx-016.md",
            "findings/tlx/tlx-017.md",
            "findings/tlx/tlx-018.md",
            "findings/tlx/tlx-019.md",
            "findings/tlx/tlx-020.md",
            "findings/tlx/tlx-021.md",
            "findings/tlx/tlx-022.md",
            "findings/tlx/tlx-023.md",
            "findings/tlx/tlx-024.md",
            "findings/tlx/tlx-025.md",
            "findings/tlx/tlx-027.md",
            "findings/tlx/tlx-028.md",
            "findings/tlx/tlx-029.md",
            "findings/tlx/tlx-031.md",
            "findings/tlx/tlx-032.md",
            "findings/tlx/tlx-033.md",
            "findings/ttla/ttla-001.md",
            "findings/ttla/ttla-002.md",
            "findings/ttla/ttla-003.md",
            "findings/ttla/ttla-004.md",
            "findings/ttla/ttla-005.md",
            "findings/ttla/ttla-006.md",
            "findings/ttla/ttla-008.md",
            "findings/ttla/ttla-009.md",
            "findings/ttla/ttla-010.md",
            "findings/ttla/ttla-011.md",
            "findings/ttla/ttla-012.md",
            "findings/ttla/ttla-013.md",
            "findings/ttla/ttla-014.md",
            "findings/ttla/ttla-015.md",
            "findings/ttla/ttla-016.md",
            "findings/ttla/ttla-017.md",
            "findings/ttla/ttla-018.md",
            "findings/ttla/ttla-019.md",
            "findings/ttla/ttla-020.md",
            "findings/ttla/ttla-023.md",
            "findings/ttla/ttla-024.md",
            "findings/ttla/ttla-036.md",
            "findings/ttla/ttla-035.md",
            "findings/ttla/ttla-034.md",
            "findings/ttla/ttla-033.md",
            "findings/ttla/ttla-032.md",
            "findings/ttla/ttla-031.md",
            "findings/ttla/ttla-030.md",
            "findings/ttla/ttla-029.md",
            "findings/ttla/ttla-027.md",
            "findings/ttla/ttla-028.md",
            "findings/warpspec/warpspec-001.md",
            "findings/warpspec/warpspec-002.md",
            "findings/warpspec/warpspec-003.md",
            "findings/warpspec/warpspec-005.md",
            "findings/warpspec/warpspec-006.md",
            "findings/warpspec/warpspec-007.md",
            "findings/warpspec/warpspec-008.md",
            "findings/warpspec/warpspec-009.md",
            "findings/warpspec/warpspec-010.md",
            "findings/warpspec/warpspec-011.md",
            "findings/warpspec/warpspec-012.md",
            "findings/warpspec/warpspec-013.md",
            "findings/warpspec/warpspec-014.md",
            "findings/warpspec/warpspec-015.md",
            "findings/warpspec/warpspec-016.md",
            "findings/warpspec/warpspec-017.md",
            "findings/warpspec/warpspec-018.md");

    private final SignatureShapes shapes = new SignatureShapes();
    private final TlaTypedScopeUncheckedBuilder builder = shapes.builder;

    @Test
    void everyReferenceNamesADocumentThatDecidesTheStatus() throws Exception {
        SignatureShapes.assertReferences(DATABASE, KnownDefectDatabase.load(List.of(DATABASE)));
    }

    /** The shipped signatures open the database unchanged, so primary signatures stay the same. */
    @Test
    void startsWithTheShippedSignatures() throws Exception {
        var shipped = KnownDefectDatabase.load(List.of(KnownDefectDatabase.SHIPPED)).signatures();
        var all = KnownDefectDatabase.load(List.of(DATABASE)).signatures();

        assertTrue(all.size() > shipped.size());
        for (int i = 0; i < shipped.size(); i++) {
            var expected = shipped.get(i);
            var actual = all.get(i);
            assertEquals(expected.id(), actual.id());
            assertEquals(expected.description(), actual.description(), expected.id());
            assertEquals(patterns(KnownDefectDatabase.SHIPPED).get(i), patterns(DATABASE).get(i),
                    expected.id());
            assertTrue(actual.references().containsAll(expected.references()), expected.id());
        }
    }

    /** Every finding and conformance document is referenced or explicitly left uncovered. */
    @Test
    void everyDocumentIsCoveredOrListedAsUncovered() throws Exception {
        var referenced = KnownDefectDatabase.load(List.of(DATABASE)).signatures().stream()
                .flatMap(signature -> signature.references().stream())
                .map(reference -> DATABASE.getParent().resolve(reference).normalize().toString())
                .collect(Collectors.toSet());
        var documents = new TreeSet<String>();
        documents.addAll(documents("conformance"));
        documents.addAll(documents("findings"));

        for (var document : documents) {
            assertTrue(referenced.contains(document) ^ UNCOVERED.contains(document),
                    document + " must be referenced by a signature or listed as uncovered, not both");
        }
        assertTrue(documents.containsAll(UNCOVERED), "UNCOVERED lists a missing document");
    }

    /** Each signature matches the shape its document records, and not the nearest legal one. */
    @Test
    void everySignatureMatchesItsShapeAndNotItsNeighbour() throws Exception {
        var database = KnownDefectDatabase.load(List.of(DATABASE));
        var cases = new HashMap<>(shapes.shippedCases());
        cases.putAll(newCases());

        assertEquals(
                cases.keySet(),
                database.signatures().stream().map(KnownDefect::id).collect(Collectors.toSet()));
        for (var signature : database.signatures()) {
            var pair = cases.get(signature.id());
            assertTrue(shapes.ids(database, pair.get(0)).contains(signature.id()),
                    signature.id() + " does not match its shape");
            assertFalse(shapes.ids(database, pair.get(1)).contains(signature.id()),
                    signature.id() + " matches its neighbour");
        }
    }

    /**
     * {@code integer-range} matches an interval in each position where Apalache 0.62.3 expands it
     * or TLC materializes a large one, and in none where it stays symbolic; apalache-bmc-023
     * records the measured positions.
     */
    @Test
    void integerRangeMatchesTheExpandedPositionsOnly() throws Exception {
        var database = KnownDefectDatabase.load(List.of(DATABASE));
        var x = builder.name("x", TlaTypes.INT);
        var c = builder.name("c", TlaTypes.INT);
        var v = builder.name("v", TlaTypes.INT);
        var w = builder.name("w", TlaTypes.INT);
        var b = builder.name("b", TlaTypes.BOOL);
        var ys = builder.name("ys", TlaTypes.set(TlaTypes.INT));
        var set = builder.name("S", TlaTypes.set(TlaTypes.INT));
        var e = builder.integer(1);
        var range = builder.interval(e, x);
        var body = builder.eql(c, c);
        var let = builder.letIn(range, builder.decl("K", builder.integer(0)));
        var fold = builder.foldSet(
                builder.lambda("Add", builder.plus(c, v),
                        builder.param("c", TlaTypes.INT), builder.param("v", TlaTypes.INT)),
                builder.integer(0), range);
        var expanded = Map.ofEntries(
                Map.entry("ys = R", builder.eql(ys, range)),
                Map.entry("R # S", builder.neql(range, set)),
                Map.entry("b' = \\E c \\in R : P", builder.eql(builder.prime(b), builder.exists(c, range, body))),
                Map.entry("ys' = IF e \\in R THEN R ELSE S",
                        builder.eql(builder.prime(ys), builder.ite(builder.in(e, range), range, set))),
                Map.entry("R \\union S", builder.union(range, set)),
                Map.entry("R \\intersect S", builder.intersect(range, set)),
                Map.entry("R \\subseteq S", builder.subsetEq(range, set)),
                Map.entry("{R}", builder.enumSet(range)),
                Map.entry("UNION {R}", builder.unionAll(builder.enumSet(range))),
                Map.entry("{v : v \\in R}", builder.map(v, new ExpressionPair<>(v, range))),
                Map.entry("{v + w : v \\in S, w \\in R}",
                        builder.map(builder.plus(v, w), new ExpressionPair<>(v, set), new ExpressionPair<>(w, range))),
                Map.entry("[v \\in R |-> 0]", builder.funDef(builder.integer(0), new ExpressionPair<>(v, range))),
                Map.entry("[v \\in S, w \\in R |-> 0]", builder.funDef(builder.integer(0),
                        new ExpressionPair<>(v, set), new ExpressionPair<>(w, range))),
                Map.entry("[R -> S]", builder.funSet(range, set)),
                Map.entry("[f: R]", builder.recordSet(new NamedExpression<>("f", range))),
                Map.entry("R \\X S", builder.times(range, set)),
                Map.entry("{v \\in R : P}", builder.filter(v, range, builder.bool(true))),
                Map.entry("CHOOSE v \\in R : P", builder.choose(v, range, builder.bool(true))),
                Map.entry("ApaFoldSet(Add, 0, R)", fold),
                Map.entry("\\E c \\in IF b THEN R ELSE S : P", builder.exists(c, builder.ite(b, range, set), body)),
                Map.entry("\\E c \\in LET K == 0 IN R : P", builder.exists(c, let, body)),
                Map.entry("\\A c \\in CASE b -> R [] OTHER -> S : P",
                        builder.forall(c, builder.caseOther(set, arm(b, range)), body)),
                Map.entry("x' \\in IF b THEN R ELSE S", builder.in(builder.prime(x), builder.ite(b, range, set))),
                Map.entry("e \\notin LET K == 0 IN R", builder.notIn(e, let)),
                Map.entry("\\E c \\in 1..1073741824 : P",
                        builder.exists(c, builder.interval(e, builder.integer(1073741824)), body)),
                Map.entry("\\E c \\in Cardinality(S) + 0..411248002 : P", builder.exists(c,
                        builder.interval(builder.plus(builder.cardinality(set), builder.integer(0)),
                                builder.integer(411248002)), body)),
                Map.entry("\\E c \\in -6078109..x : P", builder.exists(c,
                        builder.interval(builder.integer(-6078109), x), body)));
        var symbolic = Map.ofEntries(
                Map.entry("\\E c \\in R : P", builder.exists(c, range, body)),
                Map.entry("\\A c \\in R : P", builder.forall(c, range, body)),
                Map.entry("x' \\in R", builder.in(builder.prime(x), range)),
                Map.entry("e \\notin R", builder.notIn(e, range)),
                Map.entry("b = (e \\in R)", builder.eql(b, builder.in(e, range))),
                Map.entry("Cardinality(R) < 3", builder.lt(builder.cardinality(range), builder.integer(3))),
                Map.entry("IsFiniteSet(R)", builder.isFiniteSet(range)),
                Map.entry("S \\in SUBSET R", builder.in(set, builder.powerSet(range))),
                Map.entry("\\E c \\in -999999..999999 : P", builder.exists(c,
                        builder.interval(builder.integer(-999999), builder.integer(999999)), body)));

        expanded.forEach((shape, expression) -> assertTrue(
                shapes.ids(database, expression).contains("integer-range"), shape + " is admitted"));
        symbolic.forEach((shape, expression) -> assertFalse(
                shapes.ids(database, expression).contains("integer-range"), shape + " is quarantined"));
    }

    private Map<String, List<TlaEx>> newCases() {
        var step = shapes.step();
        var flag = shapes.flag();
        var x = builder.name("x", TlaTypes.INT);
        var y = builder.name("y", TlaTypes.INT);
        var one = builder.enumSet(builder.integer(1));
        var sequence = builder.name("s", TlaTypes.sequence(TlaTypes.INT));
        var function = builder.name("f", TlaTypes.function(TlaTypes.INT, TlaTypes.INT));
        var intFunction = TlaTypes.function(TlaTypes.INT, TlaTypes.INT);
        var intSequence = TlaTypes.sequence(TlaTypes.INT);
        var sequences = builder.name("ss", TlaTypes.set(intSequence));
        var grown = builder.name("grown", TlaTypes.set(TlaTypes.INT));
        var reversed = builder.name("r", intSequence);
        var applied = builder.eql(builder.funApply(function, builder.integer(1)), builder.integer(1));
        var functions = builder.name("fs",
                TlaTypes.set(TlaTypes.function(TlaTypes.INT, TlaTypes.INT)));
        var pairFunction = builder.name("g",
                TlaTypes.function(TlaTypes.tuple(TlaTypes.INT, TlaTypes.INT), TlaTypes.INT));
        var element = builder.name("b", TlaTypes.INT);
        var variant = (VariantT1) TlaTypes.variant(
                new NamedType("A", TlaTypes.BOOL), new NamedType("B", TlaTypes.BOOL));
        return Map.ofEntries(
                Map.entry("infinite-integer-set",
                        List.of(builder.in(step, builder.intSet()), builder.in(step, one))),
                Map.entry("powerset",
                        List.of(builder.powerSet(one), builder.enumSet(one))),
                Map.entry("function-set-equality",
                        List.of(builder.eql(builder.funSet(one, one), functions),
                                builder.in(function, builder.funSet(one, one)))),
                Map.entry("function-set-expansion",
                        List.of(builder.filter(function, builder.funSet(one, one), builder.bool(true)),
                                builder.exists(function, builder.funSet(one, one), builder.bool(true)))),
                Map.entry("function-set-first-set-element",
                        List.of(builder.enumSet(builder.funSet(one, one), functions),
                                builder.enumSet(functions, builder.funSet(one, one)))),
                Map.entry("integer-range",
                        List.of(
                                builder.eql(
                                        builder.name("ys", TlaTypes.set(TlaTypes.INT)),
                                        builder.interval(builder.integer(1), x)),
                                builder.exists(
                                        y, builder.interval(builder.integer(1), x), builder.eql(y, y)))),
                Map.entry("power",
                        List.of(builder.exp(step, builder.integer(2)),
                                builder.mult(step, builder.integer(2)))),
                Map.entry("division",
                        List.of(builder.div(step, builder.integer(2)),
                                builder.mult(step, builder.integer(2)))),
                Map.entry("modulo-negative-divisor",
                        List.of(builder.mod(step, builder.uminus(builder.integer(1))),
                                builder.mod(step, builder.integer(2)))),
                Map.entry("modulo-negative-dividend",
                        List.of(builder.mod(builder.uminus(builder.integer(1)), builder.integer(2)),
                                builder.mod(step, builder.integer(2)))),
                Map.entry("enabled",
                        List.of(builder.enabled(shapes.action()), shapes.action())),
                Map.entry("fairness",
                        List.of(builder.weakFair(flag, shapes.action()),
                                builder.always(shapes.eventuallyFlag()))),
                Map.entry("empty-sequence-head-or-tail",
                        List.of(builder.head(builder.emptySeq(TlaTypes.INT)), builder.head(sequence))),
                Map.entry("subseq-literal-outside-domain",
                        List.of(builder.subSeq(sequence, builder.integer(0), builder.integer(1)),
                                builder.subSeq(sequence, builder.integer(1), builder.integer(1)))),
                Map.entry("function-application-literal-outside-domain",
                        List.of(builder.funApply(sequence, builder.integer(0)),
                                builder.funApply(sequence, builder.integer(1)))),
                Map.entry("choose-literal-without-witness",
                        List.of(builder.choose(x, one, builder.bool(false)),
                                builder.choose(x, one, builder.eql(x, builder.integer(1))))),
                Map.entry("choose-literal-several-witnesses",
                        List.of(builder.choose(x, one, builder.bool(true)),
                                builder.choose(x, one, builder.eql(x, builder.integer(1))))),
                Map.entry("case-literal-guards",
                        List.of(builder.caseSplit(arm(builder.bool(false), step)),
                                builder.caseSplit(arm(flag, step)))),
                Map.entry("tlc-partial-operator-in-filter",
                        List.of(builder.filter(x, one, builder.eql(builder.funApply(function, x), x)),
                                builder.filter(x, one, builder.eql(x, builder.integer(1))))),
                Map.entry("tlc-union-nonenumerable",
                        List.of(builder.unionAll(builder.enumSet(builder.stringSet())),
                                builder.unionAll(builder.enumSet(one)))),
                Map.entry("tlc-partial-operator-under-eventuality",
                        List.of(builder.eventually(applied), shapes.eventuallyFlag())),
                Map.entry("temporal-under-bounded-quantifier",
                        List.of(builder.exists(shapes.bound(), builder.booleanSet(),
                                        shapes.eventuallyFlag()),
                                builder.exists(shapes.bound(), builder.booleanSet(), flag))),
                Map.entry("temporal-under-if",
                        List.of(builder.ite(flag, shapes.eventuallyFlag(), flag),
                                builder.ite(flag, flag, flag))),
                Map.entry("tlc-double-negation-under-temporal",
                        List.of(builder.always(builder.not(builder.not(builder.always(flag)))),
                                builder.always(builder.always(flag)))),
                Map.entry("sany-temporal-under-modulo",
                        List.of(builder.mod(step, builder.ite(shapes.eventuallyFlag(), step, step)),
                                builder.mod(step, builder.ite(flag, step, step)))),
                Map.entry("apalache-nested-leads-to",
                        List.of(builder.leadsTo(builder.leadsTo(flag, flag), flag),
                                builder.leadsTo(flag, flag))),
                Map.entry("apalache-leads-to-two-binder-function",
                        List.of(builder.leadsTo(builder.eql(
                                        builder.funDef(step, new ExpressionPair<>(x, one),
                                                new ExpressionPair<>(y, one)), pairFunction), flag),
                                builder.leadsTo(builder.eql(
                                        builder.funDef(step, new ExpressionPair<>(x, one)),
                                        function), flag))),
                Map.entry("apalache-leads-to-action",
                        List.of(builder.leadsTo(flag, builder.always(builder.eventually(
                                        builder.noStutter(shapes.action(), flag)))),
                                builder.always(builder.implies(flag, builder.always(builder.eventually(
                                        builder.noStutter(shapes.action(), flag))))))),
                Map.entry("apalache-nested-one-conjunct",
                        List.of(builder.and(builder.and(flag)), builder.and(flag, flag))),
                Map.entry("apalache-unchanged-after-assignment",
                        List.of(builder.and(shapes.action(), builder.not(builder.unchanged(flag))),
                                builder.and(shapes.action(), builder.unchanged(step)))),
                Map.entry("tlc-multiplication-in-fold-under-eventuality",
                        List.of(builder.leadsTo(stepFold(builder.mult(element, step)), flag),
                                builder.leadsTo(stepFold(builder.plus(element, step)), flag))),
                Map.entry("printer-nested-case-arm",
                        List.of(builder.caseSplit(arm(flag, builder.caseSplit(arm(flag, step))),
                                        arm(flag, step)),
                                builder.caseSplit(arm(flag, step),
                                        arm(flag, builder.caseSplit(arm(flag, step)))))),
                Map.entry("community-is-injective",
                        List.of(library("Functions", "IsInjective",
                                        TlaTypes.operator(TlaTypes.BOOL, intFunction), function),
                                library("Functions", "Range",
                                        TlaTypes.operator(TlaTypes.set(TlaTypes.INT), intFunction), function))),
                Map.entry("community-anti-function",
                        List.of(library("Functions", "AntiFunction",
                                        TlaTypes.operator(intFunction, intFunction), function),
                                library("Functions", "Range",
                                        TlaTypes.operator(TlaTypes.set(TlaTypes.INT), intFunction), function))),
                Map.entry("community-index-first-subseq",
                        List.of(library("SequencesExt", "IndexFirstSubSeq",
                                        TlaTypes.operator(TlaTypes.INT, intSequence, intSequence),
                                        sequence, sequence),
                                library("SequencesExt", "IsPrefix",
                                        TlaTypes.operator(TlaTypes.BOOL, intSequence, intSequence),
                                        sequence, sequence))),
                Map.entry("community-longest-common-prefix",
                        List.of(library("SequencesExt", "LongestCommonPrefix",
                                        TlaTypes.operator(intSequence, TlaTypes.set(intSequence)), sequences),
                                library("SequencesExt", "CommonPrefixes",
                                        TlaTypes.operator(TlaTypes.set(intSequence), TlaTypes.set(intSequence)),
                                        sequences))),
                Map.entry("community-bag-fold",
                        List.of(library("BagsExt", "SumBag",
                                        TlaTypes.operator(TlaTypes.INT, intFunction), function),
                                library("BagsExt", "BagRemoveAll",
                                        TlaTypes.operator(intFunction, intFunction, TlaTypes.INT),
                                        function, builder.integer(1)))),
                Map.entry("community-exists-surjection",
                        List.of(library("Functions", "ExistsSurjection",
                                        TlaTypes.operator(TlaTypes.BOOL, TlaTypes.set(TlaTypes.INT),
                                                TlaTypes.set(TlaTypes.INT)),
                                        one, one),
                                library("Functions", "ExistsInjection",
                                        TlaTypes.operator(TlaTypes.BOOL, TlaTypes.set(TlaTypes.INT),
                                                TlaTypes.set(TlaTypes.INT)),
                                        one, one))),
                Map.entry("variant-filter",
                        List.of(builder.variantFilter("B", builder.name("vs", TlaTypes.set(variant))),
                                builder.variantGetUnsafe("B", builder.name("v", variant)))),
                Map.entry("set-map-duplicate-product",
                        List.of(mapFold(new ExpressionPair<>(x, grown), new ExpressionPair<>(y, one)),
                                mapFold(new ExpressionPair<>(x, grown)))),
                Map.entry("apalache-always-action-bound",
                        List.of(builder.always(builder.stutter(shapes.action(), flag)),
                                builder.always(flag))),
                Map.entry("apalache-eventually-in-conjunction",
                        List.of(builder.always(builder.implies(builder.and(flag, builder.eventually(flag)), flag)),
                                builder.always(builder.implies(builder.and(flag, builder.always(flag)), flag)))),
                Map.entry("recursion-insertion-sort",
                        List.of(library("RecursionApalache", "SeqInsertionSort",
                                        TlaTypes.operator(intSequence, intSequence), sequence),
                                library("RecursionApalache", "SeqReverse",
                                        TlaTypes.operator(intSequence, intSequence), sequence))),
                Map.entry("fold-concatenation",
                        List.of(sequenceFold(builder.concat(builder.seq(x), reversed)),
                                sequenceFold(builder.append(reversed, x)))),
                Map.entry("sany-minus-over-action-subscript",
                        List.of(builder.uminus(builder.ite(
                                        builder.enabled(builder.stutter(shapes.action(), flag)), step, step)),
                                builder.uminus(builder.ite(builder.enabled(shapes.action()), step, step)))),
                Map.entry("sany-tuple-with-action-subscript-after-bracket",
                        List.of(builder.except(
                                        builder.tuple(builder.enabled(builder.noStutter(shapes.action(), flag))),
                                        builder.integer(1), builder.bool(false)),
                                builder.except(
                                        builder.tuple(builder.enabled(builder.stutter(shapes.action(), flag))),
                                        builder.integer(1), builder.bool(false)))));
    }

    /** A fold over {@code s} whose combinator builds {@code body} from its accumulator {@code r} and element {@code x}. */
    private TlaEx sequenceFold(TlaEx body) {
        var intSequence = TlaTypes.sequence(TlaTypes.INT);
        return builder.foldSeq(
                builder.lambda("Step", body,
                        builder.param("r", intSequence), builder.param("x", TlaTypes.INT)),
                builder.emptySeq(TlaTypes.INT), builder.name("s", intSequence));
    }

    /** A fold over {@code {1}} whose combinator maps its accumulator {@code grown} with the given binders. */
    @SafeVarargs
    private TlaEx mapFold(ExpressionPair<TlaEx>... binders) {
        var x = builder.name("x", TlaTypes.INT);
        return builder.foldSet(
                builder.lambda("Grow", builder.map(x, binders),
                        builder.param("grown", TlaTypes.set(TlaTypes.INT)), builder.param("e", TlaTypes.INT)),
                builder.enumSet(builder.integer(1)), builder.enumSet(builder.integer(1)));
    }

    /** An application of a selected Community Modules operator, as generated code writes it. */
    private TlaEx library(String module, String operator, TlaType1 type, TlaEx... arguments) {
        var name = OperatorLibrary.exportName(new OperatorId(module, operator));
        return builder.operApply(builder.name(name, type), arguments);
    }

    private static ExpressionPair<TlaEx> arm(TlaEx guard, TlaEx value) {
        return new ExpressionPair<>(guard, value);
    }

    /** A fold over {@code {1}} whose combinator compares {@code term} of its element {@code b} with 1. */
    private TlaEx stepFold(TlaEx term) {
        return builder.foldSet(
                builder.lambda("Below", builder.lt(term, builder.integer(1)),
                        builder.param("a", TlaTypes.BOOL), builder.param("b", TlaTypes.INT)),
                builder.bool(false), builder.enumSet(builder.integer(1)));
    }

    /** The finding or conformance documents under a repository directory, relative to its root. */
    private static List<String> documents(String directory) throws IOException {
        try (Stream<Path> files = Files.walk(Path.of(directory))) {
            return files.filter(file -> file.toString().endsWith(".md"))
                    .filter(file -> !file.getFileName().toString().equals("README.md"))
                    .map(Path::toString)
                    .toList();
        }
    }

    /** The {@code match} list of every signature of a database, as written. */
    private static List<List<Object>> patterns(Path database) throws IOException {
        var signatures = Toml.parse(database).getArray("signature");
        return IntStream.range(0, signatures.size())
                .mapToObj(i -> signatures.getTable(i).getArray("match").toList())
                .toList();
    }
}
