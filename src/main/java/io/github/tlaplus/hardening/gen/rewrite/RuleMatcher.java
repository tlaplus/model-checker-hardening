package io.github.tlaplus.hardening.gen.rewrite;

import static org.apalache_mc.tla.jir.TlaOperators.OPER_APP;
import static org.apalache_mc.tla.jir.TlaOperators.PRIME;
import static org.apalache_mc.tla.jir.TlaOperators.UNCHANGED;

import at.forsyte.apalache.tla.lir.LetInEx;
import at.forsyte.apalache.tla.lir.NameEx;
import at.forsyte.apalache.tla.lir.OperEx;
import at.forsyte.apalache.tla.lir.TlaEx;
import at.forsyte.apalache.tla.lir.TlaType1;
import at.forsyte.apalache.tla.lir.ValEx;
import io.github.tlaplus.hardening.common.ArchRole;
import io.github.tlaplus.hardening.common.Key;
import io.github.tlaplus.hardening.common.Role;
import io.github.tlaplus.hardening.gen.ir.IrAlpha;
import io.github.tlaplus.hardening.gen.ir.IrBinding;
import io.github.tlaplus.hardening.gen.ir.IrNames;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.apalache_mc.tla.jir.TlaExpressions;
import org.apalache_mc.tla.jir.TlaOperators;
import org.apalache_mc.tla.jir.TlaTypeSubstitution;
import org.apalache_mc.tla.jir.TlaTypeUnifier;
import org.apalache_mc.tla.jir.TlaTypedScopeUncheckedBuilder;
import org.apalache_mc.tla.jir.TlaTypes;
import org.apalache_mc.tla.jir.TypedParameter;

/**
 * Matches a rule's pattern at one node (ADR 0017 §4). Matching reads no bytes.
 *
 * <ul>
 *   <li>A literal and an operator match themselves; a binder matches a binder of the same form,
 *       and its variables are identified with the node's.
 *   <li>A matched parameter binds a subterm that reads no variable the pattern binds; a repeated
 *       parameter requires alpha-equivalent subterms.
 *   <li>A higher-order parameter applied to bound variables binds a lambda over those variables,
 *       whose body may read no other variable the pattern binds.
 *   <li>Every binding unifies the parameter's type with the subterm's, so a polymorphic rule applies
 *       at every type it admits.
 * </ul>
 *
 * <p>A match is refused when it would take away one of the checkers' assignments (ADR 0017 §5.3):
 * at a Boolean node, when it would move an assigning equation out of an assigning position, or
 * make a branch of a disjunction or an {@code IF} whose assignments no branch of the pattern makes,
 * which Apalache rejects; anywhere,
 * when the replacement would prime a parameter bound to something other than a name, or keep one
 * UNCHANGED that is neither a name nor a tuple of names. {@code <<a, b>>' = <<a, b>>} is valid TLA+
 * but assigns nothing in TLC. A match is also refused when the replacement would put a label of a
 * binding under a binder of its own or into an {@code EXCEPT} replacement, where SANY rejects it.
 *
 * <p>A temporal rule binds a formula parameter only to a state predicate or a temporal formula,
 * never to an action, such as the {@code [A]_v} of {@code [][A]_v} (ADR 0027 §1).
 */
@ArchRole(Role.POLICY)
@Key
public final class RuleMatcher {
    /** The name of every lambda a match builds; instantiation beta-reduces it away. */
    static final String LAMBDA = "RewriteLambda";

    private RuleMatcher() {}

    /** Returns the match of {@code rule} at {@code node} in an action, where TLC assigns primed names. */
    public static Optional<RuleMatch> match(RewriteRule rule, TlaEx node) {
        return match(rule, node, Set.of());
    }

    /**
     * Returns the match of {@code rule} at {@code node}, if its pattern matches and the match is
     * admissible. {@code assigned} names the unprimed variables TLC assigns where the node is: the
     * state variables in {@code Init}, and none in an action.
     */
    public static Optional<RuleMatch> match(RewriteRule rule, TlaEx node, Set<String> assigned) {
        return match(rule, node, assigned, Set.of());
    }

    /**
     * Returns the match of {@code rule} at {@code node} as {@link #match(RewriteRule, TlaEx, Set)}
     * does; {@code temporalDefinitions} names the {@code LET} definitions in scope whose bodies are
     * temporal, so that an application of one is a temporal formula (ADR 0035 §3).
     */
    public static Optional<RuleMatch> match(
            RewriteRule rule, TlaEx node, Set<String> assigned, Set<String> temporalDefinitions) {
        Objects.requireNonNull(rule, "rule");
        Objects.requireNonNull(node, "node");
        Objects.requireNonNull(assigned, "assigned");
        Objects.requireNonNull(temporalDefinitions, "temporalDefinitions");
        var state = new State(rule);
        if (!state.unify(TlaTypes.typeOf(rule.pattern()), TlaTypes.typeOf(node))
                || !state.match(rule.pattern(), node, Map.of())) {
            return Optional.empty();
        }
        var match = new RuleMatch(rule, state.bindings, state.types.orElse(TlaTypeSubstitution.empty()));
        return admitsLevels(match, temporalDefinitions) && admitsAssignments(match, node, assigned) && admitsLabels(match)
                ? Optional.of(match)
                : Optional.empty();
    }

    /**
     * Whether the bindings fit the levels of the replacement (ADR 0027 §1): no formula parameter of
     * a temporal rule is bound to an action, and a temporal formula is bound only to a parameter
     * the replacement holds in formula positions. SANY rejects every other result.
     */
    private static boolean admitsLevels(RuleMatch match, Set<String> temporalDefinitions) {
        var levels = match.rule().levels();
        for (var binding : match.bindings().entrySet()) {
            var parameter = binding.getKey();
            if (levels.formulaParameters().contains(parameter) && FormulaLevels.isAction(binding.getValue())) {
                return false;
            }
            if (FormulaLevels.isTemporal(binding.getValue(), temporalDefinitions)
                    && !levels.formulaPositions().contains(parameter)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Whether no label of a binding would land where SANY rejects it (see {@link LabelPlacement}).
     * A fresh parameter has no binding: its value is drawn without labels.
     */
    private static boolean admitsLabels(RuleMatch match) {
        return match.rule().unlabelled().stream()
                .filter(match.bindings()::containsKey)
                .allMatch(parameter -> IrNames.labels(match.bindings().get(parameter)).isEmpty());
    }

    /**
     * Whether a match keeps TLC's assignments. At a Boolean node, every binding that reads a primed
     * variable must be a formula the rule keeps in an assigning position, in the same order.
     */
    private static boolean admitsAssignments(RuleMatch match, TlaEx node, Set<String> assigned) {
        var facts = match.rule().assignments();
        for (var parameter : facts.primed()) {
            if (!(match.bindings().get(parameter) instanceof NameEx)) {
                return false;
            }
        }
        for (var parameter : facts.unchanged()) {
            if (!isVariables(match.bindings().get(parameter))) {
                return false;
            }
        }
        if (!TlaTypes.typeOf(node).equals(TlaTypes.BOOL)) {
            return true;
        }
        var primed = new HashSet<String>();
        for (var binding : match.bindings().entrySet()) {
            if (!assigns(binding.getValue(), assigned)) {
                continue;
            }
            var parameter = match.rule().parameter(binding.getKey()).orElseThrow();
            if (!RuleContract.carriesFormulas(parameter)) {
                return false;
            }
            primed.add(parameter.name());
        }
        return match.rule().assignments().admits(primed);
    }

    /** Whether {@code expression} is a name or a tuple of names, as UNCHANGED requires for TLC. */
    private static boolean isVariables(TlaEx expression) {
        if (expression instanceof NameEx) {
            return true;
        }
        return expression instanceof OperEx tuple && tuple.oper() == TlaOperators.TUPLE
                && TlaExpressions.arguments(tuple).stream().allMatch(RuleMatcher::isVariables);
    }

    /**
     * Whether {@code expression} may hold an assignment: it primes a name, or reads an assigned one.
     * The action of {@code [][A]_v}, {@code <><<A>>_v} or fairness assigns only within itself, so
     * it does not count; a binding to that action itself does.
     */
    private static boolean assigns(TlaEx expression, Set<String> assigned) {
        return switch (expression) {
            case NameEx name -> assigned.contains(name.name());
            case LetInEx let -> assigns(let.body(), assigned) || TlaExpressions.localDeclarations(let).stream()
                    .anyMatch(declaration -> assigns(declaration.body(), assigned));
            case OperEx application when FormulaLevels.isTemporalAction(application) -> false;
            case OperEx application -> application.oper() == PRIME || application.oper() == UNCHANGED
                    || TlaExpressions.arguments(application).stream().anyMatch(argument -> assigns(argument, assigned));
            default -> false;
        };
    }

    /** The bindings and type substitution a match accumulates. */
    private static final class State {
        private final RewriteRule rule;
        private final TlaTypeUnifier unifier;
        private final Map<String, TlaEx> bindings = new HashMap<>();
        private Optional<TlaTypeSubstitution> types = Optional.empty();

        State(RewriteRule rule) {
            this.rule = rule;
            var reserved = new ArrayList<TlaType1>();
            rule.parameters().forEach(parameter -> reserved.add(parameter.type()));
            reserved.add(TlaTypes.typeOf(rule.pattern()));
            unifier = new TlaTypeUnifier(reserved.toArray(TlaType1[]::new));
        }

        /** Unifies a rule type with a node type, extending the substitution. */
        boolean unify(TlaType1 ruleType, TlaType1 nodeType) {
            var unification = unifier.unify(types, ruleType, nodeType);
            if (unification.isEmpty()) {
                return false;
            }
            types = Optional.of(unification.get().substitution());
            return true;
        }

        /**
         * Matches {@code pattern} against {@code node}; {@code bound} maps each variable the
         * pattern has bound so far to the node's variable at the same place.
         */
        boolean match(TlaEx pattern, TlaEx node, Map<String, String> bound) {
            return switch (pattern) {
                case NameEx name -> matchName(name, node, bound);
                case ValEx value -> node instanceof ValEx other && value.equals(other);
                case OperEx application -> isHigherOrderApplication(application)
                        ? matchHigherOrder(application, node, bound)
                        : matchApplication(application, node, bound);
                default -> false;
            };
        }

        private boolean matchName(NameEx name, TlaEx node, Map<String, String> bound) {
            var variable = bound.get(name.name());
            if (variable != null) {
                return node instanceof NameEx other && other.name().equals(variable);
            }
            var parameter = rule.parameter(name.name()).orElseThrow();
            if (!unify(parameter.type(), TlaTypes.typeOf(node)) || readsAny(node, Set.copyOf(bound.values()))) {
                return false;
            }
            return bind(parameter.name(), node);
        }

        private boolean matchApplication(OperEx application, TlaEx node, Map<String, String> bound) {
            if (!(node instanceof OperEx other) || other.oper() != application.oper()) {
                return false;
            }
            var patternArguments = TlaExpressions.arguments(application);
            var nodeArguments = TlaExpressions.arguments(other);
            if (patternArguments.size() != nodeArguments.size()) {
                return false;
            }
            var binding = IrBinding.of(application.oper());
            var inner = new HashMap<>(bound);
            for (var index = 0; index < patternArguments.size(); index++) {
                if (!binding.introduces(index)) {
                    continue;
                }
                if (!IrBinding.sameShape(patternArguments.get(index), nodeArguments.get(index))) {
                    return false;
                }
                var patternNames = IrBinding.names(patternArguments.get(index));
                var nodeNames = IrBinding.names(nodeArguments.get(index));
                for (var position = 0; position < patternNames.size(); position++) {
                    if (!unify(TlaTypes.typeOf(patternNames.get(position)), TlaTypes.typeOf(nodeNames.get(position)))) {
                        return false;
                    }
                    inner.put(patternNames.get(position).name(), nodeNames.get(position).name());
                }
            }
            for (var index = 0; index < patternArguments.size(); index++) {
                if (!binding.introduces(index)
                        && !match(patternArguments.get(index), nodeArguments.get(index),
                                binding.scopes(index, patternArguments.size()) ? inner : bound)) {
                    return false;
                }
            }
            return true;
        }

        private boolean isHigherOrderApplication(OperEx application) {
            return application.oper() == OPER_APP
                    && TlaExpressions.arguments(application).getFirst() instanceof NameEx head
                    && rule.parameter(head.name()).map(parameter -> parameter.kind() == RuleParameter.Kind.HIGHER_ORDER)
                            .orElse(false);
        }

        /** Abstracts the node over the node variables the parameter is applied to. */
        private boolean matchHigherOrder(OperEx application, TlaEx node, Map<String, String> bound) {
            var arguments = TlaExpressions.arguments(application);
            var parameter = rule.parameter(((NameEx) arguments.getFirst()).name()).orElseThrow();
            var applied = arguments.subList(1, arguments.size());
            var abstracted = new HashSet<String>();
            var argumentTypes = new ArrayList<TlaType1>();
            for (var argument : applied) {
                abstracted.add(bound.get(((NameEx) argument).name()));
                argumentTypes.add(TlaTypes.typeOf(argument));
            }
            var others = new HashSet<>(bound.values());
            others.removeAll(abstracted);
            if (readsAny(node, others)
                    || !unify(parameter.type(), TlaTypes.operator(TlaTypes.typeOf(node), argumentTypes.toArray(TlaType1[]::new)))) {
                return false;
            }
            var substitution = types.orElse(TlaTypeSubstitution.empty());
            var parameters = new ArrayList<TypedParameter>();
            for (var argument : applied) {
                parameters.add(new TypedParameter(bound.get(((NameEx) argument).name()),
                        substitution.applyFully(TlaTypes.typeOf(argument))));
            }
            var lambda = new TlaTypedScopeUncheckedBuilder().lambda(
                    LAMBDA, TlaExpressions.deepCopy(node), parameters.toArray(TypedParameter[]::new));
            return bind(parameter.name(), lambda);
        }

        /** Binds a parameter, or requires an equivalent value when the pattern repeats it. */
        private boolean bind(String parameter, TlaEx value) {
            var previous = bindings.putIfAbsent(parameter, value);
            return previous == null || IrAlpha.equivalent(previous, value);
        }

        private static boolean readsAny(TlaEx expression, Set<String> names) {
            if (names.isEmpty()) {
                return false;
            }
            for (var read : IrNames.free(expression)) {
                if (names.contains(read)) {
                    return true;
                }
            }
            return false;
        }
    }
}
