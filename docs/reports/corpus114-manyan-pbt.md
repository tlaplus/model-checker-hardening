# corpus114-manyan: a pbt campaign of TLC against Manyan v0.27.0 (interim)

This is an interim report on corpus114-manyan, a `pbt` campaign of `module` entries that runs TLC
`7c00e6c` against Manyan `v0.27.0` as the generic checker
([ADR 0033](../decisions/0033-generic-checker.md)) with `errors = "exact"`. The campaign targets
`max_entries = 1000000` and was still running; this report covers the snapshot of
2026-12-18 13:56 (CET), 374,550 entries. Every Manyan result was rerun on `v0.27.0` and on
soasme/manyan `5d72daf` (version 0.30.0), the head of `main` on 2026-12-18.

"Known" means recorded in [`findings/`](../../findings/) or
[`conformance/`](../../conformance/) at FuzzTLA `b5e72e3a`, in an earlier triage report, or
fixed upstream in soasme/manyan by 2026-12-18.

## Summary

- **Manyan, new.** Five defects, all still in `5d72daf`. Three are in the corpus:
  - [`manyan-022`](../../findings/manyan/manyan-022.md): Manyan evaluates a variant's value in
    the domain of an applied `LET` function definition, `LET r[t \in {V}] == e IN r[a]`, where
    TLC keeps it lazy. TLC passes; Manyan stops on the variant's undefined value. The shape of
    [`tlx-014`](../../findings/tlx/tlx-014.md), reached through the recursion library's
    `IntFactorial` and `SeqReverseFun`.
  - [`manyan-023`](../../findings/manyan/manyan-023.md): in a guard of `Next` that a later
    guard disables, Manyan stops at the first true disjunct, where TLC's next-state enumeration
    evaluates every disjunct and fails. Reached through `SeqIsSorted`, the shape of
    [`ttla-004`](../../findings/ttla/ttla-004.md).
  - [`manyan-027`](../../findings/manyan/manyan-027.md), 24 entries, a third of the aggregator
    deviations: Manyan skips the later bounds of a quantifier or set map after an empty one,
    where TLC evaluates every bound and fails. This is the empty-first-bound set map that
    corpus89/94/95-manyan did not file, and the shape of
    [`tla-rs-009`](../../findings/tla-rs/tla-rs-009.md).

  Two more came from running the reproductions of the other checkers' 83 findings on Manyan
  (§1.4): [`manyan-028`](../../findings/manyan/manyan-028.md), `[][]P` checked only after the
  search, as [`ttla-014`](../../findings/ttla/ttla-014.md), and
  [`manyan-029`](../../findings/manyan/manyan-029.md), `SUBSET S` of more than 24 elements in an
  `\E` bound refused instead of enumerated lazily, as [`ttla-017`](../../findings/ttla/ttla-017.md).
- **Manyan, fixed before they were recorded.** Three defects of `v0.27.0` that later releases
  fix, filed as closed findings:
  - [`manyan-024`](../../findings/manyan/manyan-024.md), 5 entries: a segmentation fault on
    `Inv == 2 * [b \in {1} |-> x][1] = 0`, fixed by soasme/manyan `38a1d5c` (`v0.29.3`);
  - [`manyan-025`](../../findings/manyan/manyan-025.md), 1 entry: a labelled constant `FALSE`
    property part rejected as trivially false where TLC checks it
    ([`tlc-028`](../../findings/TLC/tlc-028.md)), fixed by `0e5b8e5` (`v0.29.2`);
  - [`manyan-026`](../../findings/manyan/manyan-026.md), 1 entry: the body of a primed function
    constructor read in the current state under `ENABLED`, fixed by `e5ae540` (`v0.29.0`).
  The messages of `38a1d5c` and `0e5b8e5` credit FuzzTLA findings.
- **No verdict disagreement is otherwise a Manyan defect.** The other 41 aggregator deviations
  are [`tlc-012`](../../findings/TLC/tlc-012.md) (22), check order (11), constant properties that
  TLC rejects (6), and an unreduced variant class (2) (§1.3).
- **Manyan reproduces TLC's diagnostics.** On 7,044 of the 7,754 entries where both tools
  crashed, they print the same first error; on 492 of the 518 entries where TLC crashed and
  Manyan failed, Manyan reports TLC's error with exit 75.
- **TLC.** No new TLC defect. The 328 crashes that the triager leaves `NEW` are TLC's
  temporal-formula limits (321) and Java heap exhaustion (7); the others are the known `tlc-010`
  (3,976), `tlc-009` (2,734), `tlc-002` (1,233) and smaller groups.

## Setup

| Item | Value |
|---|---|
| Technique, kind | `pbt`, `module`; `ignore = ["unbound", "exotic"]`; `always`, `eventually`, `leads_to` and `enum_set` weighted ×16, `name` ×8; the `recursion` library as custom operators, `link = "diff"` |
| Generator | `max_steps = 5`, `max_variables = 3`, `integer_literals = "boundary"`, `max_collection_size = 8`, seed `3925713517892071502`; generations of 1,000 with `feedback_ratio = 0.5` |
| Checkers | `tlc` (1 worker) and `generic` (16 concurrent invocations, 8,192 MB); timeouts 300 s for both |
| Known-defect quarantine | `signatures/known-defects.toml`; 1,050 entries kept in `00-known-defects` |
| TLC | `tools/tla2tools.jar`, tlaplus/tlaplus `7c00e6c` (`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16), `-fp 37` |
| Manyan | `tools/manyan`, soasme/manyan `v0.27.0` (`faa057ba01223cb2b23511bc136f6e598b12036e`, 2026-12-14), an x86-64 build; arguments `-workers 1 -deadlock -config {config} {module}`, `errors = "exact"` |
| Apalache | not run |
| FuzzTLA | `b5e72e3a` rendered the entries; its generator and libraries are those of `f70b4006`, which corpus113-manyan ran |
| Run | from 2026-12-18 07:56 (CET) on an x86-64 Linux host; snapshot at 13:56 |

| Directory | Entries | Classified by the triager | `NEW` after triage |
|---|---:|---:|---:|
| `01parser-fail` | 43 | not read | — |
| `02tlc-crash` | 8,305 | 7,977 | 328 |
| `02tlc-fail`, `02tlc-counterexample` | 11, 4 | 11, — | 0 |
| `02gen-crash` | 7,769 | 1 (timeout) | 7,768 |
| `02gen-fail` | 518 | 0 | 518 |
| `02gen-counterexample`, `02gen-pass` | 17, 16 | — | — |
| `03aggregator-fail` | 71 | 62 | 9 |

The triager has no rules for the generic checker. The entries split by outcome pair; `spec_eval`
and `parse` are FuzzTLA's failure codes for exit 75 and for 150 or 151:

| TLC | Manyan | Aggregator | Entries |
|---|---|---|---:|
| fail (`spec_eval`) | fail (`spec_eval`) | pass | 143,767 |
| counterexample | counterexample | pass | 91,783 |
| pass | pass | pass | 86,912 |
| fail (`parse`) | fail (`parse`) | pass | 42,584 |
| crash | crash | — | 7,754 |
| crash | fail | — | 518 |
| crash | counterexample, pass | — | 17, 16 |
| fail, counterexample | crash | — | 11, 4 |
| fail (`parse`), (`spec_eval`) | fail (the other code) | pass | 17, 3 |
| both completed, different verdicts (`03aggregator-fail`) | | fail | 71 |

## 1. Manyan

The 71 aggregator deviations, the 15 Manyan crashes where TLC did not crash, the 551 TLC
crashes where Manyan completed or failed, and the 328 `NEW` TLC crashes were rendered and rerun
on Manyan `v0.27.0` and `5d72daf`. Every rerun on `v0.27.0` gave the stored Manyan verdict,
except on `9abb962b`, which the campaign's Manyan failed with exit 75 and the reruns' 4 GB
address-space limit stopped.

### 1.1. New findings

| Finding | Entries | TLC | Manyan `v0.27.0` and `5d72daf` |
|---|---|---|---|
| [`manyan-022`](../../findings/manyan/manyan-022.md) | `f645a48d`, `fd5941f9` | pass | exit 75, the variant value's error |
| [`manyan-023`](../../findings/manyan/manyan-023.md) | `20d39c64`, `ffae912c` | exit 75, `s[2]` of `<<3>>` | pass |
| [`manyan-027`](../../findings/manyan/manyan-027.md) | 24, e.g. `2315d3c7` | exit 75, an error in a later bound | pass (19), invariant violated (5) |

`manyan-022` was confirmed by redefining `Variant(t, v)` to force `v`: TLC then reports
Manyan's error on both entries. `manyan-023` was confirmed by replacing the false guard with
`TRUE`: Manyan then reports TLC's error on both. For `manyan-027`, replacing the empty first
bound `{}` with `{0}` gives TLC's error in Manyan on the 23 entries that write it as `{}`; the
24th, `9a7028c8`, writes `UNION (label :: {})`.

### 1.2. Findings fixed before they were recorded

These defects of `v0.27.0` are fixed in later releases. Each was filed as a closed finding, with
the fix commit named by `git bisect` between release tags.

| Finding | Entries | TLC | Manyan `v0.27.0` | Fixed by |
|---|---|---|---|---|
| [`manyan-024`](../../findings/manyan/manyan-024.md) | 5, e.g. `5d1d646b` | counterexample (4), exit 75 (1) | exit 139, segmentation fault in `fr_var` from `lambda_fast` | `38a1d5c`, `v0.29.3` |
| [`manyan-025`](../../findings/manyan/manyan-025.md) | `793fef45` | exit 12 | exit 151, trivially false | `0e5b8e5`, `v0.29.2` |
| [`manyan-026`](../../findings/manyan/manyan-026.md) | `cfd9e49a` | exit 75, undefined identifier | exit 12 | `e5ae540`, `v0.29.0` |

All 5 `manyan-024` entries crash on the parent of `38a1d5c`, `fafce5f`, and give TLC's exit
status on `38a1d5c`. `5d72daf` gives TLC's result on all 7 entries.

Between `v0.27.0` and `5d72daf` Manyan also changed on 16 entries the other way: TLC and
`v0.27.0` reject the temporal formula ("must be of forms"), `5d72daf` checks it and reports a
violation (3) or an evaluation error (13). This is a deviation from TLC introduced after the
release, not a fix; it was not bisected and is not filed here. It may be the intent of
soasme/manyan#131, which asks Manyan to check valid specifications that TLC rejects.

### 1.3. Differences not filed

| Count | Cause | Example |
|---:|---|---|
| 22 | [`tlc-012`](../../findings/TLC/tlc-012.md): TLC rejects `WF_v(A)` whose action leaves a variable of `v` unprimed; Manyan checks the fairness | `217a773b` |
| 11 | Check order: TLC reports an invariant (5) or property (1) violation of an initial state before an error that both report without it; Manyan reports an invariant (4) or property (1) violation before an error that both report without it | `20f14164`, `21059438` |
| 6 | A constant property ([constant-property-tlc-rejects](../../conformance/constant-property-tlc-rejects.md)): TLC rejects it as trivially false (5) or a tautology (1); Manyan checks it | `29b19c6d` |
| 2 | TLC evaluates a variant's value that Manyan does not: redefining `Variant` to force it gives TLC's error in Manyan. Manyan follows TLC on every row of [lazy-function-constructor](../../conformance/lazy-function-constructor.md); not reduced | `2a825e3e` |

The Manyan crashes where TLC did not crash, other than the 5 segmentation faults of
`manyan-024`:

| Count | Cause | Example |
|---:|---|---|
| 4 | The 8,192 MB limit killed Manyan where TLC stopped on an evaluation error in the initial states. Two exhaust the memory with only the `SPECIFICATION`, two only with the invariant or property; not reduced | `ce7e260c` |
| 2 | TLC rejects `WF_v(A)` of [`tlc-012`](../../findings/TLC/tlc-012.md); Manyan checks the specification and times out | `3d4dbcdf` |
| 1 | [`tlc-026`](../../findings/TLC/tlc-026.md): the same property error on an initial state exits 75 in TLC with the invariant, which meets `ENABLED` in the replay, and 255 without it; Manyan exits 255 in both | `3eb865e7` |
| 1 | An error in `Next`: TLC exits 75, Manyan 255, but only when the configuration checks the `PROPERTY`, the class of corpus94/95. Reduced below; not filed | `3fa4507c` |
| 1 | Check order: different first errors, a tuple index in TLC, a `CASE` under `ENABLED` in Manyan | `ceabf074` |
| 1 | The campaign's TLC exited 75 with Manyan's error; reruns of TLC here exit 255, as Manyan does. Not investigated | `b9c46cfc` |

`3fa4507c` reduces to `Next == x' = [t \in {"1"} |-> 1][""]` with `Init == x = 0`, `Spec ==
Init /\ [][Next]_x` and `PROPERTY Prop`. TLC's exit status for this error in `Next` depends on
the form of `Prop`, through what its call-stack replay meets after the error, the mechanism of
[`tlc-007`](../../findings/TLC/tlc-007.md) and [`tlc-026`](../../findings/TLC/tlc-026.md). Manyan
follows that rule only in part, in both directions:

| `Prop` | TLC | Manyan |
| --- | --- | --- |
| `x = 0`, `[]<>(x = 0)`, `<>[](x = 0)` | 75 | 75 |
| `SF_x(TRUE)`, `~SF_x(TRUE)`, `SF_x(TRUE) \/ FALSE` | 255 | 255 |
| `IF 0 < x THEN SF_x(TRUE) ELSE FALSE` | 75 | 255 |
| `WF_x(TRUE)`, `IF x = 0 THEN WF_x(TRUE) ELSE FALSE` | 255 | 75 |
| `IF 0 < x THEN WF_x(TRUE) ELSE FALSE` | 75 | 75 |

The row with `IF 0 < x` holds in no behavior: TLC prints "Temporal property Prop was violated"
after the error, and exits 75. A Manyan finding would ask it to copy a replay artifact; whether
TLC's property-dependent status is a TLC defect is open (see Follow-ups).

### 1.4. Findings of the other checkers

The reproduction of every finding of tlx (17), ttla (17), tla-rs (13), everystate (9), IronTLA
(15) and WarpSpec (12) was run on TLC and on Manyan `v0.27.0` and `5d72daf`: 84 modules, as each
finding writes them, with FuzzTLA's `Variants.tla`, `Apalache.tla` and `RecursionTLC.tla` beside
them. Manyan gives TLC's exit status on 80. The other 4, the same on both Manyan revisions:

| Finding of | TLC | Manyan | Manyan finding |
|---|---|---|---|
| [`tlx-014`](../../findings/tlx/tlx-014.md) | 0 | 75 | [`manyan-022`](../../findings/manyan/manyan-022.md), §1.1 |
| [`tla-rs-009`](../../findings/tla-rs/tla-rs-009.md) | 75 | 0 | [`manyan-027`](../../findings/manyan/manyan-027.md), §1.1 |
| [`ttla-014`](../../findings/ttla/ttla-014.md) | 12 | 75 | [`manyan-028`](../../findings/manyan/manyan-028.md) |
| [`ttla-017`](../../findings/ttla/ttla-017.md) | 12 | 75 | [`manyan-029`](../../findings/manyan/manyan-029.md) |

On the variant rows of these findings Manyan gives the other checker's result, except that it
refuses `SUBSET` from 25 elements, where ttla does from 27, and also when the body does not
mention the bound variable. No corpus114-manyan entry has the shapes of `manyan-028` or
`manyan-029`. The [cross-check of the generic checkers](cross-check-generic-checkers.md) extends this pass to
every checker against every other. Run under an 8 GB address-space limit, nine of the liveness reproductions crashed
Manyan with a segmentation fault; without the limit all nine give TLC's exit status.

## 2. TLC

### 2.1. Crashes

| Count | Cause | Document |
|---:|---|---|
| 3,976 | Evaluation error while checking liveness, escaped as error 1000 | [`tlc-010`](../../findings/TLC/tlc-010.md) |
| 2,734 | Evaluation error in a constant eventuality, escaped as error 1000 | [`tlc-009`](../../findings/TLC/tlc-009.md) |
| 1,233 | A standard-module error that exits 255 | [`tlc-002`](../../findings/TLC/tlc-002.md) |
| 321 | "must be of forms" (254) or "cannot handle" (67), left `NEW` by the triager | [tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md) |
| 17, 8, 7, 1, 1 | as triaged | [`tlc-performance-001`](../../findings/tlc-performance/tlc-performance-001.md), [`tlc-012`](../../findings/TLC/tlc-012.md), [`tlc-003`](../../findings/TLC/tlc-003.md), [`tlc-performance-003`](../../findings/tlc-performance/tlc-performance-003.md), [`tlc-001`](../../findings/TLC/tlc-001.md) |
| 7 | Java heap exhausted, left `NEW` | none, large values |

Manyan's outcomes on the TLC crashes: on 7,754 it crashed too, with TLC's first error on 7,044;
the other 710 were not examined one by one, most differ only in where the stored TLC output
begins. On 518 it failed with exit 75, on 486 of them `tlc-010` entries; on 492 it prints TLC's
error. On 33 it passed or found a counterexample, on entries of `tlc-performance-001`, `tlc-012`,
`tlc-009` and `tlc-010`.

### 2.2. Failures

The 11 `02tlc-fail` and 4 `02tlc-counterexample` entries are entries on which Manyan crashed;
§1.2 and §1.3 attribute them.

## Follow-ups

- **Finish the campaign.** This report covers 37% of `max_entries`; a final report should
  recount every row.
- **Rerun at Manyan head.** `manyan-024` to `manyan-026` are fixed by `v0.29.3`; a campaign at
  `v0.30.0` or later would show the remaining defects at scale without them, and measure the
  temporal formulas that head now checks where TLC rejects them.
- **TLC's exit status after an error in `Next`.** The `3fa4507c` table shows TLC's exit status
  for the same error depending on the form of an unrelated property. Decide whether it is a TLC
  finding, in the family of `tlc-007` and `tlc-026`, before asking Manyan to follow it.
- **Variant rows of the other checkers' findings.** §1.4 ran each finding's reproduction, and
  the variant rows only of the four that differ; a row of another finding may still separate
  Manyan from TLC.
- **Triager rules.** The triager leaves the temporal-formula limits `NEW` and has no rules for
  the generic checker.

## Method

- **Triage.** `script/triager.py` classified every crash, failure and aggregator entry.
- **Export.** `fuzztla export-db --no-lock` exported the 374,550 entries of the running campaign
  for the outcome pairs.
- **Rendering.** 963 entries were decoded and rendered in one JVM per shard with FuzzTLA
  `b5e72e3a`, each as `FuzzInput.tla` and `FuzzInput.cfg`, with `Apalache.tla`, `Variants.tla`
  and `RecursionTLC.tla`.
- **Manyan reruns.** `v0.27.0` (`faa057b`) and `5d72daf`, built with `make manyan-build` on
  aarch64 Linux, with the corpus's command line and a 300 s limit; the bisection built every
  step the same way.
- **TLC reruns.** The corpus's `tla2tools.jar` on OpenJDK 25.0.5.1, with `-workers 1 -deadlock
  -fp 37 -seed 2611017101002162533`.
- **Variants.** For every aggregator entry with an evaluation error on one side, the
  configuration was rerun on both tools without its `INVARIANT` and without its `PROPERTY`,
  which separates evaluation from check order. Variant values were forced by redefining
  `Variant(t, v)` as `IF v = v THEN [x \in {t} |-> v] ELSE [x \in {t} |-> v]`.
- **Reduction.** Line-based delta debugging with Manyan and TLC as the predicate, then by hand.
