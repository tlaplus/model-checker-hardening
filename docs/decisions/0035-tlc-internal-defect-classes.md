# 0035: Rules and libraries for TLC-internal defect classes

**Authors:** Igor Konnov and Claude

**Status:** Implemented

**Date:** 2026-12-10

**Implementation.** Branch `igor/adr-tlc-internal-defects`. Checked against TLC `ee917f6`
(tlaplus/tlaplus `ee917f66ce5cd75fe18845f5fdd9aa0dbdf41e9c`) and Apalache 0.63.0. The
implementation deviates from the decisions below; section *Implementation notes* lists
where and why.

## Context

[toddlipcon/tlaplus-bugs][tlaplus-bugs] at `49d1a6331555` lists 30 defects in TLC, SANY
and the PlusCal translator. None of them is among our findings or conformance pages.
Most of them are not out of the generators' reach. The generators already emit:
- EXCEPT on a function constructor, and application of any function-typed expression
  ([ir-generators.md][generators]);
- a prime of any state-level expression, `UNCHANGED` of any expression, `ENABLED`, and
  labels and `LET` around temporal formulas;
- `LAMBDA`, rendered as a parameterized `LET` definition;
- `\cdot`, which the `exotic` category disables by default.

Four reasons explain why fuzzing has not found them.

1. **No differential reference for TLC-only constructs.** Apalache rejects `ENABLED`
   ([conformance][enabled]) and `\cdot`. Only the metamorphic oracle
   ([ADR 0016][adr-0016]) can judge TLC on them, by comparing TLC with itself.
2. **The rule library does not produce the shapes.** `Rewrites.tla` has one
   action-level rule, `UnchangedPrime`. It has no rule for function application of an
   EXCEPT (only `RecordExceptGet`), no rule that distributes a prime, and no rule about
   `ENABLED`. `TemporalRewrites.tla` never passes a temporal formula to an operator.
   A shape the rules do not produce reaches TLC only by chance, under the conformance
   oracle, which has no reference for it.
3. **Typing.** The generators build Apalache-typed IR. Applying a two-argument
   function to a triple (bugs 07, 08), or equating a record with a function, is
   ill-typed. Record fields print in declaration order, so no two equal records differ
   in field order.
4. **Modes.** Every TLC run is a breadth-first check with deadlock checking off, no
   `CONSTRAINT`, `ACTION_CONSTRAINT` or `POSTCONDITION`, no Java assertions, and no
   check that a liveness lasso violates the property it names.

The bugs fall into these groups:

| Bugs | Area | Reachable by |
| --- | --- | --- |
| 01, 03, 28 | function application in actions, `ENABLED` and liveness | rules, decisions 1–2 |
| 16 | temporal operator applied to a temporal argument | rule, decision 3 |
| 20 | `Bags` overrides | library, decision 5 |
| 18, 19 | unnormalized records in `ToString` and `Json` | not reached; decision 4 targets the class |
| 02, 24, 25 | `INSTANCE ... WITH` | deferred |
| 05, 06, 13, 14, 21, 22, 26, 27, 29, 30 | simulation, DFID, checkpoints, lasso reconstruction | deferred |
| 23 | `\cdot` under `-Dtlc2.tool.impl.Tool.cdot=true` | deferred |
| 04, 07, 08, 09–12, 15, 17 | PlusCal, ill-typed arity, SANY level checking, liveness normal form, `Naturals` | out of scope |

Bug 15 is close to [`tlc-023`](../../findings/TLC/tlc-023.md). Both end in error 2214,
but the mechanisms differ.

## Decision

This ADR proposes rules, one generator change and one library. All of them stay within
typed generation and the existing oracles.

### 1. Function rules in `Rewrites.tla`

```tla
ExceptGetHit(x, y, k)  == x = [[e \in {k} |-> y] EXCEPT ![k] = x][k]
ExceptGetMiss(x, y, k) == x = [[e \in {k, k + 1} |-> x] EXCEPT ![k + 1] = y][k]
ExceptGetLazy(x, y, k) == x = [[e \in Int |-> y] EXCEPT ![k] = x][k]
```

- With a Boolean `x` at a guard or `Init` conjunct, the replacement is the shape of
  bug 01, which TLC evaluates through `OPCODE_fa` without the EXCEPT.
- `ExceptGetLazy` keeps the function lazy in TLC. It has weight 0 when Apalache is a
  checker, through the map that already disables `WFDef` and `SFDef`.
- Bug 03 needs the same shape inside `<>` or `~>`. If base rules do not apply in
  property bodies, the three rules also go into `TemporalRewrites.tla`.

### 2. Action-level rules in `Rewrites.tla`

```tla
PrimeApplyCtor(x, y) == (x)' = ([e \in {y} |-> x])'[(y)']
PrimeOverApply(f, k) == (f[k])' = (f)'[(k)']
PrimeOverIf(c, a, b) == (IF c THEN a ELSE b)' = IF (c)' THEN (a)' ELSE (b)'
UnchangedPair(a, b)  == (UNCHANGED <<a, b>>) = (UNCHANGED a /\ UNCHANGED b)
EnabledOr(A, B)      == (ENABLED (A \/ B)) = (ENABLED A \/ ENABLED B)
EnabledGuard(P, A)   == (ENABLED (P /\ A)) = (P /\ ENABLED A)
```

- `PrimeApplyCtor` produces the primed constructor application of bug 28.
- In `EnabledGuard`, `P` must be state-level.
- Each rule applies a prime or `ENABLED` in `A` wherever it does in `B`, so the loader
  admits it.
- `Rewrites.tla` has no action position ([ADR 0027][adr-0027]). The `ENABLED` rules
  need the per-action assignment analysis that the temporal family already uses, and
  the `STATE` parameter annotation. Both are extended to base rules, not copied.
- The `ENABLED` rules have weight 0 when Apalache is a checker.

### 3. Temporal operator abstraction in `TemporalRewrites.tla`

```tla
EventuallyViaOp(F) == (<>F) = (LET Op(P) == <>P IN Op(F))
AlwaysViaOp(F)     == ([]F) = (LET Op(P) == []P IN Op(F))
LeadsToViaOp(F, G) == (F ~> G) = (LET Op(P, Q) == P ~> Q IN Op(F, G))
```

With a temporal `F`, for example after `EventuallyTwice`, the replacement is bug 16's
`Op(<>(x = 0))`. The added operators count against the budget of
[ADR 0030][adr-0030].

### 4. Record field order

A record literal and a record set draw one byte that selects a rotation of their
fields. The `RecordType` does not change, so typing and every other draw are unaffected.
Equal records then occur with different field orders. This exercises record
normalization in fingerprints, set deduplication and equality, in TLC and in the
generic checkers ([ADR 0033][adr-0033]). It does not reach bugs 18 and 19, which also
need `ToString` and `Json`.

This decision depends on a probe: Apalache's typed builder and our renderer must keep the
order they are given. If either sorts fields, the decision is dropped.

### 5. `Bags` as a diff-linked library

`libraries/bags.toml` links two modules by diff ([ADR 0015][adr-0015]):
- **`BagsTLC`** extends `Bags`, so TLC evaluates its Java overrides.
- **`BagsApalache`** copies the definitions of `Bags.tla`, with folds where they
  recurse.

The operators are `SetToBag`, `BagToSet`, `BagIn`, `CopiesIn`, `(+)`, `(-)`, `BagUnion`,
`\sqsubseteq` and `BagCardinality`. `SubBag` is left out because its result is a power
set.

A generated bag is any function into `Int`, so counts of zero and below occur. On such
arguments the overrides of bug 20 deviate from the definitions they override. A pair
test, like `RecursionPairs.tla`, checks agreement on valid bags only.

## Consequences

- Each rule needs a theorem in `RewritesProofs.tla` or `TemporalRewritesProofs.tla`.
  A rule that TLAPS cannot prove is dropped, not admitted unproven. The `ENABLED` rules
  carry the most risk here.
- Decision 4 changes the byte encoding of record literals and record sets. Stored
  inputs decode differently, which the repository's format policy allows.
- Rediscoveries of entries of [tlaplus-bugs][tlaplus-bugs] are cross-referenced to it,
  not filed again. New defects become findings as usual.
- The groups marked deferred need workflow changes, not generator changes:
  - a TLC stage per mode, with a one-directional oracle for simulation;
  - `.cfg` constraints, postconditions and deadlock checking;
  - lasso validation against the named property;
  - a skeleton that runs the checked side through `INSTANCE ... WITH`.

  Each of these needs an ADR of its own.

## Implementation notes

**Upstream status.** On TLC `ee917f6`, bugs 01 and 03 no longer reproduce: their
examples from tlaplus-bugs give the expected verdicts. Bugs 16, 20 and 28 still
reproduce. The rules of decision 1 stay as coverage of that code path.

**Decision 1.** The three rules ship as proposed, but at weight 1, not 8. They match
every value, as `FunApplyCtor` does, so they belong to the padding tier. At weight 8, they
took a quarter of all rewrites in a 3,000-module sample. Base rules also apply in
property bodies, so they need no copy in `TemporalRewrites.tla`.

**Decision 2.** The rewriter never rewrites a primed term or anything beneath it, and a
replacement may prime a parameter only when the parameter is bound to a name. These two
constraints keep TLC's assignments intact. Rules with a pattern rooted at a prime can
therefore never apply, and a replacement cannot prime a fresh operand. This rules out
`PrimeApplyCtor`, `PrimeOverApply` and `PrimeOverIf`. They are replaced by one rule
rooted at an assignment:

```tla
AssignViaCtor(x, y) == (x' = y) = (x' = y /\ ([e \in Int |-> x = e])'[y])
```

The constructor is primed and applied outside the prime, as in bug 28. TLC `ee917f6`
misjudges it only when another assignment follows in the same action. A generated action
always assigns `step` as well, so the rule reaches the defect whenever it rewrites an
earlier assignment. The domain is `Int`, so `init` turns the rule off for Apalache.

Two of the proposed rules were dropped:
- `EnabledGuard`, because a base rule cannot restrict a parameter to state predicates;
- `UnchangedPair`, which had no target bug.

`EnabledOr` ships. TLAPS refuses to expand `ENABLED` over a declared operator applied
to a primed variable, so its theorem states the actions as membership of a step
`<<x, x'>>` in a relation.

**Decision 3.** The three rules ship. On TLC `ee917f6`, each one, with a temporal
argument, makes TLC fail with "cannot handle the temporal formula" (bug 16). SANY admits
a temporal argument only while the definition's body holds the parameter in formula
positions. Keeping that true needed three changes to the rewriter:
- **Level analysis.** An argument of a `LET` definition is a formula position when the
  definition holds that parameter in formula positions only.
- **Definition bodies.** In a property or a fairness condition, the walk leaves the
  body of a definition with a Boolean parameter as it is. A rule sees the parameter as
  a name, and could otherwise move it under `=` or into a tuple.
- **Temporal definitions.** An application of a `LET` definition whose body is temporal
  counts as temporal when the matcher checks levels. Such a definition is also left out
  of the scope that fresh operands are drawn in. The generator would otherwise apply it
  as a state predicate, for example under a prime.

**Fresh operands under binders.** Decision 1 is the first set of rules to place a fresh
parameter under a binder of their own, as `y` in `[e \in {k} |-> y]`. A label drawn
there must declare `e`, and SANY rejected such modules. A rule now records the fresh
parameters that land where a label is invalid, and the rewriter draws them without
labels, as edge guards already did.

**Decision 4.** The probe passed: the typed builder keeps the field order it is given,
and so does the renderer. A record literal draws a one-byte rotation of its fields
before the field values. Record sets reuse the literal, so they rotate too.

**Decision 5.** The operators are named `SetOfBag`, `BagOfSet`, `InBag`, `CopiesOf`,
`BagSum`, `BagMinus`, `BagUnionAll`, `IsSubBag` and `BagSize`, because `BagsTLC` must
`EXTEND Bags` for TLC to apply its overrides.

On TLC `ee917f6`, the overrides deviate from the definitions on these arguments:
- **Silent deviations.** `IsSubBag` with a zero count, `IsSubBag` with the overflow of
  bug 20, and `InBag` with a zero count. These are the defects the library targets.
- **Rejections.** The overrides of `(+)` and `BagCardinality` reject every function
  with a count of zero or below.

Generated functions rarely have only positive counts, so the rejections would decide
most entries that apply either operator. `BagSum` and `BagSize` therefore pass both
modules the bag of positive counts.

**Tests.**
- `RuleLibraryPreparationTest` pins the rule order and the new levels.
- `ParserBackendTest` has SANY parse rewritten modules. Beyond its 400 samples, 3,000
  module and 3,000 graph samples with both rule modules parsed.
- `DiffLinkedLibraryIntegrationTest`, formerly `RecursionLibraryIntegrationTest`, covers
  both diff-linked libraries.

**Corpora will report known defects.** An `mt` corpus with temporal rules will report
bug 16 whenever a rule of decision 3 receives a temporal argument. An `mt` corpus
without Apalache will report bug 28 through `AssignViaCtor`. A corpus with the Bags
library will report bug 20. Quarantining them needs a known-defect signature, and a
signature must reference a finding or conformance document. Whether to file these as
findings that cross-reference tlaplus-bugs is left to triage.

## Deferred

- `@` in an EXCEPT replacement, and multi-level selectors `![a][b]`. No target bug.
- Tuple-pattern binders. Apalache's `PrettyWriter` prints them wrongly, and bugs 07 and
  08 also need ill-typed arity.
- `ToString`, `Json`, and `\div` under `Naturals` without `Integers` (bug 17).
- `\cdot`. TLC needs `-Dtlc2.tool.impl.Tool.cdot=true`.

[tlaplus-bugs]: https://github.com/toddlipcon/tlaplus-bugs/tree/main/bugs
[enabled]: ../../conformance/enabled-apalache-unsupported.md
[generators]: ../architecture/ir-generators.md
[adr-0015]: 0015-diff-linked-libraries.md
[adr-0016]: 0016-metamorphic-testing.md
[adr-0027]: 0027-temporal-metamorphic-testing.md
[adr-0030]: 0030-temporal-operator-budget.md
[adr-0033]: 0033-generic-checker.md
