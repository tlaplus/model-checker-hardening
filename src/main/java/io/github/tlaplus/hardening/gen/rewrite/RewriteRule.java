package io.github.tlaplus.hardening.gen.rewrite;

import at.forsyte.apalache.tla.lir.OperEx;
import at.forsyte.apalache.tla.lir.TlaEx;
import io.github.tlaplus.hardening.common.ArchRole;
import io.github.tlaplus.hardening.common.Key;
import io.github.tlaplus.hardening.common.Preconditions;
import io.github.tlaplus.hardening.common.Role;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.apalache_mc.tla.jir.TlaExpressions;
import org.apalache_mc.tla.jir.TlaOperators;

/**
 * One rewrite rule {@code F(p1, ..., pn) == A = B} or {@code A <=> B} of a rule module (ADR 0017
 * §2): the rewriter replaces an instance of {@code pattern} (A) with the same instance of {@code
 * replacement} (B). Every instance of the formula is valid, so an edge guard of a graph module may
 * conjoin one (ADR 0023 §6).
 *
 * @param formula {@code A = B} or {@code A <=> B}, as the rule declares it, where B has its LET
 *     definitions specialized
 * @param weight the number of selection slots the rule takes when it applies; 0 disables it
 * @param unlabelled the parameters the replacement places where a label is invalid, see {@link
 *     LabelPlacement}: a match binds none with a label to a matched or higher-order one, and a
 *     fresh one is drawn without labels
 * @param levels what the rule's levels require of a match (ADR 0027 §1)
 */
@ArchRole(Role.MODEL)
@Key
public record RewriteRule(
        String name,
        int weight,
        OperEx formula,
        List<RuleParameter> parameters,
        AssignmentFacts assignments,
        Set<String> unlabelled,
        RuleLevels levels) {
    public RewriteRule {
        Objects.requireNonNull(name, "name");
        Preconditions.requireNonnegative(weight, "weight");
        Objects.requireNonNull(formula, "formula");
        Preconditions.require((formula.oper() == TlaOperators.EQ || formula.oper() == TlaOperators.EQUIV)
                && TlaExpressions.arguments(formula).size() == 2, "a rule's formula must be A = B or A <=> B");
        parameters = List.copyOf(Objects.requireNonNull(parameters, "parameters"));
        Objects.requireNonNull(assignments, "assignments");
        unlabelled = Set.copyOf(Objects.requireNonNull(unlabelled, "unlabelled"));
        Objects.requireNonNull(levels, "levels");
    }

    /** Returns A, the side the rewriter matches. */
    public TlaEx pattern() {
        return TlaExpressions.arguments(formula).getFirst();
    }

    /** Returns B, the side the rewriter substitutes for a match of A. */
    public TlaEx replacement() {
        return TlaExpressions.arguments(formula).getLast();
    }

    /** Returns the parameter of this name, if the rule declares one. */
    public Optional<RuleParameter> parameter(String parameterName) {
        return parameters.stream().filter(parameter -> parameter.name().equals(parameterName)).findFirst();
    }

    /** Returns the parameters of one kind, in declaration order. */
    public List<RuleParameter> parameters(RuleParameter.Kind kind) {
        return parameters.stream().filter(parameter -> parameter.kind() == kind).toList();
    }
}
