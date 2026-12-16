# corpus109-ttla: a pbt campaign of TLC against ttla 0.12.1

This report records what corpus109-ttla found. It is the second campaign of TLC against
[ttla](https://github.com/voiys/tiger-tla) (tiger-tla), after
[corpus105-ttla](corpus105-ttla-pbt.md), and the first with ttla 0.12.1, which fixes every
finding of corpus105-ttla. ttla runs as the generic checker
([ADR 0033](../decisions/0033-generic-checker.md)), so the aggregator compares its exit statuses
with TLC's. It is a `pbt` campaign of 250,000 `module` entries with the recursion library, folds
and variants, against TLC `308bdb6`. ttla 0.12.2 was released on the day of the campaign, before
this triage; every ttla result below was also checked with it.

"Known" means recorded in [`findings/`](../../findings/) or
[`conformance/`](../../conformance/) at FuzzTLA `67286969`. None of voiys/tiger-tla's issues,
read on 2026-12-16, concerns these defects.

## Summary

- **Six new ttla findings**, each reduced and checked against TLC:
  - [`ttla-011`](../../findings/ttla/ttla-011.md), 337 of the 401 deviations, closed: ttla 0.12.1
    evaluates state predicates of a property that TLC's tableau never reaches, such as `P` in
    `FALSE ~> (P ~> FALSE)` or in `<>[]P` before the invariants, and stops on their errors. ttla
    0.12.2 fixes it.
  - [`ttla-012`](../../findings/ttla/ttla-012.md), 2 entries: ttla panics with "reached
    unreachable code" when a constant `\E` bound fails on a value that a recursive definition
    built from `Int` or `Nat`.
  - [`ttla-013`](../../findings/ttla/ttla-013.md), 13 deviations: ttla evaluates `A` of
    `[][A]_v` only on steps that change `v`, as `irontla-012` and `tla-rs-005`.
  - [`ttla-014`](../../findings/ttla/ttla-014.md), 9 deviations: ttla checks `[][]P` only after
    the search, so an evaluation error in a later state hides the violation that TLC reports.
  - [`ttla-015`](../../findings/ttla/ttla-015.md), 2 deviations: ttla evaluates a function
    constructor inside a primed record or tuple, where TLC defers it, and meets a primed variable
    without a value.
  - [`ttla-016`](../../findings/ttla/ttla-016.md), 2 deviations: ttla checks a property that TLC
    rejects as a tautology, when the `TRUE` disjunct needs evaluation or the formula is labelled;
    a residue of the fixed `ttla-008`.
- **ttla 0.12.2.** Of the 401 deviations, 345 agree with TLC on ttla 0.12.2: the 337 of
  `ttla-011` and 8 more. `ttla-012` to `ttla-016` are unchanged in 0.12.2.
- **Unattributed.** 30 deviations, all still with ttla 0.12.2, are not attributed: in most, one
  tool stops on an evaluation error that the other never meets, before or instead of an
  invariant violation in the initial state.
- **TLC.** No new TLC defect. The 5,707 TLC crashes are the known `tlc-010` (3,007), `tlc-009`
  (1,679), `tlc-002` (770), the documented temporal-formula limits (203) and small groups.
- **Agreement.** 243,865 of the 244,266 aggregated entries agreed. The aggregator counts two
  failures as agreement whatever their codes; 35 such pairs differ.

## Setup

| Item | Value |
|---|---|
| Technique, kind | `pbt`, `module`; `ignore = ["unbound", "exotic"]`, folds and variants enabled; `always`, `eventually`, `leads_to` and `enum_set` weighted ×16, `name` ×8; the `recursion` library as custom operators, `link = "diff"` |
| Generator | `max_steps = 5`, `max_variables = 3`, `integer_literals = "boundary"`, `max_collection_size = 8`, seed `980587303452978377`; generations of 1,000 with `feedback_ratio = 0.5` |
| Checkers | `tlc` (1 worker, 8,192 MB, 300 s) and `generic` (16 concurrent invocations, 8,192 MB enforced by a cgroup scope, 300 s) |
| Known-defect quarantine | `signatures/known-defects.toml`; 23,305 candidates matched 12 signatures, led by `sequence-set` (11,410), `integer-literal-outside-tlc-range` (2,992) and `string-set` (2,434); 1,019 kept in `00-known-defects` |
| TLC | `tools/tla2tools.jar`, tlaplus/tlaplus `308bdb6` (`308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11), `-fp 125` |
| ttla | `tools/ttla`, ttla 0.12.1 (voiys/tiger-tla `21b9ac6f0030e3a14edbbe885f3fce9e6a54294b`, 2026-12-14), x86-64; arguments `-workers 1 -deadlock -config {config} {module}`, `errors = "exact"`; `fairness`, `apalache` and `properties` enabled |
| ttla, rechecks | ttla 0.12.2 (`a8d4568695e5cc1724dac46e5e6aa925f9d0c05e`, 2026-12-16), the aarch64 Linux musl release binary, checked against the release's `SHA256SUMS.txt` |
| Apalache | not run; the corpus holds the Apalache `0.63.0` (`67b8ec69`) JAR only because `init` copies it |
| FuzzTLA | the campaign's build stored no `generatedStates` or `depth` for the generic checker, so it predates `e4df63b4`; the entries were rendered with a build of `79b72755`, whose generator equals that of `67286969`, at which they were triaged |
| Run | 2026-12-16 11:23 to 15:41 (UTC) on x86-64 Linux, until `max_entries = 250000`; TLC took 74 h of worker time, ttla 8 h |

| Directory | Entries | Classified by the triager | `NEW` after triage |
|---|---:|---:|---:|
| `01parser-fail` | 25 | not read | — |
| `02tlc-crash` | 5,707 | 5,503 | 204 |
| `02tlc-fail` | 2 | 2 | 0 |
| `02gen-crash` | 163 | 0 | 163 |
| `02gen-fail` | 5,374 | 0 | 5,374 |
| `02gen-counterexample`, `02gen-pass` | 29, 143 | — | — |
| `03aggregator-fail` | 401 | 25 | 376 |
| `04quality-pass`, `04quality-fail` | 7,652, 236,213 | — | — |

The triager has no rules for ttla's messages; its labels on aggregator entries describe TLC's
side. An entry where TLC crashed is stored in `02tlc-crash` and, by ttla's result, in `02gen-*`;
one where ttla crashed and TLC did not is in `02tlc-*` and `02gen-crash`. The 250,000 entries split
by outcome pair; 75 and 150 are FuzzTLA's failure codes for an evaluation error and for a parse or
configuration error, such as exit 151 for a constant `FALSE` formula.

| TLC | ttla | Aggregator | Entries |
|---|---|---|---:|
| fail (75) | fail (75) | pass | 96,390 |
| counterexample | counterexample | pass | 68,052 |
| pass | pass | pass | 51,917 |
| fail (150) | fail (150) | pass | 27,471 |
| fail (75), fail (150) | fail (150), fail (75) | pass | 30, 5 |
| pass | fail (75) | fail | 201 |
| counterexample | fail (75), fail (150) | fail | 169, 5 |
| fail (75) | pass, counterexample | fail | 20, 6 |
| crash | fail (5,372 + 2), crash (161), pass (143), counterexample (29) | — | 5,707 |
| fail (75) | crash | — | 2 |
| parse failure | — | — | 25 |

## 1. ttla

The 401 aggregator deviations and every entry in `02gen-*`, 6,110 in all, were rendered and rerun
on ttla 0.12.1 and 0.12.2; the deviations and the two `02tlc-fail` entries also on TLC. Every
rerun on 0.12.1 and on TLC gave the stored verdict, except one `02gen-fail` entry that timed out
on 0.12.1 under the rerun's 120 s limit.

### 1.1. Deviations

| Deviations (of 401) | TLC | ttla 0.12.1 | Cause | ttla 0.12.2 |
|---:|---|---|---|---|
| 337 | pass (193), violation (144) | fail, "Evaluating a temporal property failed:" | [`ttla-011`](../../findings/ttla/ttla-011.md) | agrees |
| 8 | violation | fail (75 or 151) | not reduced | agrees |
| 13 | fail, "Evaluating action property Prop failed." | pass | [`ttla-013`](../../findings/ttla/ttla-013.md) | same |
| 9 | violation of `[][]P` | fail, in `Next` (7) or `Inv` (2) | [`ttla-014`](../../findings/ttla/ttla-014.md) | same |
| 2 | pass | fail, "identifier step is either undefined" | [`ttla-015`](../../findings/ttla/ttla-015.md) | same |
| 2 | fail, exit 77, tautology | pass | [`ttla-016`](../../findings/ttla/ttla-016.md) | same |
| 30 | mixed | mixed | not attributed, see below | same |

The classes were assigned by ttla's message, by TLC's message, by the shape of the property, by
reruns of both tools without the `PROPERTY` line and without the `INVARIANT` line, and by the
definition that contains each tool's error position. Of the 8 that ttla 0.12.2 fixes besides
`ttla-011`, 5 exit 151 with "In evaluation, the identifier ... is either undefined" in a property
and 3 stop on an evaluation error in a property.

The 30 deviations not attributed, all unchanged in ttla 0.12.2, fall into these groups:
- 6 where TLC reports an invariant violated by an initial state and ttla stops on an evaluation
  error before it stores any state, 4 of them in `Init`, such as `a4fa3c5f`, where the error is a
  `CHOOSE` without a witness inside the value of a variant that `VariantGetOrElse` does not
  select. A small module with that shape gives the error in both tools, so the cause is elsewhere
  in the expression; a line-based reduction kept 277 of 332 lines.
- 5 where TLC reports an invariant violated by an initial state and ttla stops on an evaluation
  error after it, 4 of them in the invariant itself, such as `e7440e24`, and `9025807d`, where ttla
  refuses to enumerate `SUBSET` of a 27-element set.
- 5 where TLC stops on an evaluation error and ttla reports an invariant violated by an initial
  state, such as `b66fc003`, where TLC's error is in an `ApaFoldSet` of the invariant that ttla's
  built-in fold does not reach; the order of a fold is open
  ([order-sensitive-set-fold](../../conformance/order-sensitive-set-fold.md)). In `17e3a625`,
  TLC overflows its stack.
- 6 where TLC passes and ttla stops on an evaluation error that TLC never meets, such as
  `e9487c04`, and 5 where TLC stops and ttla passes, 3 of them with "TLC was unable to
  fingerprint" an initial state, such as `2b10202e`.
- 3 more: `6d4268ea`, where TLC reports a property violated by the initial state and ttla an
  error in that property; `7588c60b`, the reverse; and `c4801855`, where ttla fails also without
  the property, on which TLC passes.

### 1.2. ttla crashes

ttla crashed on 163 entries: 160 where it rejects the temporal formula with "must be of forms" and
exit 255, as TLC does; the 2 panics of [`ttla-012`](../../findings/ttla/ttla-012.md), where TLC
reports an evaluation error; and `4dc3276e`, a timeout, where TLC also timed out
([`tlc-performance-001`](../../findings/tlc-performance/tlc-performance-001.md)). ttla 0.12.2
gives the same results on all of them.

### 1.3. Where TLC crashed

Where TLC crashed, the aggregator compares nothing. On the 5,707 TLC crashes, ttla 0.12.1 reported
an evaluation error on 5,374, the error that TLC's `tlc-009`, `tlc-010` or `tlc-002` escape hides,
passed on 143 and reported a violation on 29. On 133 of the evaluation errors ttla reports that a
variable "is either undefined", the message of `ttla-015`; TLC's stack traces show the same
message on 11 of them.

ttla 0.12.2 moves 70 of the 143 passes to "Evaluating a temporal property failed while checking
liveness", on entries where TLC crashed with `tlc-010` or `tlc-002` while checking liveness; 11
more entries to "must be of forms", as TLC; and 27 evaluation errors to an invariant violated by an
initial state, on entries where TLC crashed with `tlc-009`.

## 2. TLC

| Count | Cause | Document |
|---:|---|---|
| 3,007 | evaluation error while checking liveness, escaped as error 1000 | [`tlc-010`](../../findings/TLC/tlc-010.md) |
| 1,679 | evaluation error in a constant eventuality, escaped as error 1000 | [`tlc-009`](../../findings/TLC/tlc-009.md) |
| 770 | a standard-module error that exits 255 | [`tlc-002`](../../findings/TLC/tlc-002.md) |
| 203 | "must be of forms" (172) or "cannot handle" (31) | [tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md) |
| 39 | timeout or out of memory | [`tlc-performance-001`](../../findings/tlc-performance/tlc-performance-001.md) (37), [`tlc-performance-002`](../../findings/tlc-performance/tlc-performance-002.md) (1), out of memory (1) |
| 8 | as triaged | [`tlc-003`](../../findings/TLC/tlc-003.md) |
| 1 | as triaged | [`tlc-012`](../../findings/TLC/tlc-012.md) |

The triager has no rule for the temporal-formula limits and leaves them `NEW`. The two
`02tlc-fail` entries are the `ttla-012` panics; TLC's errors there are a function applied outside
its domain and a comparison of a finite set with `Nat`.

## Follow-ups

- **Upstream reports.** `ttla-012` to `ttla-016` are ready to report to voiys/tiger-tla,
  `ttla-012` first, as it crashes. `ttla-011` is fixed in ttla 0.12.2.
- **Pin ttla 0.12.2.** `checkers/ttla` pins 0.12.1 (`21b9ac6`); 0.12.2 fixes 345 of the 401
  deviations.
- **Unattributed deviations.** The 30 entries of §1.1 need reductions. A reduction predicate that
  runs TLC takes about a second per test, so the line-based reduction used here leaves large
  modules; a definition-level reduction would do better.
- **Hidden failures.** 35 entries where both tools failed with different failure codes pass the
  aggregator.
- **Triager rules.** The triager has no rules for ttla's messages or for the temporal-formula
  limits.

## Method

- **Triage.** `script/triager.py` at FuzzTLA `67286969` classified every crash, failure and
  aggregator entry; the outcome pairs, run times and quarantine counts come from the entries'
  envelopes and the corpus's workflow statistics.
- **Rendering.** The 6,110 entries of `03aggregator-fail`, `02gen-*` and `02tlc-fail` were decoded
  and rendered in one JVM per shard with a FuzzTLA build of `79b72755`, as `FuzzInput.tla` and
  `FuzzInput.cfg`, beside `RecursionTLC.tla`, `Apalache.tla` and `Variants.tla`.
- **Reruns.** Each rendered entry was rerun on the corpus's x86-64 ttla 0.12.1 binary and on the
  aarch64 ttla 0.12.2 release binary with the campaign's arguments and a 120 s limit; the
  deviations and `02tlc-fail` entries also on TLC with the corpus's `tla2tools.jar` and FuzzTLA's
  JAR on the class path, on OpenJDK 25.0.5.1 with a 300 s limit and `-fp 125`. The 58 deviations
  that remain on ttla 0.12.2 were rerun on both tools without the `PROPERTY` line and without the
  `INVARIANT` line.
- **Classes.** The findings were reduced from corpus entries by hand and by a line-based
  reduction with ttla as the predicate, and every row of their tables was run on TLC and on ttla
  0.12.1 and 0.12.2. voiys/tiger-tla's issues were read on 2026-12-16.
