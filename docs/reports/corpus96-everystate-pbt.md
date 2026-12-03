# corpus96-everystate: a pbt campaign of TLC against everystate v0.4.6

This report records what corpus96-everystate found. corpus96-everystate is the first campaign
of TLC against [everystate](https://github.com/mattzcarey/everystate), a TLC-compatible model
checker written in Rust, run as the generic checker
([ADR 0033](../decisions/0033-generic-checker.md)). It is a `pbt` campaign of 500,000 `module`
entries against TLC `faafd17` and everystate `v0.4.6`. Every everystate result in this report
was also checked on everystate `d3cbb45`, the head of `main` on 2026-12-03. The report covers
both tools:
1. everystate's disagreements with TLC;
2. TLC's failures, and whether any of them is new.

"Known" means recorded in [`findings/`](../../findings/) or
[`conformance/`](../../conformance/) at FuzzTLA `26cae06e`, or in an earlier triage report.

## Summary

- **everystate, new defects.** Four findings, all reproducing on `d3cbb45`:
  - [`everystate-001`](../../findings/everystate/everystate-001.md), 1 entry: `UNCHANGED` of an
    expression that contains a `LET` fails with "the identifier x is either undefined".
  - [`everystate-002`](../../findings/everystate/everystate-002.md), 2 entries: everystate
    evaluates the consequent of `[]P ~> Q` when `[]P` never holds, the mechanism of
    [`manyan-017`](../../findings/manyan/manyan-017.md).
  - [`everystate-003`](../../findings/everystate/everystate-003.md), 3 entries: everystate
    evaluates `A` of `<<A>>_v` on steps that leave `v` unchanged; it can hide a liveness
    counterexample behind an error.
  - [`everystate-004`](../../findings/everystate/everystate-004.md): evaluation errors exit
    255, where TLC exits 75. This is why the campaign ran with `errors = "nonzero"`.
- **everystate, conformance.** `0^0` is 1 in everystate and undefined in TLC (66 entries,
  [zero-power-zero-everystate](../../conformance/zero-power-zero-everystate.md)). The tools
  defer different subexpressions, so an undefined value stops one tool and not the other
  ([lazy-function-constructor](../../conformance/lazy-function-constructor.md), 2 reduced
  entries). everystate compares an infinite set with the finite sets of a set literal, where TLC
  does not, and the other way round
  ([finite-set-containing-infinite-set](../../conformance/finite-set-containing-infinite-set.md#everystate),
  3 and 9 entries).
- **No disagreement in verdict on a well-defined specification.** Every aggregator deviation is
  explained by one of the above, a documented TLC restriction or limit, or an undefined
  subexpression that one tool evaluates and the other does not. All 117,626 searches that both
  tools completed reached the same number of distinct states.
- **everystate is fast.** It took 527 minutes of worker time against TLC's 8,202.
- **TLC.** No new TLC defect. 11,722 crashes reject a temporal formula of a documented shape
  ([tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md)); the
  others are the known [`tlc-010`](../../findings/TLC/tlc-010.md) (10,811),
  [`tlc-009`](../../findings/TLC/tlc-009.md) (3,909), [`tlc-002`](../../findings/TLC/tlc-002.md)
  (1,228), and small groups.

## Setup

| Item | Value |
|---|---|
| Technique, kind | `pbt`, `module`; `ignore = ["unbound", "exotic"]`; `always`, `eventually`, `leads_to` and `enum_set` weighted ×16, `name` ×8 |
| Generator | `max_steps = 5`, `max_variables = 3`, `integer_literals = "boundary"`, `max_collection_size = 8`, seed `1184594907433574903` |
| Checkers | `tlc` (1 worker, 4,096 MB) and `generic` (2 concurrent invocations, 4,096 MB enforced by a cgroup scope); no `apalache`, no `tlcn`; timeouts 300 s for both |
| Known-defect quarantine | none (`known_defects = []`) |
| TLC | `tools/tla2tools.jar`, tlaplus/tlaplus `faafd17` (`faafd1753ce53f89ea378419a697cfd2c905f3b7`, tla2tools 2026-12-01), `-fp 98` |
| everystate | `tools/everystate-d29a5f40b0c0`, mattzcarey/everystate `d29a5f40b0c0f05a664d0fda877342ef8fb05564` (`v0.4.6`, 2026-12-01), an x86-64 build; arguments `-workers 1 -deadlock -config {config} {module}`, `errors = "nonzero"` |
| Apalache | not run; the corpus holds the Apalache `0.63.0` (`67b8ec69`) JAR only because `init` copies it |
| FuzzTLA | `26cae06e`, used to render and match the entries. It decoded all 527,964 entries without a replay failure, and every rerun reproduced the stored outcome |
| Run | 2026-12-02 17:55 to 23:54 (CET), until `max_entries = 500000` |

With `errors = "nonzero"` (ADR 0033 §7), everystate records a pass or a failure with code 1,
and the aggregator compares only whether each tool passes, and the state counts of completed
searches.

| Directory | Entries | Classified by the triager | `NEW` after triage |
|---|---:|---:|---:|
| `01parser-fail` | 145 | not read | — |
| `02tlc-crash` | 27,700 | 15,961 | 11,739 |
| `02gen-crash` | 1 | 0 | 1 |
| `02gen-fail` | 26,822 | 0 | 26,822 |
| `02gen-pass` | 877 | — | — |
| `03aggregator-fail` | 1,996 | 1,976 | 20 |

The 499,855 checked entries split by outcome pair:

| TLC | everystate | Aggregator | Entries |
|---|---|---|---:|
| fail (`spec_eval`) | fail | pass | 201,344 |
| pass | pass | pass | 117,626 |
| counterexample | fail | pass | 102,477 |
| fail (`parse`) | fail | pass | 48,712 |
| fail (`parse`) | pass | fail | 1,422 |
| fail (`spec_eval`) | pass | fail | 554 |
| pass | fail | fail | 20 |
| crash | fail | — | 26,822 |
| crash | pass | — | 877 |
| crash | crash | — | 1 |

The generic stage records no output for a failure, and the TLC stage none for a failure or an
aggregator entry. All aggregator entries, the TLC crashes that everystate passed and the
everystate failures on TLC crashes were therefore rendered and rerun, see [Method](#method).

## 1. everystate

### 1.1. New findings

The 20 entries on which TLC passed and everystate failed:

| Count | Cause | Example |
|---:|---|---|
| 1 | [`everystate-001`](../../findings/everystate/everystate-001.md): `UNCHANGED` of a `LET` | `e54c9ed1` |
| 2 | [`everystate-002`](../../findings/everystate/everystate-002.md): the consequent of `[]P ~> Q`, with `[]P` never holding | `dd95cec5`, `0f6af482` |
| 3 | [`everystate-003`](../../findings/everystate/everystate-003.md): `A` of `<<A>>_v` on a step that leaves `v` unchanged | `8b7b2f58`, `d8b069bb`, `c81b3b6e` |
| 3 | An infinite set compared inside a set literal ([conformance](../../conformance/finite-set-containing-infinite-set.md#everystate)): `IsFiniteSet({Int, {step}, ...})` (2), `STRING` (1) | `67059e32` |
| 2 | A function constructor that TLC leaves unevaluated inside a tuple ([conformance](../../conformance/lazy-function-constructor.md)) | `2ff4dcb0`, `ceb98dae` |
| 9 | Not reduced, see below | `49369a4e` |

The property-dependent rows were separated by rerunning each entry without its `PROPERTY`:
the entries of `everystate-002` and `everystate-003` pass without it, the other 15 do not.
The 9 unreduced entries fail in the invariant, the initial predicate or the next-state
relation, on an undefined subexpression: a `CHOOSE` without a witness (4), a `CASE` without a
matching arm (1), `Head` of the empty sequence (1), and a variant or function applied outside
its domain (3). In `49369a4e` and `0b98e9da`, the failing application is the sequence argument
of `ApaFoldSeqLeft` inside a `CASE` guard that TLC does not evaluate. Line-based delta
debugging stopped at 500 to 650 lines. A probe of IF, `=>`, `\A` and `\E`, `CHOOSE`, set
filters, set maps and folds found everystate evaluating exactly what TLC evaluates; the
differences found are those of the conformance document. Manyan `v0.20.3` passes all 9, as
TLC does.

[`everystate-004`](../../findings/everystate/everystate-004.md) has no entry count in this
corpus, since `errors = "nonzero"` hides the exit status. In a 1,000-entry trial with
`errors = "exact"`, 446 entries were everystate crashes at exit 255 where TLC reported an
evaluation failure.

### 1.2. Conformance differences

The 554 entries on which TLC failed with `spec_eval` and everystate passed:

| Count | Cause | `d3cbb45` | Document |
|---:|---|---|---|
| 439 | An integer literal outside TLC's 32-bit range: TLC fails with "TLC can't handle a number this big", `v0.4.6` accepts it | fails as TLC does | [integer-outside-tlc-range](../../conformance/integer-outside-tlc-range.md) |
| 66 | `0^0`: TLC reports it undefined, everystate evaluates it to 1 | unchanged | [zero-power-zero-everystate](../../conformance/zero-power-zero-everystate.md) |
| 9 | An infinite set compared with a finite set: TLC compares, everystate does not | unchanged | [finite-set-containing-infinite-set](../../conformance/finite-set-containing-infinite-set.md#everystate) |
| 37 | An undefined subexpression that TLC evaluates and everystate does not: function application outside the domain (16), `CASE` without a matching arm (15), `CHOOSE` without a witness (4), `Head(<<>>)` (1), division by zero (1). Not reduced | unchanged | [lazy-function-constructor](../../conformance/lazy-function-constructor.md) |
| 3 | TLC rejects a tautological property | unchanged | [constant-property-tlc-rejects](../../conformance/constant-property-tlc-rejects.md) |

One shape of the 37 is everystate's built-in `Variant`, which defers its value under
`VariantTag`: `VariantTag(Variant("T", f["ZH"]))` fails on TLC and passes on everystate.

### 1.3. Differences not filed

The 1,422 entries on which TLC failed with `parse` and everystate passed have no initial
state: everystate reports 0 distinct states for every one. TLC rejects a constant-level
formula before it computes any state: an invariant equal to `FALSE` (1,205,
[constant-false-invariant](../../conformance/constant-false-invariant.md)), a property equal to
`FALSE` (187) or a specification that is trivially false (30,
[constant-property-tlc-rejects](../../conformance/constant-property-tlc-rejects.md)). The
pass is vacuous ([vacuous-initial-predicate](../../conformance/vacuous-initial-predicate.md)).
With initial states, everystate reports a violation of such an invariant, which the
aggregator counts as agreement.

The single everystate crash, `1ec02053`, is the generic stage's memory limit: everystate grows
to 12.6 GB within 30 s on a state whose value TLC also cannot build (`Java heap space` with
2 GB, a `spec_eval` failure with the corpus's 4 GB).

### 1.4. everystate on TLC crashes

TLC crashed on 27,700 entries, so the aggregator compared nothing there.
- **everystate passed 877.** 567 are TLC's temporal-formula limits, 305 the known
  `tlc-009`, `tlc-010` and `tlc-002`, 4 worker exits and 1 stack exhaustion
  (`tlc-performance-001`). Manyan `v0.20.3`
  passes all 877.
- **everystate failed 26,822.** Rerun with exit statuses, everystate exits 255 on 20,875, 76 on
  2,561, 12 on 2,886 and 13 on 500. Manyan `v0.20.3` passes 62 of them; TLC reports an
  evaluation error on all 62 (`tlc-010` 47, `tlc-002` 15), so everystate agrees with TLC
  there. Many are `<>[][A]_FALSE` with an undefined `A`, where both everystate and TLC evaluate
  `A` and Manyan does not. On 1,730 entries everystate reports an invariant violation and TLC
  is triaged `tlc-010`. In 365 of 400 read, TLC reports the same violation of the initial
  state before the liveness error that `tlc-010` turns into exit 255. In the other 35, TLC
  stops on an evaluation error while it computes the initial states, and everystate reports
  the violation first, a difference in check order.

The violations that everystate reports on the 1,126 entries whose properties TLC cannot
handle were not checked against an expanded property, as corpus95-manyan did for Manyan.

## 2. TLC

### 2.1. Crashes

| Count | Cause | Document |
|---:|---|---|
| 11,722 | "must be of forms" (8,954, error 2214) or "cannot handle" (2,768, error 2213) | [tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md) |
| 10,811 | evaluation error while checking liveness, escaped as error 1000 | [`tlc-010`](../../findings/TLC/tlc-010.md) |
| 3,909 | evaluation error in a constant eventuality, escaped as error 1000 | [`tlc-009`](../../findings/TLC/tlc-009.md) |
| 1,228 | a standard-module error that exits 255 | [`tlc-002`](../../findings/TLC/tlc-002.md) |
| 5, 4, 3, 1 | as triaged | [`tlc-003`](../../findings/TLC/tlc-003.md), [`tlc-performance-001`](../../findings/tlc-performance/tlc-performance-001.md), [`tlc-012`](../../findings/TLC/tlc-012.md), [`tlc-performance-002`](../../findings/tlc-performance/tlc-performance-002.md) |
| 17 | worker exits: 16 timeouts and 1 exhausted heap | none, large values |

The 11,722 temporal-formula crashes were classified by their error code; the triager has no
rule for them and leaves them `NEW`, as in corpus95-manyan.

### 2.2. Parser failures

All 145 are SANY semantic errors of the FuzzTLA generator, not of either checker: 131 label
errors ("must contain formal parameter") and 14 level errors of `ApaFoldSet` or
`ApaFoldSeqLeft`, as in corpus95-manyan.

## Follow-ups

- **Exit statuses.** Once [`everystate-004`](../../findings/everystate/everystate-004.md) is
  fixed, a campaign with `errors = "exact"` would compare counterexamples with failures, which
  this corpus could not.
- **Upstream reports.** The four findings are ready to report to mattzcarey/everystate.
  `everystate-002` and `everystate-003` change which properties hold or fail, not only error
  messages.
- **Triager rules.** The triager has no rule for everystate's diagnostics or for TLC's
  temporal-formula limits; every `02gen-fail` entry and 11,722 TLC crashes stay `NEW`.
- **Signatures.** `everystate-001` is a structural shape and a candidate for an
  `everystate-defects.toml`, as Manyan has.
- **Reduction.** The 9 unreduced entries of §1.1 and the 37 of §1.2 need a reducer that works
  on the IR rather than on lines.

## Method

- **Triage.** `script/triager.py` classified every crash, failure and aggregator entry.
- **Database.** `fuzztla export-db` with FuzzTLA `26cae06e` gave the verdict pairs and
  metrics.
- **Rendering.** All 1,996 aggregator entries, the 877 TLC crashes that everystate passed, the
  everystate crash, the 26,822 everystate failures and the 145 parser failures were decoded and
  rendered in one JVM per shard. Each was written as `FuzzInput.tla` and `FuzzInput.cfg`, with
  `Apalache.tla` and `Variants.tla`, as the generic stage writes them.
- **everystate reruns.** The rendered entries were rerun on everystate `v0.4.6`
  (`d29a5f40`) and `d3cbb45` (`d3cbb45b5521b27b9863282bbaeccc28c47c57b3`), both built with
  cargo 1.99.1 on aarch64 Linux (`make everystate-build`), with the corpus's command line and a
  60 s limit (30 s for the 26,822 failures). Every stored outcome reproduced on `v0.4.6`,
  except the memory kill, which the reruns did not limit.
- **TLC reruns.** All aggregator entries, the 877 everystate passes and the crash were rerun
  with the corpus's `tla2tools.jar` on OpenJDK 25.0.5.1, with `-workers 1 -deadlock -fp 45
  -seed 8875134826933148733 -noGenerateSpecTE` and a 120 s limit.
- **Manyan.** Every rendered entry was also run on Manyan `v0.20.3`
  (soasme/manyan `11aa630f6e713214bd9819f740e45b79b3aa3f65`) as a third opinion.
- **Variants.** The 20 entries of §1.1 were rerun without their `PROPERTY`, and without both
  `PROPERTY` and `INVARIANT`, which separates property evaluation from the rest.
- **Reduction.** The findings and the conformance shapes were reduced by hand or by line-based
  delta debugging, with TLC or Manyan as the reference, and every row of the findings' tables
  was run on TLC and on both everystate revisions.
