package io.github.tlaplus.hardening.workflow.library;

import io.github.tlaplus.hardening.gen.rewrite.RuleFamily;
import io.github.tlaplus.hardening.workflow.StagedTools;
import io.github.tlaplus.hardening.config.ToolJar;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.tlaplus.hardening.config.CheckerProfile;
import io.github.tlaplus.hardening.config.RuleLibraryConfig;
import io.github.tlaplus.hardening.gen.rewrite.RewriteRule;
import io.github.tlaplus.hardening.gen.rewrite.RuleParameter;
import io.github.tlaplus.hardening.workflow.WorkflowException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Prepares rule modules with the real SANY and Snowcat (ADR 0017 probes P1 and P2). */
class RuleLibraryPreparationTest {
    private static final Path SHIPPED = Path.of("libraries/rewrites").toAbsolutePath();

    @Test
    void preparesTheShippedRulesInDeclarationOrder() throws Exception {
        var prepared = prepare(config(SHIPPED, "Rewrites", Map.of("AddSub", 3)));
        var rules = prepared.library().rules();
        assertEquals(List.of("PlusZero", "AddSub", "DoubleNeg", "UnionSelf", "UnchangedPrime", "AssignViaCtor",
                "EnabledOr", "ForallNotExists",
                "TimesOne", "NegNeg", "PlusComm", "TimesComm", "PlusAssoc", "MinusAsPlusNeg", "TimesDistrib",
                "LtAsNotGe", "LeAsLtOrEq", "GtAsLt", "GeAsLe", "NegAsMinus", "DoubleAsTimes", "MinusMinus",
                "DivSplit", "DivSplitTwo", "DivModTwo", "DivModThree", "ModTwoFloor", "ModInRange", "AndTrue",
                "OrFalse", "AndComm", "OrComm", "DeMorganAnd", "DeMorganOr", "ImpliesAsOr", "EquivAsImplies",
                "AndAssoc", "OrAssoc", "IfAsAndOr", "EquivAsEq", "BoolAsIf", "ImpliesCurry", "ExistsBool",
                "NeqAsNotEq", "EqSym", "IfNegate", "IfTrue", "IfAsCase", "IfAsCaseNeg", "IfLiftEq", "EqAsIn",
                "UnionEmpty", "IntersectSelf", "MinusEmpty", "UnionComm", "IntersectComm", "MinusAsFilter",
                "IntersectAsFilter", "InUnion", "InIntersect", "NotInAsNotIn", "SubsetAsForall", "MapIdentity",
                "FilterTrue", "FilterFilter", "ExistsNotForall", "ExistsUnion", "ForallAnd", "ExistsAsFilter",
                "ForallAsFilter", "ExistsOr", "ForallSwap", "ExistsSwap", "ForallPair", "ExistsPair", "ExistsFilter",
                "ForallFilter", "ExistsMap", "MapMap", "MapAsUnion", "FilterAsUnion", "InFilter", "InMap",
                "InAsExists", "InRange", "UnionAsBigUnion", "SubsetAsPowerset", "InPowersetAsSubset",
                "SetEqAsSubset", "FunEta", "DomainOfCtor", "ExceptTwice", "InFunSet", "ExceptAsCtor", "DomainExcept",
                "ExceptGetHit", "ExceptGetMiss", "ExceptGetLazy",
                "ConcatEmpty", "EmptyConcat", "ConcatAssoc", "AppendAsConcat", "LenConcat", "LenAppend",
                "SubSeqWhole", "TailCons", "InSeqSet", "PairEta", "PairEqAsAnd", "PairInProduct", "RecordExceptSame",
                "RecordExceptTwice", "RecordExceptGet", "VariantTagOf", "VariantGetOf", "LetName", "LetApply",
                "LetConst", "LetHigher", "ExistsViaLet", "ForallViaLet", "FilterViaLet", "MapViaLet", "FunViaLet",
                "FilterViaLambda", "ExistsViaLambda", "FunBeta", "RecordProj", "TupleProj", "SeqHead",
                "FunApplyCtor", "FunApplyConst", "ChooseSingleton", "CaseTrue"),
                rules.stream().map(RewriteRule::name).toList());
        var weights = new HashMap<String, Integer>();
        rules.forEach(rule -> weights.put(rule.name(), rule.weight()));
        assertEquals(3, weights.get("AddSub"), "the configuration overrides the default weight");
        assertEquals(1, weights.get("AndTrue"));
        assertEquals(2, weights.get("OrComm"));
        assertEquals(4, weights.get("FunEta"));
        assertEquals(8, weights.get("IntersectAsFilter"));
        assertEquals(8, weights.get("RecordExceptTwice"), "a weight annotation follows a type annotation");
        assertEquals(8, weights.get("ExistsViaLet"));
        assertEquals(1, weights.get("LetApply"), "a redex that matches every value pads");
        assertEquals(RuleParameter.Kind.FRESH, rules.get(1).parameter("y").orElseThrow().kind());
        assertEquals(RuleParameter.Kind.HIGHER_ORDER, rules.get(7).parameter("P").orElseThrow().kind());
        var exceptGetHit = rules.stream().filter(rule -> rule.name().equals("ExceptGetHit")).findFirst().orElseThrow();
        assertEquals(RuleParameter.Kind.FRESH, exceptGetHit.parameter("y").orElseThrow().kind());
        assertEquals(Set.of("x", "y"), exceptGetHit.unlabelled(),
                "x lands in an EXCEPT replacement, and the fresh y under the binder e, which no label may skip");
        assertTrue(prepared.manifest().startsWith("fuzztla-rules-v1\napalache "), prepared.manifest());
        assertTrue(prepared.manifest().contains("\nsource Rewrites.tla "), prepared.manifest());
        assertTrue(prepared.manifest().contains(
                "\nmodule Rewrites\nweight AddSub 3\nweight UnchangedPrime 8\nweight AssignViaCtor 8\nweight EnabledOr 8\n"
                        + "weight ForallNotExists 8\n"),
                prepared.manifest());
        assertTrue(prepared.manifest().endsWith("\nweight FilterViaLambda 8\nweight ExistsViaLambda 8\nweight FunBeta 8\n"),
                prepared.manifest());
    }

    @Test
    void preparesTheShippedTemporalRulesInDeclarationOrder() throws Exception {
        var rules = prepare(ShippedRules.temporalConfig(), RuleFamily.TEMPORAL_REWRITES).library().rules();
        assertEquals(List.of("AlwaysTwice", "EventuallyTwice", "AlwaysAndSplit", "EventuallyOrSplit",
                "AlwaysAsNotEventually", "EventuallyAsNotAlways", "AlwaysUnfold", "EventuallyUnfold", "InfOftenIdem",
                "EventuallyAlwaysIdem", "LeadsToDef", "BoxActionUnchanged", "DiamondActionChanged", "WFDef", "SFDef",
                "EventuallyViaOp", "AlwaysViaOp", "LeadsToViaOp", "AlwaysWithEventually", "AlwaysAndIdem", "AlwaysOrIdem", "EventuallyAndIdem", "EventuallyOrIdem",
                "AlwaysOrBreak", "EventuallyWeaken"),
                rules.stream().map(RewriteRule::name).toList());
        var byName = new HashMap<String, RewriteRule>();
        rules.forEach(rule -> byName.put(rule.name(), rule));
        assertEquals(1, byName.get("AlwaysTwice").weight());
        assertEquals(2, byName.get("AlwaysAndSplit").weight());
        assertEquals(8, byName.get("WFDef").weight());
        assertEquals(8, byName.get("AlwaysOrIdem").weight());
        assertEquals(8, byName.get("EventuallyWeaken").weight(), "most generated properties are state predicates");
        assertEquals(Set.of("F"), byName.get("AlwaysUnfold").levels().formulaParameters());
        assertEquals(Set.of(), byName.get("WFDef").levels().formulaParameters(), "A is an action, v a subscript");
        assertEquals(Set.of(), byName.get("BoxActionUnchanged").levels().formulaParameters());
        assertTrue(byName.get("EventuallyWeaken").levels().raisesLevel());
        assertTrue(byName.get("AlwaysOrBreak").levels().raisesLevel());
        assertFalse(byName.get("LeadsToDef").levels().raisesLevel());
        assertEquals(Set.of("F", "G"), byName.get("LeadsToViaOp").levels().formulaPositions(),
                "a LET definition that holds its parameters in formula positions passes temporal arguments on");
    }

    @Test
    void aRewriteRuleModuleCannotHoldTheTemporalRules() {
        var failure = assertThrows(WorkflowException.class, () -> prepare(ShippedRules.temporalConfig()));
        assertTrue(failure.getMessage().contains("rewrite rule AlwaysTwice: a temporal rule belongs in"),
                failure.getMessage());
    }

    @Test
    void helpersOfAnExtendedModuleAreNotRules(@TempDir Path directory) throws Exception {
        Files.writeString(directory.resolve("Helpers.tla"), "---- MODULE Helpers ----\nEXTENDS Integers\nZero == 0\n====\n");
        Files.writeString(directory.resolve("Rules.tla"),
                "---- MODULE Rules ----\nEXTENDS Helpers\nPlusHelper(x) == x = x + Zero\n====\n");
        var rules = prepare(config(directory, "Rules", Map.of())).library().rules();
        assertEquals(List.of("PlusHelper"), rules.stream().map(RewriteRule::name).toList());
    }

    @Test
    void theConfigurationOverridesAnAnnotatedWeight(@TempDir Path directory) throws Exception {
        Files.writeString(directory.resolve("Rules.tla"), """
                ---- MODULE Rules ----
                EXTENDS Integers
                \\* @weight: 5;
                PlusZero(x) == x = x + 0
                \\* @weight: 7;
                TimesOne(x) == x = x * 1
                NegNeg(x) == x = -(-x)
                ====
                """);
        var prepared = prepare(config(directory, "Rules", Map.of("TimesOne", 1, "NegNeg", 0)));
        assertEquals(List.of(5, 1, 0), prepared.library().rules().stream().map(RewriteRule::weight).toList());
        assertTrue(prepared.manifest().endsWith("module Rules\nweight PlusZero 5\nweight TimesOne 1\nweight NegNeg 0\n"),
                prepared.manifest());
    }

    @Test
    void rejectsAWeightOutOfRange(@TempDir Path directory) throws Exception {
        Files.writeString(directory.resolve("Rules.tla"),
                "---- MODULE Rules ----\nEXTENDS Integers\n\\* @weight: 65;\nPlusZero(x) == x = x + 0\n====\n");
        var failure = assertThrows(WorkflowException.class, () -> prepare(config(directory, "Rules", Map.of())));
        assertTrue(failure.getMessage().contains("weight of rewrite rule PlusZero must be in the range 0..64"),
                failure.getMessage());
    }

    @Test
    void rejectsAMalformedWeight(@TempDir Path directory) throws Exception {
        Files.writeString(directory.resolve("Rules.tla"),
                "---- MODULE Rules ----\nEXTENDS Integers\n(* @weight: high; *)\nPlusZero(x) == x = x + 0\n====\n");
        var failure = assertThrows(WorkflowException.class, () -> prepare(config(directory, "Rules", Map.of())));
        assertTrue(failure.getMessage().contains("rewrite rule PlusZero: malformed annotation"), failure.getMessage());
    }

    @Test
    void reportsARuleThatBreaksTheContract(@TempDir Path directory) throws Exception {
        Files.writeString(directory.resolve("Rules.tla"),
                "---- MODULE Rules ----\nEXTENDS Integers\nNotARule(x) == x + 0\n====\n");
        var failure = assertThrows(WorkflowException.class, () -> prepare(config(directory, "Rules", Map.of())));
        assertTrue(failure.getMessage().contains("rewrite rule NotARule: the body must be A = B or A <=> B"),
                failure.getMessage());
    }

    @Test
    void preparesNothingWithoutARuleModule() throws Exception {
        var prepared = prepare(RuleLibraryConfig.none());
        assertTrue(prepared.library().isEmpty());
        assertEquals("", prepared.manifest());
    }

    private static RuleLibraryPreparation.Prepared prepare(RuleLibraryConfig config) throws WorkflowException {
        return prepare(config, RuleFamily.REWRITES);
    }

    private static RuleLibraryPreparation.Prepared prepare(RuleLibraryConfig config, RuleFamily family)
            throws WorkflowException {
        return RuleLibraryPreparation.prepare(
                config, family, CheckerProfile.APALACHE.defaults(), StagedTools.locate(ToolJar.APALACHE));
    }

    private static RuleLibraryConfig config(Path classpath, String module, Map<String, Integer> weights) {
        return new RuleLibraryConfig(Optional.of(new RuleLibraryConfig.RuleModule(module, List.of(classpath))), weights);
    }
}
