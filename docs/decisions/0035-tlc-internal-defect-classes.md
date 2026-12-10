# 0035: Rules and libraries for TLC-internal defect classes

**Authors:** Igor Konnov and Claude

**Status:** Proposed

**Date:** 2026-12-10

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
