# corpus114-manyan: a pbt campaign of TLC against Manyan v0.27.0

This report covers corpus114-manyan, a `pbt` campaign of `module` entries that runs TLC `7c00e6c`
against Manyan `v0.27.0` as the generic checker
([ADR 0033](../decisions/0033-generic-checker.md)) with `errors = "exact"`. The campaign
finished with 1,001,101 entries. An interim version of this report covered the snapshot of
2026-12-18 13:56 (CET), 374,550 entries; this version recounts every row and triages the entries
added after it. Every Manyan result was rerun on `v0.27.0` and on soasme/manyan `29cd986` (after
`v0.30.1`), the head of `main` on 2026-12-19; the interim entries were also rerun on `5d72daf`
(version 0.30.0).

"Known" means recorded in [`findings/`](../../findings/) or
[`conformance/`](../../conformance/) at FuzzTLA `ebce4a11`, in an earlier triage report, or fixed
upstream in soasme/manyan by 2026-12-19.

## Summary

- **Manyan, new in the finished campaign.** Three defects, all still in `29cd986`:
  - [`manyan-030`](../../findings/manyan/manyan-030.md), 2 entries: when an initial state
    already violates a property that TLC checks with its tableau, as `IF x = 1 THEN [](...) ELSE
    FALSE`, TLC reports the violation, exit 12. Manyan evaluates the property in later states and
    stops on an error there, exit 255. The case of an error in `Next` is
    [`manyan-028`](../../findings/manyan/manyan-028.md), which `v0.30.1` fixes.
  - [`manyan-031`](../../findings/manyan/manyan-031.md), 1 entry: a state value `[Int -> {3}]`,
    a function set with a one-element range over a domain TLC cannot enumerate, exits 255 with
    "TLC threw an unexpected exception" where TLC prints "TLC was unable to fingerprint." and
    exits 75.
  - [`manyan-032`](../../findings/manyan/manyan-032.md), 3 entries: a segmentation fault, a null
    read in `force`, when an evaluation error occurs in a property subformula that Manyan
    evaluates without a state while it builds the tableau formula. A fourth crash, `eb004784`,
    has the same null read while Manyan splits `Next`; it was not reduced.
- **Manyan, interim findings fixed upstream since.** Manyan `v0.30.1` (2026-12-19) fixes
  [`manyan-022`](../../findings/manyan/manyan-022.md),
  [`manyan-023`](../../findings/manyan/manyan-023.md),
  [`manyan-028`](../../findings/manyan/manyan-028.md) and
  [`manyan-029`](../../findings/manyan/manyan-029.md), by `8f3a82a`, `79d1941`, `771b357` and
  `215efa4`; its changelog names them. It keeps
  [`manyan-027`](../../findings/manyan/manyan-027.md) by design, as the definition of the
  nested quantifier. All five are closed, and FuzzTLA now pins Manyan `v0.30.1`; the three new
  findings reproduce on it.
- **Recurring known defects.** `manyan-027` is the largest Manyan class, 65 entries, 41 of them
  after the snapshot, with the empty bound also written as `label :: {}`, `UNION ({})`,
  `DOMAIN (<<>>)` and `SeqToSet(<<>>)`. After the snapshot, 11 more entries have the shape of
  `manyan-022`, 3 of `manyan-023`, 2 of `manyan-028` (the first in the corpus), 9 of
  `manyan-024` and 1 of `manyan-025`.
- **No verdict disagreement is otherwise a Manyan defect.** Of the 174 aggregator deviations,
  63 are [`tlc-012`](../../findings/TLC/tlc-012.md), 12 check order and 12 constant properties
  that TLC rejects; 3 are not reduced (§1.3).
- **Manyan reproduces TLC's diagnostics.** On 22,007 of the 22,894 entries where both tools
  crashed, they print the same first error; on 1,481 of the 1,602 new entries where TLC crashed
  and Manyan did not, Manyan prints TLC's error.
- **TLC.** No new TLC defect. The 861 crashes that the triager leaves `NEW` are TLC's
  temporal-formula limits (841) and Java heap exhaustion (20); the others are the known
  `tlc-010` (12,553), `tlc-009` (7,766), `tlc-002` (3,725) and smaller groups.

## Setup

| Item | Value |
|---|---|
| Technique, kind | `pbt`, `module`; `ignore = ["unbound", "exotic"]`; `always`, `eventually`, `leads_to` and `enum_set` weighted ×16, `name` ×8; the `recursion` library as custom operators, `link = "diff"` |
| Generator | `max_steps = 5`, `max_variables = 3`, `integer_literals = "boundary"`, `max_collection_size = 8`, seed `3925713517892071502`; generations of 1,000 with `feedback_ratio = 0.5` |
| Checkers | `tlc` (1 worker) and `generic` (16 concurrent invocations, 8,192 MB); timeouts 300 s for both |
| Known-defect quarantine | `signatures/known-defects.toml`; 1,101 entries kept in `00-known-defects` |
| TLC | `tools/tla2tools.jar`, tlaplus/tlaplus `7c00e6c` (`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16), `-fp 37` |
| Manyan | `tools/manyan`, soasme/manyan `v0.27.0` (`faa057ba01223cb2b23511bc136f6e598b12036e`, 2026-12-14), an x86-64 build; arguments `-workers 1 -deadlock -config {config} {module}`, `errors = "exact"` |
| Apalache | not run |
| FuzzTLA | `b5e72e3a` rendered the entries; its generator and libraries are those of `f70b4006`, which corpus113-manyan ran |
| Run | from 2026-12-18 07:56 (CET) on an x86-64 Linux host, to `max_entries = 1000000` |

| Directory | Entries | Classified by the triager | `NEW` after triage |
|---|---:|---:|---:|
| `01parser-fail` | 142 | not read | — |
| `02tlc-crash` | 25,047 | 24,184 | 861 (and 2 timeouts) |
| `02tlc-fail`, `02tlc-counterexample` | 30, 14 | 30, — | 0 |
| `02gen-crash` | 22,938 | 1 (timeout) | 22,937 |
| `02gen-fail` | 2,048 | 0 | 2,048 |
| `02gen-counterexample`, `02gen-pass` | 54, 51 | — | — |
| `03aggregator-fail` | 174 | 152 | 22 |

The triager has no rules for the generic checker. The entries split by outcome pair; `spec_eval`
and `parse` are FuzzTLA's failure codes for exit 75 and for 150 or 151:

| TLC | Manyan | Aggregator | Entries |
|---|---|---|---:|
| fail (`spec_eval`) | fail (`spec_eval`) | pass | 388,209 |
| counterexample | counterexample | pass | 251,724 |
| pass | pass | pass | 224,908 |
| fail (`parse`) | fail (`parse`) | pass | 109,706 |
| crash | crash | — | 22,894 |
| crash | fail | — | 2,048 |
| crash | counterexample, pass | — | 54, 51 |
| fail, counterexample | crash | — | 30, 14 |
| fail (`parse`), (`spec_eval`) | fail (the other code) | pass | 36, 10 |
| both completed, different verdicts (`03aggregator-fail`) | | fail | 174 |
| parser failed | | — | 142 |
| known defect, quarantined | | — | 1,101 |

## 1. Manyan

The interim report triaged 963 entries. The 1,734 entries added after the snapshot in the
directories below were rendered and rerun on Manyan `v0.27.0` and `29cd986`: 103 aggregator
deviations, 29 Manyan crashes where TLC did not crash, and 1,602 TLC crashes where Manyan failed
or completed. Every rerun on `v0.27.0` gave the stored Manyan verdict.

### 1.1. New findings

| Finding | Entries | TLC | Manyan `v0.27.0` and `29cd986` |
|---|---|---|---|
| [`manyan-030`](../../findings/manyan/manyan-030.md) | `0762c419`, `cbe75b54` | 12, violated in the initial state | 255, an error in the property in a later state |
| [`manyan-031`](../../findings/manyan/manyan-031.md) | `0e9cd46b` | 75, unable to fingerprint `[Int -> {3}]` | 255, unexpected exception |
| [`manyan-032`](../../findings/manyan/manyan-032.md) | `b682db8e`, `7183abb7`, `e7daf228` | 75 | 139, segmentation fault |

`manyan-030` was confirmed by removing the `PROPERTY`: both tools then pass. Its reduction shows
that `771b357`, the fix of `manyan-028`, covers an error in `Next` but not in the property.
`manyan-032` was reduced from `b682db8e` with Manyan's exit 139 as the predicate, first by lines,
then by tokens, then by replacing bracketed groups with constants; the reduced property crashes
Manyan in a module of its own. `7183abb7` reduces to a different property with the same crash
site, `e7daf228` crashes on the same call chain, and none is fixed by `38a1d5c`, the fix of
`manyan-024`.

### 1.2. Known findings in the new entries

| Finding | New entries | TLC | Manyan `v0.27.0` | Manyan `29cd986` |
|---|---|---|---|---|
| [`manyan-027`](../../findings/manyan/manyan-027.md) | 41, e.g. `0903fdc5` | 75 | pass, violation, or 255 | the same |
| [`manyan-022`](../../findings/manyan/manyan-022.md) | 11, e.g. `05463784` | pass or violation | 75 or 255 | TLC's result |
| [`manyan-024`](../../findings/manyan/manyan-024.md) | 9, e.g. `04e780ae` | violation or 75 | 139 | TLC's result |
| [`manyan-023`](../../findings/manyan/manyan-023.md) | 3, e.g. `047a3f4f` | 75 | pass or violation | TLC's result |
| [`manyan-028`](../../findings/manyan/manyan-028.md) | `eff65d25`, `02165836` | 12 | 75, 255 | 12 |
| [`manyan-025`](../../findings/manyan/manyan-025.md) | `89481ce3` | 12 | 151, trivially false | 12 |

Each was attributed by building the commits between `5d72daf` and `2b31769` (`v0.30.1`) and
rerunning: the `manyan-022`, `manyan-023` and `manyan-028` entries change to TLC's result at
`8f3a82a`, `79d1941` and `771b357`. The `manyan-024` entries crash on `fafce5f` and give TLC's
exit status on `38a1d5c`; `89481ce3` exits 151 on `v0.29.1` and 12 on `v0.29.2`. For
`manyan-027`, replacing the empty first bound with `{0}` gives TLC's error in Manyan on all 41.
Two of them, `57de79c5` and `92fa2dce`, are Manyan crashes: the configuration also checks a
property, and Manyan exits 255 where TLC fails in the initial states.

The reproduction and the variant rows of `manyan-022`, `manyan-023`, `manyan-028` and
`manyan-029` give TLC's exit status on `29cd986`; the four findings are closed.

### 1.3. Differences not filed

The aggregator deviations, all 174:

| Count | Cause | Example |
|---:|---|---|
| 63 | `manyan-027` | `2315d3c7` |
| 63 | [`tlc-012`](../../findings/TLC/tlc-012.md): TLC rejects `WF_v(A)` whose action leaves a variable of `v` unprimed; Manyan checks the fairness | `217a773b` |
| 12 | `manyan-022` | `f645a48d` |
| 12 | Check order: TLC reports an evaluation error or an initial-state violation before what Manyan reports, and the two agree on each part alone | `20f14164` |
| 12 | A constant property ([constant-property-tlc-rejects](../../conformance/constant-property-tlc-rejects.md)): TLC rejects it as trivially false or a tautology; Manyan checks it | `29b19c6d` |
| 5, 2, 1, 1 | `manyan-023`, `manyan-025`, `manyan-026`, `manyan-028` | `20d39c64` |
| 2 | TLC evaluates a variant's value that Manyan does not; redefining `Variant` to force it gives TLC's error in Manyan. Not reduced | `2a825e3e` |
| 1 | Manyan reports TLC's fingerprint error "Attempted to compare overridden value Nat with non-overridden value" in the initial predicate; TLC passes without the property. Reduced to a 1,400-character initial predicate, not further | `3459235f` |

`3459235f` keeps, after reduction, an `IF` whose two branches are equal, inside the key of an
`EXCEPT` in the first bound of a set map; the error comes from a set that contains `Nat`. Simple
forms of that set give the same result in both tools.

The Manyan crashes where TLC did not crash, all 44, other than the findings above:

| Count | Cause | Example |
|---:|---|---|
| 5 | An evaluation error that both report: TLC exits 75, Manyan 255, but only when the configuration checks the `PROPERTY`; the class of `3fa4507c` in the interim report, where TLC's status depends on the form of the property | `5540bcd6` |
| 4 | [`tlc-012`](../../findings/TLC/tlc-012.md): TLC rejects the fairness; Manyan checks it and times out (2) or meets another error (2) | `3d4dbcdf` |
| 5 | The 8,192 MB limit killed Manyan where TLC stopped on an evaluation error | `ce7e260c` |
| 3 | [`tlc-026`](../../findings/TLC/tlc-026.md): the same error; TLC's exit 75 comes from `ENABLED`, met in its replay of the trace; Manyan exits 255 | `3eb865e7` |
| 1 | `eb004784`: a segmentation fault with the null read of `manyan-032`, in `split_next`; not reduced | `eb004784` |
| 1, 1 | Check order; the campaign's TLC exited 75 where reruns exit 255, as Manyan does | `ceabf074`, `b9c46cfc` |

The 1,602 new TLC crashes where Manyan did not crash: Manyan `v0.27.0` failed on 1,527
(one with exit 151), passed or found a counterexample on 69, and was killed at the memory limit
on 6. On 1,481 it
prints TLC's error, 1,460 of them `tlc-010` entries. Of the 24 `tlc-009` and `tlc-010` entries
where Manyan passed or found a violation, 17 apply `WF_c(UNCHANGED e)` to a non-variable `e`,
whose `ENABLED` TLC cannot evaluate (`tlc-012`); Manyan's result is correct. 4 fail in TLC
while it evaluates the property before computing initial states, the mechanism of
[`tlc-009`](../../findings/TLC/tlc-009.md), and 3 are check order. The other 45 are `tlc-performance-001` (35), where Manyan completes,
`tlc-012` (6), [`tlc-019`](../../findings/TLC/tlc-019.md) (2), `tlc-performance-002` (1) and a
temporal formula that TLC rejects and Manyan checks (1).
On 4 `tlc-002` entries `v0.27.0` exited 75 and `29cd986` exits 255, as TLC does.

### 1.4. Findings of the other checkers

For the interim report, the reproduction of every finding of tlx (17), ttla (17), tla-rs (13), everystate (9), IronTLA
(15) and WarpSpec (12) was run on TLC and on Manyan `v0.27.0` and `5d72daf`: 84 modules, as each
finding writes them, with FuzzTLA's `Variants.tla`, `Apalache.tla` and `RecursionTLC.tla` beside
them. Manyan gives TLC's exit status on 80. The other 4, the same on both Manyan revisions:

| Finding of | TLC | Manyan | Manyan finding |
|---|---|---|---|
| [`tlx-014`](../../findings/tlx/tlx-014.md) | 0 | 75 | [`manyan-022`](../../findings/manyan/manyan-022.md), §1.2 |
| [`tla-rs-009`](../../findings/tla-rs/tla-rs-009.md) | 75 | 0 | [`manyan-027`](../../findings/manyan/manyan-027.md), §1.2 |
| [`ttla-014`](../../findings/ttla/ttla-014.md) | 12 | 75 | [`manyan-028`](../../findings/manyan/manyan-028.md) |
| [`ttla-017`](../../findings/ttla/ttla-017.md) | 12 | 75 | [`manyan-029`](../../findings/manyan/manyan-029.md) |

On the variant rows of these findings Manyan gives the other checker's result, except that it
refuses `SUBSET` from 25 elements, where ttla does from 27, and also when the body does not
mention the bound variable. The interim snapshot had no entry with the shapes of `manyan-028` or
`manyan-029`; the finished campaign has 2 of `manyan-028` (§1.2) and none of `manyan-029`. The [cross-check of the generic checkers](cross-check-generic-checkers.md) extends this pass to
every checker against every other. Run under an 8 GB address-space limit, nine of the liveness reproductions crashed
Manyan with a segmentation fault; without the limit all nine give TLC's exit status.

### 1.5. Upstream

No soasme/manyan issue covers `manyan-030` to `manyan-032` on 2026-12-19; all 41 issues of the
tracker are closed. The `v0.30.1` changelog, "Fixes for the open `manyan` findings of
model-checker-hardening", names `manyan-022`, `manyan-023`, `manyan-028`, `manyan-029`, and
`manyan-027` as kept by design. The Manyan author closed the five findings and moved the pin in
`checkers/manyan` to `v0.30.1` (`2b31769`) in this repository.

## 2. TLC

### 2.1. Crashes

| Count | Cause | Document |
|---:|---|---|
| 12,553 | Evaluation error while checking liveness, escaped as error 1000 | [`tlc-010`](../../findings/TLC/tlc-010.md) |
| 7,766 | Evaluation error in a constant eventuality, escaped as error 1000 | [`tlc-009`](../../findings/TLC/tlc-009.md) |
| 3,725 | A standard-module error that exits 255 | [`tlc-002`](../../findings/TLC/tlc-002.md) |
| 841 | "must be of forms" (681) or "cannot handle" (160), left `NEW` by the triager | [tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md) |
| 86, 27, 18, 3, 2, 2, 1, 1 | as triaged | [`tlc-performance-001`](../../findings/tlc-performance/tlc-performance-001.md), [`tlc-003`](../../findings/TLC/tlc-003.md), [`tlc-012`](../../findings/TLC/tlc-012.md), [`tlc-performance-002`](../../findings/tlc-performance/tlc-performance-002.md), [`tlc-performance-003`](../../findings/tlc-performance/tlc-performance-003.md), [`tlc-019`](../../findings/TLC/tlc-019.md), [`tlc-018`](../../findings/TLC/tlc-018.md), [`tlc-001`](../../findings/TLC/tlc-001.md) |
| 20, 2 | Java heap exhausted, and timeouts, left `NEW` | none, large values |

Manyan's outcomes on the TLC crashes: on 22,894 it crashed too, with TLC's first error on
22,007; most of the other 887 print no diagnostic in either tool (592), or TLC's `tlc-012`
message where Manyan reports the unbound primed variable (161). On 2,048 it failed and on 105 it
passed or found a counterexample (§1.3).

### 2.2. Failures

The 30 `02tlc-fail` and 14 `02tlc-counterexample` entries are entries on which Manyan crashed;
§1.1 to §1.3 attribute them.

## Follow-ups

- **Reduce the unreduced entries.** `3459235f` and `eb004784` each keep an `IF` with equal
  branches after reduction, as the `manyan-032` properties do; a structural reducer over the IR
  would finish them faster than text-based reduction.
- **Rerun at Manyan head.** `v0.30.1` fixes the four findings above; a campaign on it would show
  `manyan-027`, `manyan-030` to `manyan-032` at scale without them.
- **TLC's exit status after an error in `Next`.** As in the interim report, TLC's status for the
  same error depends on the form of an unrelated property (5 more entries here). Decide whether
  it is a TLC finding, in the family of `tlc-007` and `tlc-026`, before asking Manyan to follow
  it.
- **Triager rules.** The triager leaves the temporal-formula limits `NEW` and has no rules for
  the generic checker.

## Method

- **Triage.** `script/triager.py` classified every crash, failure and aggregator entry of the
  finished corpus.
- **Counts.** The outcome pairs were counted from the stages of every corpus envelope; the
  interim report used `fuzztla export-db`.
- **Rendering.** The 1,734 new entries were decoded and rendered in one JVM per shard with
  FuzzTLA `b5e72e3a`, each as `FuzzInput.tla` and `FuzzInput.cfg`, with `Apalache.tla`,
  `Variants.tla` and `RecursionTLC.tla`.
- **Manyan reruns.** `v0.27.0` (`faa057b`), `29cd986`, and every code commit from `5d72daf` to
  `2b31769`, built with `make manyan-build` on aarch64 Linux, with the corpus's command line, a
  300 s limit and a 4 GB memory cgroup.
- **TLC reruns.** The corpus's `tla2tools.jar` on OpenJDK 25.0.5.1, with `-workers 1 -deadlock
  -fp 37 -seed 2611017101002162533`.
- **Variants.** For every entry with an evaluation error on one side, the configuration was rerun
  on both tools without its `INVARIANT` and without its `PROPERTY`; empty first bounds were
  replaced with `{0}`.
- **Reduction.** Delta debugging over lines, then over tokens, then replacement of bracketed
  groups with constants, with Manyan (and TLC where needed) as the predicate, then by hand.
