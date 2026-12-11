# corpus105-ttla: a pbt campaign of TLC against ttla a4fd43b

This report records what corpus105-ttla found. It is the first campaign of TLC against
[ttla](https://github.com/voiys/tiger-tla) (tiger-tla), a model checker written in Zig that
accepts TLC's command-line flags and exit codes so that it can replace `tla2tools.jar`. ttla
runs as the generic checker ([ADR 0033](../decisions/0033-generic-checker.md)) with
`generic/ttla.toml`, so the aggregator compares its exit statuses with TLC's. It is a `pbt`
campaign of 256,751 `module` entries with the recursion library, folds and variants, against TLC
`308bdb6` and ttla `a4fd43b` (v0.10.1). The head of ttla's `main` on 2026-12-11, `402143f`,
changes only documentation, benchmarks, packaging and the agent skill text, so every result
holds for it.

"Known" means recorded in [`findings/`](../../findings/) or
[`conformance/`](../../conformance/) at FuzzTLA `295b13e0`. voiys/tiger-tla had 33 issues on
2026-12-11, none about these defects.

## Summary

- **ttla, wrong results and crashes.**
  - [`ttla-001`](../../findings/ttla/ttla-001.md), 57 entries: an invariant that fails to
    evaluate in a successor, beside a liveness property, makes ttla panic with exit 134.
  - [`ttla-002`](../../findings/ttla/ttla-002.md), 135 deviations: ttla evaluates a state-level
    property before the search and rejects it as a constant `FALSE` property, exit 151, where TLC
    reports a violation in an initial state; an error in that evaluation stops it before any
    state.
  - [`ttla-003`](../../findings/ttla/ttla-003.md), 5: a set filter over the accumulator of an
    Apalache fold is "not enumerable".
  - [`ttla-007`](../../findings/ttla/ttla-007.md), 4: `IsFiniteSet(Nat)` fails instead of being
    `FALSE`.
- **ttla, evaluation order.** ttla evaluates expressions that TLC does not reach, or skips
  expressions that TLC evaluates, so one tool stops on an error that the other never meets:
  [`ttla-004`](../../findings/ttla/ttla-004.md), 41, the disjuncts of a `RECURSIVE` operator in
  an action; [`ttla-005`](../../findings/ttla/ttla-005.md), 72, a property's state predicates on
  the initial states; [`ttla-006`](../../findings/ttla/ttla-006.md), 4, the value of a variant;
  [`ttla-009`](../../findings/ttla/ttla-009.md), 16, the bound of `\E` with a false body;
  [`ttla-010`](../../findings/ttla/ttla-010.md), 19, the other successors of a state before its
  violation.
- **ttla, TLC's rejections.** [`ttla-008`](../../findings/ttla/ttla-008.md), 28: a property
  quantified over an empty or constant set, which TLC rejects as a tautology or as trivially
  false, is checked.
- **Unattributed.** 94 deviations, mostly ttla stopping on an evaluation error where TLC reports
  a violation or passes, and 19 where ttla fails while checking liveness and TLC reports a
  liveness violation, are not attributed to one class.
- **Agreement.** On the 62,110 entries where both passed, ttla found as many states as TLC, and
  on the 58,371 where both found a counterexample, the traces have the same length. ttla took
  472 minutes of worker time, TLC 4,327.
- **TLC.** No new TLC defect. The 6,728 TLC crashes are the known `tlc-010` (3,414), `tlc-009`
  (1,971), `tlc-002` (928), the documented temporal-formula limits (249) and small groups.
  ttla reports the error that TLC's crash hides on most of them.

## Setup

| Item | Value |
|---|---|
| Technique, kind | `pbt`, `module`; `ignore = ["unbound", "exotic"]`, folds and variants enabled; `always`, `eventually`, `leads_to` and `enum_set` weighted ×16, `name` ×8; the `recursion` library as custom operators, `link = "diff"` |
| Generator | `max_steps = 5`, `max_variables = 3`, `integer_literals = "boundary"`, `max_collection_size = 8`, seed `2790074200127161893`; 250 generations of 1,000 with `feedback_ratio = 0.5` |
| Checkers | `tlc` (1 worker, 4,096 MB) and `generic` (16 concurrent invocations, 4,096 MB); timeouts 300 s for both |
| Known-defect quarantine | `signatures/known-defects.toml`; 1,034 entries kept in `00-known-defects`, matching 12 signatures |
| TLC | `tools/tla2tools.jar`, tlaplus/tlaplus `308bdb6` (`308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11), `-fp 128` |
| ttla | `tools/ttla-a4fd43b01130`, voiys/tiger-tla `a4fd43b011305afabdc19df20d3a16766910273b` (v0.10.1, 2026-12-10), the x86-64 build of `make ttla-build`; arguments `-workers 1 -deadlock -config {config} {module}` |
| Apalache | not run (`0.63.0`, `67b8ec69`, in `tools/`) |
| FuzzTLA | `af44a4bc`, the head of `main` when the campaign started, used to render the entries; triaged at `295b13e0` |
| Run | 2026-12-11 14:30 to 18:18 (CET) on x86-64 Linux; TLC took 4,327 minutes of worker time, ttla 472 |

| Directory | Entries | Classified by the triager | `NEW` after triage |
|---|---:|---:|---:|
| `01parser-fail` | 35 | not read | — |
| `02tlc-crash` | 6,728 | 6,477 | 251 |
| `02tlc-fail` | 57 | 56 | 1 |
| `02gen-crash` | 209 | 0 | 209 |
| `02gen-fail` | 5,258 | 0 | 5,258 |
| `02gen-counterexample` | 1,157 | — | — |
| `02gen-pass` | 162 | — | — |
| `03aggregator-fail` | 437 | 164 | 273 |

The triager has no rules for the generic checker; its labels on aggregator entries describe
TLC's side. The entries that reached the aggregator split by outcome pair; `spec_eval` and
`parse` are FuzzTLA's failure codes, for an evaluation error and for a parse or configuration
error, such as exit 151 for a constant `FALSE` formula.

| TLC | ttla | Aggregator | Entries |
|---|---|---|---:|
| fail (`spec_eval`) | fail (`spec_eval`) | pass | 95,614 |
| pass | pass | pass | 62,110 |
| counterexample | counterexample | pass | 58,371 |
| fail (`parse`) | fail (`parse`) | pass | 26,385 |
| fail (`spec_eval`) | fail (`parse`) | pass | 193 |
| counterexample | fail (`spec_eval`) | fail | 138 |
| fail (`spec_eval`) | counterexample | fail | 92 |
| counterexample | fail (`parse`) | fail | 89 |
| fail (`parse`) | fail (`spec_eval`) | pass | 69 |
| fail (`spec_eval`) | pass | fail | 60 |
| pass | fail (`spec_eval`) | fail | 32 |
| fail (`parse`) | counterexample | fail | 15 |
| pass | fail (`parse`) | fail | 10 |
| fail (`parse`) | pass | fail | 1 |
| crash | fail (5,258), counterexample (1,157), pass (162), crash (151) | — | 6,728 |
| fail | crash | — | 57 |
| counterexample | crash | — | 1 |

An entry where either tool crashed is stored in `02tlc-*` and `02gen-*` and not aggregated.

## 1. ttla

The 437 aggregator deviations and every entry in `02gen-*`, 7,223 in all, were rendered and
rerun on ttla. Every rerun gave the stored ttla verdict, except 3 crashes under the campaign's
4,096 MB limit, which pass without it. The deviations and the 209 `02gen-crash` entries were also
rerun on TLC, which gave the stored verdict on every one.

### 1.1. Deviations

| Deviations (of 437) | TLC | ttla | Cause | Document |
|---:|---|---|---|---|
| 135 | counterexample (120), pass (15) | fail | State-level property evaluated before the search, as a constant | [`ttla-002`](../../findings/ttla/ttla-002.md) |
| 72 | fail | counterexample (60), pass (12) | A property's state predicates evaluated after TLC does | [`ttla-005`](../../findings/ttla/ttla-005.md) |
| 41 | fail | pass (31), counterexample (10) | A `RECURSIVE` operator's disjunction in an action | [`ttla-004`](../../findings/ttla/ttla-004.md) |
| 28 | fail | pass (14), counterexample (14) | Property over an empty or constant set, which TLC rejects | [`ttla-008`](../../findings/ttla/ttla-008.md) |
| 19 | counterexample | fail | The other successors of a state computed before its violation | [`ttla-010`](../../findings/ttla/ttla-010.md) |
| 16 | fail | counterexample | Bound of `\E` with a false body not evaluated | [`ttla-009`](../../findings/ttla/ttla-009.md) |
| 5 | pass (3), counterexample (2) | fail | Filter over a fold's accumulator not enumerable | [`ttla-003`](../../findings/ttla/ttla-003.md) |
| 4 | pass (2), counterexample (2) | fail | Value of a variant evaluated | [`ttla-006`](../../findings/ttla/ttla-006.md) |
| 4 | pass, counterexample, fail (2) | fail (2), counterexample, pass | `IsFiniteSet(Nat)` or `IsFiniteSet(Int)` | [`ttla-007`](../../findings/ttla/ttla-007.md) |
| 19 | counterexample | fail | ttla fails while checking liveness | Not examined further |
| 94 | counterexample (64), pass (21), fail (9) | fail (85), counterexample (6), pass (3) | Not attributed to one class | see below |

The classes were assigned in this order: TLC's rejection of the property, ttla's exit 151 and its
message, ttla's "not enumerable" and `IsFiniteSet` messages, an error before any state in ttla
that disappears without the `PROPERTY` line, then TLC's error position: in the bound of an `\E`,
in a recursion operator under the next-state action, or in the property on an initial state.
`ttla-010` was assigned where ttla's error trace is one state shorter than TLC's violation trace.
`ttla-006` was assigned where replacing the Variants operators by user-defined copies of their
definitions makes ttla agree with TLC. Of the 94 not attributed, 85 are ttla stopping on an
evaluation error, such as a `CASE` without a true arm, a `CHOOSE` without a witness or
`VariantGetUnsafe` with another tag, at a subexpression that TLC does not reach before it
reports a violation or passes; many of these errors are in the value of a variant or at the
same search depth as TLC's violation, the shapes of `ttla-006` and `ttla-010`.

### 1.2. Where TLC crashed

Where TLC crashed, the aggregator compares nothing. On the 6,728 TLC crashes, ttla reported an
evaluation error on 5,258, the error that TLC's `tlc-009`, `tlc-010` or `tlc-002` escape hides,
and a counterexample on 1,157. Of these, 954 are an invariant violated by an initial state where
TLC crashed on the property: `ttla-005` puts ttla's invariants first, and TLC reports the same
violation without the property in a sample of 24. ttla passed on 162, of which 59 have no
initial state where TLC crashed with `tlc-009` evaluating a constant eventuality, and 66 timed
out or ran out of memory in TLC (`tlc-performance-001`).

ttla crashed on 209 entries: 141 where TLC also rejects the temporal formula with "must be of
forms", with the same message and exit 255; 57 panics of `ttla-001`, 53 where TLC reports an
evaluation error and 4 where it crashes on one; 10 killed by the 4,096 MB limit, of which 7 exceed
120 s on rerun and 3 pass; and `f340881e`, where ttla stops with "Checking temporal properties
failed: TableauTooLarge." and exit 255 and TLC reports a function applied outside its domain. On 12
more entries that TLC rejects with "must be of forms", ttla checks the property, such as
`label :: [][A]_v`, which TLC rejects by [`tlc-013`](../../findings/TLC/tlc-013.md).

### 1.3. Recursion library, folds and variants

ttla parses `RecursionTLC.tla` and evaluates its operators as TLC does, except in an action,
where it stops at the first true disjunct of `SeqIsSorted`, `SetAllPositive` and `SeqEvenLength`
(`ttla-004`). Its built-in Apalache folds lose the enumerability of a filtered accumulator
(`ttla-003`), and its built-in Variants operators evaluate values that TLC defers (`ttla-006`).

## 2. TLC

| Count | Cause | Document |
|---:|---|---|
| 3,414 | evaluation error while checking liveness, escaped as error 1000 | [`tlc-010`](../../findings/TLC/tlc-010.md) |
| 1,971 | evaluation error in a constant eventuality, escaped as error 1000 | [`tlc-009`](../../findings/TLC/tlc-009.md) |
| 928 | a standard-module error that exits 255 | [`tlc-002`](../../findings/TLC/tlc-002.md) |
| 249 | "must be of forms" (153) or "cannot handle" (96) | [tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md) |
| 146 | timeout or out of memory | [`tlc-performance-001`](../../findings/tlc-performance/tlc-performance-001.md) to `-003` |
| 10 | as triaged | [`tlc-003`](../../findings/TLC/tlc-003.md) |
| 5 | as triaged | [`tlc-019`](../../findings/TLC/tlc-019.md) |
| 5 | timeout (2), out of memory (1), `tlc-012` (1), other (1) | — |

The triager has no rule for the temporal-formula limits and leaves them `NEW`. On 94 of the 96
"cannot handle" entries ttla reports an evaluation error while checking liveness, the error that
[`tlc-011`](../../findings/TLC/tlc-011.md) turns into "cannot handle".

## Follow-ups

- **Upstream reports.** `ttla-001` to `ttla-010` are ready to report to voiys/tiger-tla,
  `ttla-001` and `ttla-002` first: one crashes, the other turns counterexamples into configuration
  errors.
- **Unattributed deviations.** The 94 entries of §1.1 and the 19 liveness errors need
  reductions; comparing the order of states in TLC's and ttla's searches would separate more of
  them into `ttla-010`.
- **Hidden failures.** 262 entries where both tools failed with different failure codes pass the
  aggregator, such as 193 where TLC reports an evaluation error and ttla rejects the
  configuration; `ttla-002` likely explains part of them.
- **Triager rules.** The triager has no rules for ttla's messages or for the temporal-formula
  limits.

## Method

- **Triage.** `script/triager.py` classified every crash, failure and aggregator entry, and
  `fuzztla export-db` at FuzzTLA `af44a4bc` gave the outcome pairs, details and stage times.
- **Rendering.** The 7,223 entries were decoded and rendered in one JVM per shard with FuzzTLA
  `af44a4bc`, as `FuzzInput.tla` and `FuzzInput.cfg`, beside `RecursionTLC.tla`.
- **Reruns.** Each rendered entry was rerun on the corpus's ttla binary with its arguments and a
  120 s limit; the deviations and `02gen-crash` entries also on TLC with the corpus's
  `tla2tools.jar`, FuzzTLA's `Apalache.tla` and `Variants.tla` on the class path, on OpenJDK
  25.0.5.1 with a 300 s limit. The deviations were rerun on both tools without the `PROPERTY`
  line, and on ttla with the Variants operators replaced by user-defined copies.
- **Classes.** The findings were reduced by hand from corpus entries, and every row of their
  tables was run on TLC and on ttla, both the campaign's x86-64 binary and the aarch64 build of
  `make ttla-build`. voiys/tiger-tla's issues were read on 2026-12-11.
