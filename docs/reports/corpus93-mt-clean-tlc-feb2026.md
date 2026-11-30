# corpus93: a metamorphic mutation campaign against the TLC of February 2026

This report records what corpus93 found. corpus93 is an `mt` campaign
([ADR 0016](../decisions/0016-metamorphic-testing.md),
[ADR 0027](../decisions/0027-temporal-metamorphic-testing.md)) with the mutator
([ADR 0010](../decisions/0010-mutation.md)) and the recursion library
([Recursive operators](../manual/recursive-operators.md)). It adopts the elite
entries of [corpus91](corpus91-mut-clean-tlc-feb2026.md) and runs TLC `7e64fd0`
(2026-02-23). Its configuration names Apalache 0.63.0, the latest release, but
the campaign runs TLC alone (`checkers = ["tlc"]`). The metamorphic oracle
compares TLC with itself on two equivalent specifications. The report groups the
TLC issues into three categories:

1. previously known issues that the campaign triggered on the old TLC;
2. previously unknown issues triggered on the old TLC;
3. previously unknown issues that reproduce on the latest TLC, `40a7882`
   (tla2tools `1.8.0-20261128.005548-131`), the head of tlaplus/tlaplus
   `master` on 2026-11-30.

For every issue it gives the entries found by pure PBT, by adoption and by
mutants (see [§4](#4-pbt-adoption-and-mutants)). "Known" means recorded in
[`findings/`](../../findings/) or [`conformance/`](../../conformance/) at FuzzTLA
`1397e7b5`: 102 findings (64 open, 38 closed) and 53 conformance reports. The
issues of the [corpus87](corpus87-pbt-clean-tlc-feb2026.md),
[corpus88](corpus88-pbt-clean-tlc-feb2026.md) and
[corpus91](corpus91-mut-clean-tlc-feb2026.md) reports also count as known.

## Summary

- **Known issues (category 1).** The campaign reproduced 12 TLC findings, two
  of them closed, and 26 conformance reports.
  - [`tlc-014`](../../findings/TLC/tlc-014.md) (closed, 4,417 entries) is a
    spurious violation of a property with a negated temporal subformula. It
    accounts for 84% of the 5,253 metamorphic violations, and in all but 2 of
    them the violated side is the rewrite.
  - [`tlc-008`](../../findings/TLC/tlc-008.md) (closed, 744 entries) is an
    evaluation error in an eventuality that exits with status 0. It accounts for
    the remaining violations, apart from the 92 of issue 2c below.
  - The issues of the earlier reports recur: a Boolean state variable as
    `PROPERTY` (268), `ENABLED` over an unassigned primed variable (46), the
    rejected negation of an action or fairness formula (133), and the stack
    overflow of a recursive operator in a liveness property (174).
- **Previously unknown issues on the old TLC (category 2).** Three issues, all
  fixed upstream.
  - **2a.** TLC rejects an action formula in an `IF` branch whose guard it can
    evaluate without a state (5 entries). Fixed by `4ba7d8811`.
  - **2b.** TLC stops with error 1000 on an evaluation error in the `IF` branch
    that a constant guard does not select (122 entries). The triager files them
    under [`tlc-009`](../../findings/TLC/tlc-009.md). Fixed by `4ba7d8811`.
  - **2c.** TLC reports a finite counterexample to a valid property when the
    negated property has fairness-like conditions, as for `<>TRUE => <>[]TRUE`
    (92 entries). This is tlaplus/tlaplus
    [#790](https://github.com/tlaplus/tlaplus/issues/790), fixed by
    `01cac36a8`.
- **The latest TLC (category 3).** No metamorphic violation reproduces on
  `40a7882`. One previously unknown issue does,
  [`tlc-025`](../../findings/TLC/tlc-025.md): TLC's liveness translation
  evaluates every constant operand of `/\`, `\/` and of an `IF` with a
  state-level guard. An operand that ordinary evaluation never reaches can
  therefore stop TLC with error 1000. Examples are
  `<>(IF x > 5 THEN Head(<<>>) = 1 ELSE x = 3)` and `[]FALSE ~> (Head(<<>>) = 1)`.
  At least 5 entries show it on `40a7882`. Issue 2b is the case of a constant
  guard, which `4ba7d8811` fixed.
- **PBT, adoption and mutants.** 74.6% of the 200,000 inputs are mutants,
  25.1% are adopted corpus91 entries with fresh rewrites, and 0.25% are PBT
  inputs. Adopted entries are over-represented in the temporal verdict defects:
  `tlc-014` (55%), the negation crashes (72%) and #790 (53%). Mutants dominate
  the evaluation errors: 94% of the TLC failures and 92% of the `tlc-009`
  crashes.

## Setup

| Item | Value |
|---|---|
| Technique, kind | `mt`, `module`, with the mutator: `feedback_ratio = 0.75`, `max_edits = 5`, `generation_size = 1000` |
| Base corpus | `../corpus91`, `adopt_ratio = 0.5`. 97.5% of corpus91's `04quality-pass` entries are themselves mutants |
| Rules | `Rewrites` and `TemporalRewrites`, with `SFDef` and `WFDef` enabled at weight 1 (corpus88 disabled them); `max_rewrites = 16`, `max_rewrite_depth = 4`, `max_rewrite_growth = 2`, `max_rewrite_temporal_operators = 16` |
| Library | the recursion library of corpus91, `link = "diff"` |
| Checkers | `tlc` (1 worker) only; no `apalache`, no `tlcn` |
| Known-defect quarantine | none (`known_defects = []`) |
| Generator | as corpus91: `max_steps = 5`, `max_variables = 3`, `integer_literals = "boundary"`; `always`, `eventually`, `leads_to` and `enum_set` weighted ×16, `name` ×8 |
| TLC in the corpus | `tools/tla2tools.jar`, tlaplus/tlaplus `7e64fd0`, the JAR of corpus87 and corpus91 |
| Reference TLC | tlaplus/tlaplus `40a7882` (tla2tools `1.8.0-20261128.005548-131`), 306 commits after `7e64fd0` |
| Apalache | `tools/apalache.jar`, Apalache 0.63.0 (`67b8ec69`), the JAR of corpus91; not run |
| FuzzTLA | `1397e7b5`, used to render and match the entries. Its main code equals that of the JAR that rendered them; the corpus does not record the commit that ran it |
| Run | 2026-11-28 08:24 to 2026-11-30 15:33 UTC, 200 generations, stopped at `max_entries = 200000` |

| Directory | Entries | PBT | Adopted | Mutants |
|---|---:|---:|---:|---:|
| `01parser-fail` | 2 | 0 | 0 | 2 |
| `02tlc-crash` | 6,448 | 17 | 1,643 | 4,788 |
| `03aggregator-fail` | 5,253 | 4 | 2,687 | 2,562 |
| `04quality-fail` | 176,354 | 468 | 43,071 | 132,815 |
| `04quality-pass` | 11,943 | 11 | 2,849 | 9,083 |
| all inputs | 200,000 | 500 | 50,250 | 149,250 |

With one checker, a TLC failure is an agreeing result, and the oracle passes it
([ADR 0016](../decisions/0016-metamorphic-testing.md) §4). The 33,896 TLC
failures therefore sit in `04quality-fail`, and `02tlc-fail` is empty. Every
`03aggregator-fail` entry is a TLC counterexample: the relation run or the two
property runs disagree.

## 1. Previously known issues triggered on the old TLC

### 1.1. TLC findings

| Finding | State | Entries | PBT | Adopted | Mutants | Stage | Attribution | On `40a7882` |
|---|---|---:|---:|---:|---:|---|---|---|
| [`tlc-014`](../../findings/TLC/tlc-014.md) | closed | 4,417 | 4 | 2,408 | 2,005 | aggregator | all rerun, fix commit | fixed: 4,269 pass, 99 exit 75, 28 exit 255, 21 time out |
| [`tlc-009`](../../findings/TLC/tlc-009.md) | open | 1,323 | 2 | 98 | 1,223 | TLC crash | triager; all rerun | reproduces: 1,317 error 1000, 5 exit 255, 1 exit 75 |
| [`tlc-002`](../../findings/TLC/tlc-002.md) | open | 778 | 4 | 25 | 749 | TLC crash | triager; all rerun | reproduces in all 778 |
| [`tlc-010`](../../findings/TLC/tlc-010.md) | open | 772 | 3 | 180 | 589 | TLC crash | triager; all rerun | 764 exit 255, 7 exit 75, 1 pass |
| [`tlc-008`](../../findings/TLC/tlc-008.md) | closed | 744 | 0 | 230 | 514 | aggregator | all rerun | fixed: 712 exit 255 as in `tlc-009`, 17 violation on both sides, 12 exit 75, 3 exit 150 |
| [`tlc-performance-003`](../../findings/tlc-performance/tlc-performance-003.md) | open | 201 | 0 | 85 | 116 | TLC crash, timeout | triager; all rerun | 132 exceed 60 s |
| [`tlc-performance-001`](../../findings/tlc-performance/tlc-performance-001.md) | open | 45 | 0 | 11 | 34 | TLC crash | triager; all rerun | 11 overflow on both versions |
| [`tlc-003`](../../findings/TLC/tlc-003.md) | open | 13 | 0 | 0 | 13 | TLC crash | triager; all rerun | reproduces in all 13 |
| [`tlc-019`](../../findings/TLC/tlc-019.md) | open | 5 | 0 | 0 | 5 | TLC crash | triager (3), diagnostic (2) | not reproduced on either version |
| [`tlc-012`](../../findings/TLC/tlc-012.md) | open | 4 | 0 | 0 | 4 | TLC fail | triager; all rerun | 2 print the `WF_v(A)` message; 2 fail earlier |
| [`tlc-015`](../../findings/TLC/tlc-015.md) | open | 3 | 0 | 0 | 3 | TLC fail, exit 150 | shape; all rerun | reproduces in all 3 |
| [`tlc-013`](../../findings/TLC/tlc-013.md) | open | 2 | 0 | 0 | 2 | TLC crash | shape | reproduces in both |

- **`tlc-014`.** `7e64fd0` reports a temporal violation on one side, and the
  other side passes. On 4,415 entries the violated side is the rewrite. Rules
  such as `DoubleNeg` (applied in 3,496 of the 5,253 violations),
  `AlwaysAsNotEventually` and `EventuallyAsNotAlways` negate temporal
  subformulas. Examples are
  `~(<>(~([](<>TRUE))))` against `[]([](<>TRUE))` (`c094a845`) and
  `[](~(~(FALSE ~> var0)))` against `[](FALSE ~> var0)` (`94ff0e10`). The first
  is valid; `7e64fd0` reports a violation with exit 12, and `40a7882` passes. A
  random sample of 300 of the 4,509 entries without an evaluation error was
  rerun on `7e64fd0` with the `tlc2.tool.liveness` package of chosen commits.
  The package of `4260e4712` ("Normalize temporal negations") fixes 289 of
  them, and the package of its parent `35d40c91a` fixes none. The other 11 are
  issue 2c. Over all 4,509 entries, the violated property run was rerun with
  the package of `01cac36a8`. It passes in 92 entries, which are issue 2c, and
  still fails in the other 4,417. With the package of `4260e4712`, none of
  these 4,417 runs reports a violation: 4,369 pass, 26 report an evaluation
  error and 22 time out. On `40a7882`, 99 entries report an
  evaluation error that the spurious verdict had outranked, as in corpus88. Of the 21
  timeouts, 15 still run after 300 s. A thread dump of one shows tableau
  construction (`TBPar.member`), as in `tlc-performance-003`.
- **`tlc-008`.** A property run prints an evaluation error and exits 0, and
  the other side reports a violation. The partial operators are the usual ones:
  a tuple index out of range (185), `CHOOSE` without a witness (167), a
  function outside its domain (167), and `CASE` without a true guard (141). On
  `40a7882`, 712 entries exit 255 in the failing property run. In 17, both
  sides report the violation. The 3 entries with exit 150 meet the `ENABLED`
  class of [§1.3](#13-issues-of-the-corpus87-corpus88-and-corpus91-reports).
- **`tlc-009`.** The triager attributes 1,450 crashes, but 122 of them are
  issue 2b, and 5 are [`tlc-025`](../../findings/TLC/tlc-025.md). The remaining 1,323 are the
  finding. 1,317 of them fail with error 1000 on `40a7882`.
- **`tlc-010`.** On `40a7882`, 590 entries print "TLC threw an unexpected
  exception" and 174 an evaluation error, all with exit 255.
- **`tlc-performance-003`.** All 201 are timeouts whose thread is in tableau
  construction. On this host, 69 finish on `40a7882` within 60 s.
- **`tlc-performance-001`.** The triager labels 219 stack overflows with this
  finding. 174 are the corpus91 recursion overflow
  ([§1.3](#13-issues-of-the-corpus87-corpus88-and-corpus91-reports)). Of the
  other 45, 11 overflow on both versions with a 1 MB stack, the default of the
  corpus host. They recurse through `SeqReverse`, `SeqFlatten` or folds in the
  relation run, and 3 of them checked with a 16 MB stack pass. 33 do not
  overflow on this host, and 1 overflows only on `40a7882`.
- **`tlc-019`.** The 5 workers ran out of stack while reconstructing a
  liveness counterexample. On this aarch64 host, both versions report the
  violation with a 1 MB stack.
- **`tlc-015`.** In `3d068660`, `1589f2b8` and `3165b9f6`, a fold in `Prop`
  passes `step` under `*` to a recursive library operator, such as
  `IntIsEven(IntFibFun(step) * 1)`. Both versions report "the identifier step
  is either undefined", exit 151. The worker stored exit 150.
- **`tlc-013`.** `7aa3dfbe` and `c9ad3cbb` put a label directly on
  `[][A]_v`. Both versions report "must be of forms".

The open crash findings were attributed by the triager from the stored
diagnostic and rerun on `40a7882` in the run that crashed.

### 1.2. Conformance reports

| Count | PBT | Adopted | Mutants | Stage | Cause | Class |
|---:|---:|---:|---:|---|---|---|
| 2,861 | 8 | 1,086 | 1,767 | TLC crash | "must be of forms" (2,443) or "cannot handle" (418), with the same diagnostic on `40a7882`. Every one matches a TLC temporal signature of `all-defects.toml`; 794 also match a signature of `tlc-011` or `tlc-023` | [tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md) |
| 19 | 0 | 8 | 11 | TLC fail, exit 75 | "Evaluating action property … failed" or "Evaluating invariant … failed", followed by `CASE` without a true guard, a function outside its domain or a tuple index out of range, on both versions | the partial-operator reports below; the triager's patterns do not expect the prefix |

The 3,001 temporal-formula crashes include the 133 negations of
[§1.3](#13-issues-of-the-corpus87-corpus88-and-corpus91-reports), the 5 entries
of issue 2a and the 2 `tlc-013` entries.

The triager attribution of the 33,896 TLC failures:

| Document | Entries | PBT | Adopted | Mutants |
|---|---:|---:|---:|---:|
| [function-application-outside-domain](../../conformance/function-application-outside-domain.md) | 11,031 | 125 | 744 | 10,162 |
| [choose-without-witness](../../conformance/choose-without-witness.md) | 9,629 | 87 | 472 | 9,070 |
| [case-without-matching-arm](../../conformance/case-without-matching-arm.md) | 8,176 | 74 | 413 | 7,689 |
| [constant-property-tlc-rejects](../../conformance/constant-property-tlc-rejects.md) | 1,332 | 7 | 9 | 1,316 |
| [integer-outside-tlc-range](../../conformance/integer-outside-tlc-range.md) | 564 | 21 | 14 | 529 |
| [subseq-outside-domain](../../conformance/subseq-outside-domain.md) | 541 | 3 | 66 | 472 |
| [head-of-empty-sequence](../../conformance/head-of-empty-sequence.md) | 517 | 12 | 39 | 466 |
| [finite-set-containing-infinite-set](../../conformance/finite-set-containing-infinite-set.md) | 514 | 5 | 12 | 497 |
| [non-enumerable-initial-assignment](../../conformance/non-enumerable-initial-assignment.md) | 222 | 0 | 0 | 222 |
| [modulo-nonpositive-divisor](../../conformance/modulo-nonpositive-divisor.md) | 158 | 0 | 8 | 150 |
| [division-by-zero-tlc-fails](../../conformance/division-by-zero-tlc-fails.md) | 153 | 0 | 11 | 142 |
| [quantification-over-infinite-set](../../conformance/quantification-over-infinite-set.md) | 145 | 0 | 2 | 143 |
| [choose-over-infinite-set](../../conformance/choose-over-infinite-set.md) | 128 | 1 | 7 | 120 |
| [tail-of-empty-sequence](../../conformance/tail-of-empty-sequence.md) | 123 | 0 | 3 | 120 |
| [zero-power-zero-tlc-fails](../../conformance/zero-power-zero-tlc-fails.md) | 81 | 0 | 2 | 79 |
| [function-over-infinite-domain](../../conformance/function-over-infinite-domain.md) | 74 | 0 | 3 | 71 |
| [union-containing-infinite-set](../../conformance/union-containing-infinite-set.md) | 51 | 0 | 1 | 50 |
| [infinite-set-as-state-value](../../conformance/infinite-set-as-state-value.md) | 38 | 0 | 0 | 38 |
| [infinite-set-as-membership-element](../../conformance/infinite-set-as-membership-element.md) | 30 | 0 | 2 | 28 |
| [difference-with-infinite-set](../../conformance/difference-with-infinite-set.md) | 13 | 0 | 0 | 13 |
| [subset-test-over-infinite-set](../../conformance/subset-test-over-infinite-set.md) | 12 | 0 | 0 | 12 |
| [filter-over-infinite-set](../../conformance/filter-over-infinite-set.md) | 9 | 0 | 0 | 9 |
| [cardinality-of-infinite-set](../../conformance/cardinality-of-infinite-set.md) | 5 | 0 | 0 | 5 |
| [negative-exponent-tlc-fails](../../conformance/negative-exponent-tlc-fails.md) | 5 | 0 | 1 | 4 |
| [cartesian-product-with-infinite-set](../../conformance/cartesian-product-with-infinite-set.md) | 4 | 0 | 0 | 4 |

The triager also attributes 46 TLC failures to the closed
[`apalache-printer-008`](../../findings/apalache-printer/apalache-printer-008.md)
and 1 to [`apalache-bmc-007`](../../findings/apalache-bmc/apalache-bmc-007.md).
The 46 are the `ENABLED` class of §1.3. The other failures that it leaves `NEW`
are the 268 Boolean-variable properties of §1.3, the 19 entries of §1.2 and the
3 `tlc-015` entries.

### 1.3. Issues of the corpus87, corpus88 and corpus91 reports

| Count | PBT | Adopted | Mutants | Stage | Cause | `40a7882` | Upstream |
|---:|---:|---:|---:|---|---|---|---|
| 268 | 5 | 0 | 263 | TLC fail, exit 150 | `PROPERTY` whose body is a Boolean state variable: "The operator var0, which equals …, cannot be used as a property" (corpus87) | gets past the property in all 268: 257 agree, 5 exit 75, 4 exit 255, 2 time out | `72a0c291`, [#715](https://github.com/tlaplus/tlaplus/issues/715) |
| 174 | 0 | 15 | 159 | TLC crash | `StackOverflowError` of a `RECURSIVE` operator, the library's `IntIsEven`, in a liveness property (corpus91) | no overflow in all 174 | `4daa15584` |
| 133 | 0 | 96 | 37 | TLC crash | a negated temporal formula with an action or fairness condition, such as `<>(([]<><<A>>_v) => FALSE)`: "must be of forms" (corpus88) | checks the property: 90 pass, 38 violation, 5 evaluation error | `4260e4712` |
| 46 | 0 | 0 | 46 | TLC fail, exit 75 | `ENABLED` over a primed variable that no conjunct has assigned: "the identifier step (or `varN`) is either undefined" (corpus87) | reproduces in 42; 4 fail earlier with another evaluation error, on both versions | none |

The 133 negations and the 174 overflows were attributed by rerunning them on
`7e64fd0` with the liveness package of the fixing commit and of its parent. The
property `<>(([]<><<x' > x>>_x) => FALSE)` reproduces the negation class:
`7e64fd0` rejects it, and `40a7882` passes. No entry of corpus93 is an
operator argument as `PROPERTY`, the other corpus87 class.

## 2. Previously unknown issues triggered on the old TLC

| Issue | Count | PBT | Adopted | Mutants | Stage | Cause | `40a7882` | Upstream fix |
|---|---:|---:|---:|---:|---|---|---|---|
| 2a | 5 | 0 | 3 | 2 | TLC crash | an action formula in a branch of an `IF` whose guard evaluates without a state: "must be of forms" | checks the property; both sides agree in all 5 | `4ba7d8811` (2026-05-18) |
| 2b | 122 | 0 | 43 | 79 | TLC crash | an evaluation error in the `IF` branch that a guard evaluating without a state does not select: error 1000 | checks the property; both sides agree in all 122 (79 violation, 43 pass) | `4ba7d8811` |
| 2c | 92 | 0 | 49 | 43 | aggregator | a finite counterexample to a valid property whose negation has a liveness condition, exit 12 | 89 pass, 3 exit 75 | `01cac36a8` (2026-03-13), [#790](https://github.com/tlaplus/tlaplus/issues/790), [#1037](https://github.com/tlaplus/tlaplus/issues/1037) |

All three issues are new to this repository, not to TLC's maintainers. Each
attribution reran the entries on `7e64fd0` with the `tlc2.tool.liveness`
package of the fixing commit and of its parent.

The examples use this module with `SPECIFICATION Spec` and `PROPERTY Prop`:

```tla
---- MODULE M ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == (x < 3 /\ x' = x + 1) \/ UNCHANGED x
Spec == Init /\ [][Next]_x
Prop == ...
====
```

| Issue | `Prop` | `7e64fd0` | `40a7882` |
|---|---|---|---|
| 2a | `<>(IF (LET F(v) == FALSE IN F(x)) THEN []<><<x' > x>>_x ELSE FALSE)` | "must be of forms", exit 255 | violation, correct |
| 2a | `<>(IF x > 5 THEN []<><<x' > x>>_x ELSE FALSE)` | "must be of forms", exit 255 | the same |
| 2b | `<>(IF FALSE THEN Head(<<>>) = 1 ELSE x = 3)` | error 1000, exit 255 | violation, correct |
| 2c | `<>TRUE => <>[]TRUE` | violation, exit 12 | pass, correct |

- **2a.** `Liveness.astToLive` of `7e64fd0` translates both branches of an
  `IF` and the guard as a state predicate, and an action formula then remains in
  a form TLC does not accept. `4ba7d8811` ("Allow RECURSIVE operators to define
  liveness properties") first evaluates the guard without a state and, if that
  succeeds, translates only the selected branch. A guard that reads a variable
  only in an unevaluated position, as `LET F(v) == FALSE IN F(x)` or
  `CASE TRUE -> FALSE [] OTHER -> x > 5`, now selects a branch. A guard that
  needs the state still yields "must be of forms" (second row), which
  [tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md)
  records as a limit. In `5a9f51a3`, the guard is
  `CASE TRUE -> FALSE [] OTHER -> (LET … IN FALSE)`.
- **2b.** The same commit stops `7e64fd0` from translating, and so evaluating,
  the branch that a constant guard does not select. All 122 entries contain an
  `IF` whose guard evaluates without a state. `tlc-009` records error 1000 for an
  evaluation that fails in every state. In these entries no reachable state
  needs the failing expression. With the liveness package of `4ba7d8811`,
  `7e64fd0` checks all 122, and with that of its parent `a9c86f258` it fails on
  all 122.
- **2c.** When the tableau reaches an accepting node during state exploration,
  `7e64fd0` reports a safety counterexample without checking the possible error
  model of the negated property. `01cac36a8` reports it only when that model is
  empty. In corpus93 the properties carry no fairness, and the condition comes
  from the negated property itself, as in
  `([](… /\ <>(<>TRUE)) \/ [](<>TRUE)) \/ (<>TRUE /\ <>(~(<>TRUE)))`
  (`8af785b8`), which is valid. 84 of the 92 violated sides are rewrites. Every
  violated run exits 12, but exit 12 does not identify the issue: 1,081 of the
  4,509 verdict differences exit 12, and 60 of the 289 sampled `tlc-014`
  entries do.

## 3. The latest TLC

None of the 5,253 metamorphic violations reproduces on `40a7882`: it reports no
property-verdict difference and no relation-run counterexample. The reruns cover
the following entries:

- every aggregator entry (5,253), on both versions;
- every TLC failure left `NEW` or attributed to `tlc-012` or
  `apalache-printer-008` (340), on both versions;
- every TLC crash (6,448), on `40a7882`, in the run named by the stored
  diagnostic; and 353 of them on `7e64fd0` as well.

`40a7882` gets past the property check in 138 of the 3,001 temporal-formula
crashes (133 of §1.3, 5 of issue 2a). The other diagnostics of §1 recur.

One previously unknown issue reproduces on `40a7882`.

**3a. The liveness translation evaluates constant operands that ordinary
evaluation does not reach** ([`tlc-025`](../../findings/TLC/tlc-025.md)). `Liveness.astToLive` translates each operand of
`/\` and `\/`, and the guard and both branches of an `IF` whose guard needs
the state. A constant-level operand is evaluated at once with
`tool.eval(expr, con, TLCState.Empty)`. An evaluation error there escapes as
error 1000 before TLC computes the initial states, as in `tlc-009`. Ordinary
evaluation is lazy: `FALSE /\ e` and `IF g THEN e ELSE f` never evaluate `e`
when the first operand is false or no state satisfies `g`. The same predicates
under `[]`, in an invariant, or in a `CASE` arm are checked without error.

With the module of §2:

| Fairness in `Spec` | `Prop` | `7e64fd0` and `40a7882` | Expected |
|---|---|---|---|
| `WF_x(Next)` | `<>(IF x > 5 THEN Head(<<>>) = 1 ELSE x = 3)` | error 1000, exit 255 | pass |
| none | `<>(IF x > 5 THEN Head(<<>>) = 1 ELSE x = 3)` | error 1000, exit 255 | violation |
| none | `<>(FALSE /\ Head(<<>>) = 1)` | error 1000, exit 255 | violation |
| none | `[]FALSE ~> (Head(<<>>) = 1)` | error 1000, exit 255 | pass |
| `WF_x(Next)` | `<>((x > 5 /\ Head(<<>>) = 1) \/ x = 3)` | error 1000, exit 255 | pass |
| `WF_x(Next)` | `<>(CASE x > 5 -> Head(<<>>) = 1 [] OTHER -> x = 3)` | pass | pass |
| none | `[](IF x > 5 THEN Head(<<>>) = 1 ELSE x <= 3)` | pass | pass |

`x` never exceeds 3, so `Head(<<>>)` is never needed. In the first row TLC
gives no verdict for a property that holds. `tlc-009` covers a constant
eventuality that fails whenever it is evaluated; there, only the exit status
is wrong. Issue 2b is the case of a constant guard, which `4ba7d8811` fixed;
the state-level guard and the conjunction remain.

At least 5 entries of corpus93 show the issue on `40a7882`, all mutants:
`f1f463bf`, `e6165212`, `b254b971`, `07f55871` and `72bb1c99`. Each `Prop` has
the form `[]FALSE ~> Q`, optionally labeled, and its only partial operator lies
in `Q`, such as `[ … |-> FALSE ][ Variant("Tag4", …) ]` in `07f55871`. Since
`[]FALSE` holds in no state, the property is valid, and `Q` is never needed.
The share of this issue among the other 1,317 error-1000 crashes was not
determined. A probe build of `40a7882` that keeps a failing constant operand as
a state predicate turns 61 of the 1,322 error-1000 crashes into verdicts,
among them the 5 above. It is not a sound oracle: it
also passes `(SeqFlatten(<<>>))[1][1] ~> FALSE` (`91a1ed55`), whose operand
every state needs.

No upstream issue reports 3a. tlaplus/tlaplus
[#614](https://github.com/tlaplus/tlaplus/issues/614) is its state-level counterpart:
TLC evaluates the consequent of `~>` in states that the antecedent rules out. It
still reproduces on `40a7882`.

## 4. PBT, adoption and mutants

An entry has one of three origins:

- **PBT.** No `gen.parent`: the generator decoded it from fresh random bytes.
  All 500 are in generation 0.
- **Adopted.** `gen.operators = ["adopt"]`: a corpus91 `04quality-pass` entry,
  unchanged, with a fresh random rewrite payload
  ([ADR 0016](../decisions/0016-metamorphic-testing.md) §6). 97.5% of those
  corpus91 entries are mutants themselves.
- **Mutant.** Up to 5 byte edits of a corpus93 `04quality-pass` entry, base and
  rewrite payload alike.

Pure PBT therefore found little: 500 inputs in total, and 39 PBT-rooted entries
among the 11,991 crashes, violations and unexplained failures. 11,858 of those
descend from an adopted corpus91 mutant, and 94 from an adopted corpus91 PBT
entry.

| Issue | Category | Entries | PBT | Adopted | Mutants | Adopted share |
|---|---|---:|---:|---:|---:|---:|
| all inputs | — | 200,000 | 500 | 50,250 | 149,250 | 25% |
| [`tlc-014`](../../findings/TLC/tlc-014.md) | 1 | 4,417 | 4 | 2,408 | 2,005 | 55% |
| [`tlc-009`](../../findings/TLC/tlc-009.md) | 1 | 1,323 | 2 | 98 | 1,223 | 7% |
| [`tlc-002`](../../findings/TLC/tlc-002.md) | 1 | 778 | 4 | 25 | 749 | 3% |
| [`tlc-010`](../../findings/TLC/tlc-010.md) | 1 | 772 | 3 | 180 | 589 | 23% |
| [`tlc-008`](../../findings/TLC/tlc-008.md) | 1 | 744 | 0 | 230 | 514 | 31% |
| [`tlc-performance-003`](../../findings/tlc-performance/tlc-performance-003.md) | 1 | 201 | 0 | 85 | 116 | 42% |
| [`tlc-performance-001`](../../findings/tlc-performance/tlc-performance-001.md) | 1 | 45 | 0 | 11 | 34 | 24% |
| [`tlc-003`](../../findings/TLC/tlc-003.md), [`tlc-019`](../../findings/TLC/tlc-019.md), [`tlc-012`](../../findings/TLC/tlc-012.md), [`tlc-015`](../../findings/TLC/tlc-015.md), [`tlc-013`](../../findings/TLC/tlc-013.md) | 1 | 27 | 0 | 0 | 27 | 0% |
| [tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md) | 1 | 2,861 | 8 | 1,086 | 1,767 | 38% |
| TLC failures, conformance reports | 1 | 33,574 | 335 | 1,817 | 31,422 | 5% |
| Boolean variable as `PROPERTY` (corpus87) | 1 | 268 | 5 | 0 | 263 | 0% |
| recursion overflow in liveness (corpus91) | 1 | 174 | 0 | 15 | 159 | 9% |
| negated action or fairness formula (corpus88) | 1 | 133 | 0 | 96 | 37 | 72% |
| `ENABLED` over an unassigned primed variable (corpus87) | 1 | 46 | 0 | 0 | 46 | 0% |
| 2a: action formula under an evaluable `IF` guard | 2 | 5 | 0 | 3 | 2 | — |
| 2b: error in an unselected `IF` branch | 2 | 122 | 0 | 43 | 79 | 35% |
| 2c: finite counterexample, #790 | 2 | 92 | 0 | 49 | 43 | 53% |
| 3a: eager constant operands in liveness, [`tlc-025`](../../findings/TLC/tlc-025.md) | 3 | ≥5 | 0 | 0 | 5 | — |

Observations:

- **The rewrite payload triggers the temporal verdict defects.** An adopted
  entry is a corpus91 base on which TLC and Apalache agreed, with a fresh
  rewrite. Adopted entries are 25% of the inputs, but 55% of `tlc-014`, 72% of
  the negation crashes and 53% of #790. In 4,415 of the 4,417 `tlc-014` entries
  and 84 of the 92 #790 entries, the violated side is the rewrite.
- **Mutants dominate the evaluation errors.** They are 94% of the TLC
  failures, 92% of `tlc-009`, 96% of `tlc-002`, and 263 of the 268
  Boolean-variable properties, against a 75% baseline. Byte edits break the
  partial operators of a base that had been well defined.
- **Rare classes come from mutants.** Every entry of the TLC findings with
  fewer than 30 entries, of the `ENABLED` class and of issue 3a is a mutant.
- **Pure PBT contributes little in an `mt` campaign.** Its 500 inputs found
  335 conformance failures, 5 Boolean-variable properties, 4 `tlc-014` entries,
  8 temporal-formula crashes and 9 crashes of `tlc-002`, `tlc-009` and
  `tlc-010`, but none of the category 2 or 3 issues.

## Outside the three categories

- **Parser failures.** Both are mutants whose specification SANY rejects with
  "Label … must contain formal parameter", on both versions. `71f0a127` matches
  `printer-nested-case-arm`
  ([`apalache-printer-009`](../../findings/apalache-printer/apalache-printer-009.md)).
  `c068bb59` has the label in the arm of a `CASE` inside `SubSeq`, which the
  signature does not match.
- **Timeouts.** The triager labels 8 TLC crashes `TIMEOUT`, apart from those of
  `tlc-performance-003`: sorting large sets (4) or exploring the liveness graph.
  On `40a7882`, 4 report an evaluation error, 2 time out again, 1 passes and 1
  reports a violation.
- **Heap.** In `c7313b4e`, the TLC worker ran out of heap; both versions report
  "Out Of Memory. There are probably too many initial states" with 1 GB.

## Known TLC issues that corpus93 did not trigger

| Finding | Reason, where evident |
|---|---|
| [`tlc-020`](../../findings/TLC/tlc-020.md) (closed) | Needs several workers; the corpus has no `tlcn` stage |
| [`tlc-016`](../../findings/TLC/tlc-016.md), [`tlc-017`](../../findings/TLC/tlc-017.md) (closed) | Community Modules overrides; the corpus links only the recursion library |
| [`tlc-024`](../../findings/TLC/tlc-024.md) | Found by counterexample replay, which `mt` does not support |
| [`sany-003`](../../findings/SANY/sany-003.md) | A SANY regression of tlaplus `0a20a0b` (2026-10-02), newer than `7e64fd0` |
| [`tlc-011`](../../findings/TLC/tlc-011.md), [`tlc-023`](../../findings/TLC/tlc-023.md) | Not separated from the temporal-formula crashes, which print the same diagnostics |
| [`tlc-018`](../../findings/TLC/tlc-018.md) | The one heap exhaustion is not preceded by an evaluation error |
| [`tlc-001`](../../findings/TLC/tlc-001.md), [`tlc-004`](../../findings/TLC/tlc-004.md), [`tlc-005`](../../findings/TLC/tlc-005.md), [`tlc-006`](../../findings/TLC/tlc-006.md), [`tlc-007`](../../findings/TLC/tlc-007.md), [`tlc-021`](../../findings/TLC/tlc-021.md), [`tlc-022`](../../findings/TLC/tlc-022.md) (closed), [`sany-001`](../../findings/SANY/sany-001.md) (closed), [`sany-002`](../../findings/SANY/sany-002.md), [`sany-004`](../../findings/SANY/sany-004.md) | No entry with their diagnostic or verdict pattern |

## Method

- **Triage.** `script/triager.py` refuses corpus93: it requires two checker
  results in every aggregator entry. Its crash classifier (`classify`) and its
  failure classifier (`classify_fail`) were applied directly to the
  `02tlc-crash` entries and to the TLC failures in `04quality-fail`. The
  aggregator entries were classified by reruns. No signature was changed.
- **Origin.** `gen.parent` and `gen.operators` of each entry give its origin.
  Roots were followed through `gen.parent` within corpus93 and into corpus91.
- **Rendering and matching.** 12,043 entries were decoded and rendered in
  eight JVMs with FuzzTLA `1397e7b5` and matched against
  `signatures/all-defects.toml`: every aggregator entry, every crash, both
  parser failures, and the TLC failures that the triager leaves `NEW` or
  attributes to `tlc-012` or `apalache-printer-008`.
- **Reruns.** Each rerun replays the TLC stage of
  [ADR 0027](../decisions/0027-temporal-metamorphic-testing.md) §4: the relation
  run, then `Spec |= Prop` and `SpecC |= PropC`, folded as the stage does. Every
  run used `-workers 1 -deadlock -fp 12 -seed -3297553522599442789
  -noGenerateSpecTE`, the corpus's seeds, with `-Xmx1024m`, `-Xss1m`, the
  recursion library on `TLA-Library` and a 60 s limit. The runs that exceeded
  60 s on `40a7882` were repeated with 300 s. Crashes were rerun in the run that
  the stored diagnostic names. The reruns ran on aarch64; the corpus ran on
  amd64.
- **Upstream fixes.** The `tlc2.tool.liveness` package of each candidate commit
  between `7e64fd0` and `40a7882` was compiled against the `7e64fd0` JAR and put
  before it on the class path. The package of `7e64fd0` itself reproduces every
  rerun violation. A fix commit is the first whose package changes the outcome,
  confirmed with its parent and with the minimal properties above. The
  `tlc-014` attribution reran every violated property run with the package
  of `01cac36a8`, and the remaining 4,417 with that of `4260e4712`. Issues 2a
  and 2b used all their entries.
- **Issue 3a.** The root cause was read from `Liveness.java` at `40a7882`, and
  the minimal properties were run on both versions. The corpus entries were
  identified by the shape `[]FALSE ~> Q`.
