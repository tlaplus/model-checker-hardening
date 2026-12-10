package io.github.tlaplus.hardening.gen.rewrite;

import static org.apalache_mc.tla.jir.TlaOperators.OPER_APP;

import at.forsyte.apalache.tla.lir.LetInEx;
import at.forsyte.apalache.tla.lir.NameEx;
import at.forsyte.apalache.tla.lir.OperEx;
import at.forsyte.apalache.tla.lir.TlaEx;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.apalache_mc.tla.jir.TlaDeclarations;
import org.apalache_mc.tla.jir.TlaExpressions;
import org.apalache_mc.tla.jir.TlaTypes;
import org.apalache_mc.tla.jir.TypedParameter;

/** Computes the {@link RuleLevels} of a rule as its loader checks it (ADR 0027 §1). */
final class LevelAnalysis {
    private LevelAnalysis() {}

    /**
     * Classifies the Boolean matched parameters of a temporal rule by their positions in the
     * pattern (ADR 0027 §1): one in an action position matches an action, every other one a state
     * predicate or a temporal formula. A parameter in both kinds of position is rejected. For every
     * rule, it also records which Boolean parameters the replacement holds in formula positions.
     */
    static RuleLevels of(
            String rule, TlaEx pattern, TlaEx replacement, List<RuleParameter> parameters, RuleFamily family) {
        var formulaPositions = formulaPositions(replacement, parameters);
        if (!family.temporal()) {
            return new RuleLevels(Set.of(), false, formulaPositions);
        }
        var actions = new HashSet<String>();
        var formulas = new HashSet<String>();
        classify(pattern, false, actions, formulas);
        var formulaParameters = new HashSet<String>();
        for (var parameter : parameters) {
            if (parameter.kind() != RuleParameter.Kind.MATCHED || !parameter.type().equals(TlaTypes.BOOL)) {
                continue;
            }
            if (actions.contains(parameter.name()) && formulas.contains(parameter.name())) {
                throw RuleContract.rejected(rule, "the parameter " + parameter.name()
                        + " occurs in the pattern both as an action and as a formula");
            }
            if (!actions.contains(parameter.name())) {
                formulaParameters.add(parameter.name());
            }
        }
        var raises = !FormulaLevels.isTemporal(pattern) && FormulaLevels.isTemporal(replacement);
        return new RuleLevels(formulaParameters, raises, formulaPositions);
    }

    /**
     * Returns the Boolean parameters that every occurrence in {@code replacement} holds in a formula
     * position, reached from the root through operands that pass a temporal formula on. An applied
     * higher-order parameter stands where its application stands; its arguments are values. An
     * argument of a {@code LET} definition the replacement applies is a formula position when the
     * definition holds that parameter in formula positions only, as {@code Op(F)} does for {@code
     * LET Op(P) == <>P} (ADR 0035 §3).
     */
    private static Set<String> formulaPositions(TlaEx replacement, List<RuleParameter> parameters) {
        var booleans = parameters.stream()
                .filter(RuleContract::carriesFormulas)
                .map(RuleParameter::name)
                .collect(Collectors.toSet());
        return formulaOnly(replacement, booleans, Map.of());
    }

    /**
     * Returns the names of {@code booleans} that {@code expression}, standing in a formula position,
     * holds in formula positions only; {@code definitions} gives the formula arguments of the
     * {@code LET} definitions in scope.
     */
    private static Set<String> formulaOnly(TlaEx expression, Set<String> booleans, Map<String, Set<Integer>> definitions) {
        var outside = new HashSet<String>();
        collectOutsideFormulas(expression, true, booleans, definitions, outside);
        var result = new HashSet<>(booleans);
        result.removeAll(outside);
        return result;
    }

    /** Collects the parameters of {@code booleans} that {@code expression} holds outside a formula position. */
    private static void collectOutsideFormulas(TlaEx expression, boolean formula, Set<String> booleans,
            Map<String, Set<Integer>> definitions, Set<String> outside) {
        switch (expression) {
            case NameEx name -> {
                if (!formula && booleans.contains(name.name())) {
                    outside.add(name.name());
                }
            }
            case LetInEx let -> {
                var inner = new HashMap<>(definitions);
                for (var declaration : TlaExpressions.localDeclarations(let)) {
                    collectOutsideFormulas(declaration.body(), false, booleans, inner, outside);
                    var declared = TlaDeclarations.parameters(declaration).stream().map(TypedParameter::name).toList();
                    var formulas = formulaOnly(declaration.body(), Set.copyOf(declared), inner);
                    var indexes = new HashSet<Integer>();
                    for (var index = 0; index < declared.size(); index++) {
                        if (formulas.contains(declared.get(index))) {
                            indexes.add(index + 1);
                        }
                    }
                    inner.put(declaration.name(), indexes);
                }
                collectOutsideFormulas(let.body(), formula, booleans, inner, outside);
            }
            case OperEx application -> {
                var arguments = TlaExpressions.arguments(application);
                var head = application.oper() == OPER_APP && arguments.getFirst() instanceof NameEx name
                        ? Optional.of(name.name())
                        : Optional.<String>empty();
                var applied = head.filter(booleans::contains).isPresent();
                var definition = head.map(definitions::get);
                for (var index = 0; index < arguments.size(); index++) {
                    boolean operand;
                    if (applied) {
                        operand = index == 0 && formula;
                    } else if (definition.isPresent()) {
                        operand = formula && definition.get().contains(index);
                    } else {
                        operand = formula && FormulaLevels.passesFormula(application.oper(), index, arguments.size());
                    }
                    collectOutsideFormulas(arguments.get(index), operand, booleans, definitions, outside);
                }
            }
            default -> {}
        }
    }

    /** Collects the names {@code expression} reads in action positions and elsewhere. */
    private static void classify(TlaEx expression, boolean action, Set<String> actions, Set<String> formulas) {
        switch (expression) {
            case NameEx name -> (action ? actions : formulas).add(name.name());
            case LetInEx let -> {
                TlaExpressions.localDeclarations(let)
                        .forEach(declaration -> classify(declaration.body(), action, actions, formulas));
                classify(let.body(), action, actions, formulas);
            }
            case OperEx application -> {
                var arguments = TlaExpressions.arguments(application);
                for (var index = 0; index < arguments.size(); index++) {
                    classify(arguments.get(index), action || FormulaLevels.isActionPosition(application.oper(), index),
                            actions, formulas);
                }
            }
            default -> {}
        }
    }
}
