# corpus94-manyan: a pbt campaign of TLC against Manyan v0.19.1

This report records what corpus94-manyan found. corpus94-manyan is a `pbt` campaign of
250,000 `module` entries that runs TLC `40a7882` against Manyan `v0.19.1` as the generic
checker ([ADR 0033](../decisions/0033-generic-checker.md)). It repeats
[corpus89-manyan](corpus89-manyan-pbt.md) after Manyan `v0.18.0` fixed `manyan-001` to
`manyan-014`. The report covers both tools:
1. Manyan's disagreements with TLC, new and known;
2. TLC's failures, and whether any of them is new.

"Known" means recorded in [`findings/`](../../findings/) or
[`conformance/`](../../conformance/) at FuzzTLA `eac7b85c`, or in an earlier triage report.

## Summary

- **One verdict disagreement.** In `abd1778d`, TLC reports that `[][FALSE]_v` is violated,
  and Manyan passes. It is `manyan-018`. In every other failing entry, at least one tool
  failed or crashed.
- **Manyan, new.** Five defects, filed with this report as
  [`manyan-015`](../../findings/manyan/manyan-015.md) to
  [`manyan-019`](../../findings/manyan/manyan-019.md). All five reproduce on Manyan
  `8b29a2a` (after `v0.20.2`, 2026-12-01).
  - `manyan-018`, 1 entry, a soundness defect: Manyan drops the prime of a tuple or record
    selection whose element is a function of a variable. With
    `G == <<[t \in {1} |-> x]>>[1]`, `G' = G` holds on a step that changes `x`.
  - `manyan-015`, 8 entries: Manyan gives `Op(L)` the level of its operator argument `L`
    even when `Op` ignores it, and then rejects `Op(L) ~> []<><<A>>_v`, which TLC checks.
  - `manyan-016`, 3 entries: on an invariant violation from the third state on, Manyan
    reports an evaluation error in a property predicate under `[]` instead of the violation.
  - `manyan-017`, 3 entries: Manyan evaluates `Q` in `[]b ~> Q` and `[]b => Q` when `[]b`
    never holds, and reports an error on a property that holds.
  - `manyan-019`, 6 entries: a standard-module error inside a function value of the next
    state exits 255 in Manyan and 75 in TLC.
- **Manyan, known.** None of `manyan-001` to `manyan-014` recurs. Manyan neither aborted nor
  timed out; its longest run took 7 s. The 65 crashes that the triager files under
  `manyan-008` print the diagnostic that TLC prints on the same entry.
- **Manyan reproduces TLC's diagnostics.** On 10,158 entries both tools crashed, and on 9,806
  of them they printed the same error. On the 647 temporal equivalences where TLC rejects the
  property and Manyan reports an evaluation error, TLC reports the same error once
  `A <=> B` is expanded to `(A => B) /\ (B => A)`.
- **TLC.** No new TLC defect. TLC `40a7882` was the head of tlaplus/tlaplus `master` on
  2026-11-30.
  - 6,783 crashes reject a temporal formula of a documented shape
    ([tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md)), and 8
    more are the labelled `[][A]_v` of [`tlc-013`](../../findings/TLC/tlc-013.md).
  - The other crashes are the known `tlc-010` (2,824), `tlc-009` (1,777) and `tlc-002`
    (518), and single entries of `tlc-003`, `tlc-012` and `tlc-performance-001`. At least
    87 of the `tlc-009` crashes are the shape of
    [`tlc-025`](../../findings/TLC/tlc-025.md), `<>(FALSE /\ E)` with a failing constant `E`,
    and Manyan reports their counterexamples.

## Setup

| Item | Value |
|---|---|
| Technique, kind | `pbt`, `module`; `ignore = ["unbound", "exotic"]`; `always`, `eventually`, `leads_to` and `enum_set` weighted ×16, `name` ×8 |
| Generator | as corpus89-manyan: `max_steps = 5`, `max_variables = 3`, `integer_literals = "boundary"`, `max_collection_size = 8` |
| Checkers | `tlc` (1 worker, 2,048 MB) and `generic`; no `apalache`, no `tlcn`; timeouts 300 s for both |
| Known-defect quarantine | none (`known_defects = []`) |
| TLC | `tools/tla2tools.jar`, tlaplus/tlaplus `40a7882` (`40a7882d69f4d99c29b431d53345417a17812625`, tla2tools 2026-11-28) |
| Manyan | `tools/manyan-5a9b46a24045`, soasme/manyan `5a9b46a24045f397216034a3a4fb24a0e73a46d0` (`v0.19.1`, 2026-11-29), an x86-64 build; arguments `-workers 1 -deadlock -config {config} {module}`, 4 concurrent invocations |
| Apalache | not run; the corpus holds the Apalache `0.63.0` (`67b8ec69`) JAR only because `init` copies it |
| FuzzTLA | `eac7b85c`, used to render and match the entries. Its main code and libraries equal those of `5fa0cd08`, the head of `main` when the campaign started |
| Run | 2026-12-01, 2 h 40 min, until `max_entries = 250000` |

| Directory | Entries | Classified by the triager | `NEW` after triage |
|---|---:|---:|---:|
| `01parser-fail` | 57 | not read | — |
| `02tlc-crash` | 11,916 | 5,124 | 6,792 |
| `02tlc-fail` | 21 | 20 | 1 |
| `02gen-crash` | 10,191 | 65 | 10,126 |
| `02gen-fail` | 1,276 | 0 | 1,276 |
| `03aggregator-fail` | 20 | 11 | 9 |
| `02gen-counterexample`, `02gen-pass` | 305, 177 | — | — |
| `02tlc-counterexample`, `02tlc-pass` | 8, 4 | — | — |

An entry appears in a `02tlc-*` and a `02gen-*` directory when one tool crashed. The other
237,974 entries are quality-gate results. The 11,969 failing entries split by outcome pair:

| TLC | Manyan | Entries |
|---|---|---:|
| crash | crash | 10,158 |
| crash | fail | 1,276 |
| crash | counterexample | 305 |
| crash | pass | 177 |
| fail | crash | 21 |
| counterexample | crash | 8 |
| fail | pass | 7 |
| counterexample | fail | 6 |
| pass | crash | 4 |
| fail | counterexample | 4 |
| pass | fail | 2 |
| counterexample | pass | 1 |

The generic stage still records a failure's exit status but not Manyan's output, and the
TLC stage records no output for a failure. Every entry outside the crash/crash pair was
therefore rendered and rerun on both tools, see [Method](#method).

## 1. Manyan

### 1.1. New findings

| Finding | Entries | TLC on these entries | Manyan |
|---|---:|---|---|
| [`manyan-018`](../../findings/manyan/manyan-018.md) | 1 | action property violated | no error |
| [`manyan-015`](../../findings/manyan/manyan-015.md) | 8 | 1 pass, 5 counterexample, 2 evaluation error | exit 255, "must be of forms" |
| [`manyan-016`](../../findings/manyan/manyan-016.md) | 3 | invariant violated | exit 255, evaluation error in the property |
| [`manyan-017`](../../findings/manyan/manyan-017.md) | 3 | pass | exit 255, evaluation error in the property |
| [`manyan-019`](../../findings/manyan/manyan-019.md) | 6 | exit 75, "unable to fingerprint" | exit 255, same diagnostic |

- **`manyan-018`.** In `abd1778d` the property is `[][FALSE]_v` with
  `v == [field2 |-> [t \in S |-> step]]["field2"]`. Manyan evaluates `v'` in the current
  state, so no step changes `v`. The reduction shows a spurious invariant violation and a
  disabled step from the same cause.
- **`manyan-015`.** All 8 entries have the property
  `((LET Lambda(p) == var0 IN Op3(Lambda)) ~> SF_FALSE(FALSE)) ~> var0` with
  `Op3(parameter2(_)) == FALSE`.
- **`manyan-016`.** In `64d8b482` the failing predicate is a fairness subscript, in
  `d2177f6c` and `d127c67c` a `CHOOSE` and a `SubSeq` under `[]`. Without the invariant,
  both tools agree on all three.
- **`manyan-017`.** In `7ec80f17`, `b722f231` and `1e5283bf`, the antecedent's variable is
  always `FALSE`. corpus89-manyan recorded one such entry, `79a41f31`, without filing it.
- **`manyan-019`.** The function values come from `Variants` operators; the errors are
  `Tail` (3), `Head` (2) and an overflow of `7^343` (1).

### 1.2. Known findings

None of `manyan-001` to `manyan-014`, fixed in `v0.18.0`, recurs:
- no Manyan run aborted, crashed with a signal or timed out;
- no Manyan output has the subscript error of `manyan-001` or the label error of
  `manyan-002`;
- the two "tautology" reports are correct: one property reduces to
  `(IF FALSE THEN ... ELSE FALSE) => FALSE`, and TLC reports the other's expansion as a
  tautology too;
- the 65 crashes that the triager files under `manyan-008` ("the identifier is either
  undefined") are crashes of both tools with the same diagnostic, which TLC prints for
  `tlc-010` (55) and for a temporal formula it cannot handle (10).

### 1.3. Differences not filed

These entries disagree with TLC, but Manyan's result is allowed by the semantics of TLA+,
the difference is a known TLC limit, or the tools only check in a different order.

| Count | Cause | Example |
|---:|---|---|
| 87 | TLC stops on an error in a constant operand of `/\` under `<>`, the shape of [`tlc-025`](../../findings/TLC/tlc-025.md); the triager files it under `tlc-009`. Manyan reports the correct counterexample | `d800dfa3` |
| 39 | TLC stops on an evaluation error of `tlc-010` (23), `tlc-009` (10) or `tlc-002` (6), and Manyan completes, as in corpus89-manyan | `10ff85f2` |
| 4 | TLC rejects the property, and Manyan checks it: 3 are the labelled `[][A]_v` of [`tlc-013`](../../findings/TLC/tlc-013.md), 1 a documented limit | `f66ce814`, `14824468` |
| 1 | TLC rejects `WF_v(A)` whose action leaves a variable of `v` unprimed ([`tlc-012`](../../findings/TLC/tlc-012.md)); Manyan checks the fairness | `b8f16ba3` |
| 1 | TLC rejects a constant property ([constant-property-tlc-rejects](../../conformance/constant-property-tlc-rejects.md)); Manyan checks it | `a4bf2bb2` |
| 10 | Both tools report the same error in `Next`. TLC exits 75; Manyan exits 255, but only when the configuration checks the `PROPERTY`. Not reduced | `18705c3a` |
| 5 | A set map `{e : a \in {}, b \in S}` where `S` fails: Manyan does not evaluate `S` after an empty first bound; TLC does, as in corpus89-manyan | `14ad88ac` |
| 3 | `ENABLED` over a primed variable that no conjunct binds: TLC reports "the identifier is either undefined", the `ENABLED` class of the [corpus88 report](corpus88-pbt-clean-tlc-feb2026.md), §1.3; the triager files 2 under `apalache-printer-008` | `471632bd` |
| 2 | A labelled constant `FALSE` property. Without the label both tools reject it ([constant-property-tlc-rejects](../../conformance/constant-property-tlc-rejects.md)); with it, TLC reports a violation and Manyan still rejects it | `6ffc9f44` |
| 1 | `IsFiniteSet({STRING, {"a"}})`: Manyan compares the elements and fails, as TLC does elsewhere ([finite-set-containing-infinite-set](../../conformance/finite-set-containing-infinite-set.md)); TLC's `IsFiniteSet` does not compare them | `e1b9ef71` |
| 1 | `[f EXCEPT !["a"] = 1]` for `f = [t \in {} \|-> 0]`: TLC returns `f`, Manyan fails as both tools do for `f = <<>>`, an equal value | `3cffe5a9` |
| 1 | `[]<>P` with a division by zero in `P` at `step = 0`: Manyan evaluates `P` only on the counterexample's cycle and reports the violation | `a370061c` |
| 1 | TLC fails while fingerprinting a `CHOOSE` inside a folded set in `Next`; Manyan explores the step without error. Not reduced | `7ca9f9a3` |
| 8 | Check order: each tool reports a different first error or violation, in `Init`, `Next`, an invariant or a property; one is TLC exhausting its heap in `\o` while Manyan reports a domain error in `Init` | `1f20cae0`, `78fedff0` |

The temporal equivalences that TLC cannot handle were checked against TLC by expanding
`A <=> B` to `(A => B) /\ (B => A)` in the property of the rendered module:
- of the 351 equivalences that Manyan completed, TLC agrees with Manyan's verdict on 349. In
  `a370061c` TLC fails as in the table above, and in `85c2aa59` TLC fails on a domain error
  before exploring any state;
- of the 647 equivalences on which Manyan failed, TLC fails with the same error on 640, and
  on the others with TLC's exit status 255 or a neighbouring error.

## 2. TLC

### 2.1. Crashes

| Count | Cause | Document |
|---:|---|---|
| 6,783 | "must be of forms" (5,143) or "cannot handle" (1,640), every one matched by a signature of `all-defects.toml` that references the report | [tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md) |
| 2,824 | evaluation error while checking liveness, escaped as error 1000 | [`tlc-010`](../../findings/TLC/tlc-010.md) |
| 1,777 | evaluation error in a constant eventuality, escaped as error 1000; at least 87 are `tlc-025` | [`tlc-009`](../../findings/TLC/tlc-009.md) |
| 518 | a standard-module error that exits 255 | [`tlc-002`](../../findings/TLC/tlc-002.md) |
| 8 | "must be of forms" on `label :: [][A]_v`, no limits signature | [`tlc-013`](../../findings/TLC/tlc-013.md) |
| 3, 1, 1 | as triaged | [`tlc-003`](../../findings/TLC/tlc-003.md), [`tlc-012`](../../findings/TLC/tlc-012.md), [`tlc-performance-001`](../../findings/tlc-performance/tlc-performance-001.md) |
| 1 | `78fedff0`: heap exhausted in `\o` while computing initial states | none, a large value |

Manyan's outcomes on these entries:
- 10,158 crashes, 9,806 of them with TLC's diagnostic;
- 1,276 failures, which report an evaluation error that the input contains: 647 are checked
  by the expansion above, and in 436 of the 437 `tlc-010` entries Manyan reports TLC's error
  with exit 75;
- 482 completed checks: 351 temporal equivalences, 87 `tlc-025` counterexamples, and the
  entries of `tlc-010`, `tlc-009`, `tlc-002`, `tlc-performance-001` and of formulas TLC
  cannot handle.

### 2.2. Failures

The 21 `02tlc-fail` entries are entries on which Manyan crashed; §1 attributes them. Of the
11 aggregator entries in which TLC failed, 5 are the set map of §1.3, 3 the `ENABLED` class,
1 `tlc-012`, 1 a constant property, and 1 the unreduced `7ca9f9a3`.

### 2.3. Parser failures

All 57 are SANY semantic errors of the FuzzTLA generator, not of either checker. 54 are
label errors ("must contain formal parameter"), and 3 are level errors of `ApaFoldSet` or
`ApaFoldSeqLeft`, as in corpus89-manyan. 55 match `printer-nested-case-arm`
([`apalache-printer-009`](../../findings/apalache-printer/apalache-printer-009.md)). The
other 2, `7e387afa` and `bf3c9980`, are label errors of the same nested-`CASE` shape that
the signature misses.

## Follow-ups

- **Store the checkers' output on failure.** The `02gen-fail` and `02tlc-fail` entries and
  the aggregator results still carry an exit status but no detail. Triage had to rerun 1,811
  entries on Manyan and 50 on TLC.
- **Triager rules.** The triager has no rule for:
  - `tlc-025`, which it files under `tlc-009`;
  - `tlc-013` and the temporal-formula limits, which the signatures classify;
  - the `ENABLED` class, which it files under `apalache-printer-008`;
  - Manyan's crashes that repeat TLC's diagnostic, which it files under `manyan-008`.
- **Quarantine.** A Manyan campaign should list `manyan-defects.toml` and
  `all-defects.toml`. Without them, 57% of the failing entries are TLC's temporal-formula
  limits.
- **Signatures.** `manyan-015` and `manyan-018` are shapes. `printer-nested-case-arm` misses
  a nested `CASE` in the body of a `CHOOSE` under an arm.

## Method

- **Triage.** `script/triager.py` classified every crash, failure and aggregator entry.
- **Rendering.** All entries outside the crash/crash pair, the 636 crash/crash entries whose
  diagnostics differ, and the 6,792 `NEW` TLC crashes were decoded and rendered in one JVM
  per shard with FuzzTLA `eac7b85c`. Each was written as `FuzzInput.tla` and
  `FuzzInput.cfg`, with `Apalache.tla` and `Variants.tla`, as the generic stage writes them.
- **Matching.** The same JVMs matched every rendered entry against
  `signatures/all-defects.toml` and `signatures/manyan-defects.toml`.
- **Manyan reruns.** The 1,811 entries outside the crash/crash pair were rerun with Manyan
  built from the same revision with GCC 13.3.0 on aarch64 Linux (`make manyan-build`). The
  command line was the corpus's, `-workers 1 -deadlock`, with a 60 s limit. Every stored
  outcome reproduced, and no run timed out.
- **TLC reruns.** Entries that a classification depended on were rerun with the corpus's
  `tla2tools.jar` on OpenJDK 25.0.5.1, with `-workers 1 -deadlock -fp 31 -seed
  2366141607349115372 -noGenerateSpecTE` and a 120 s limit.
- **Equivalence expansion.** For the 998 temporal equivalences that TLC cannot handle, the
  decoded module's `Prop` was rewritten in the IR, replacing each `A <=> B` with
  `(A => B) /\ (B => A)` and dropping labels from the copied operand, rendered, and run on
  both tools with a 300 s limit.
- **Reduction.** The new findings were reduced by hand to the modules in their documents,
  and every row of their tables was run on both tools. The reductions were also run on
  Manyan `8b29a2a`.
