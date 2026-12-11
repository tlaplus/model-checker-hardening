# corpus103-everystate: a pbt campaign of TLC against everystate v0.4.7

This report records what corpus103-everystate found. It is the third campaign of TLC against
[everystate](https://github.com/mattzcarey/everystate), run as the generic checker
([ADR 0033](../decisions/0033-generic-checker.md)) with `errors = "exact"`, and the first since the
generic stage copies the classpath modules beside the module (`b2189b56`), which stopped half of
[corpus102-everystate](corpus102-everystate-pbt.md). It is a `pbt` campaign of 500,000 `module`
entries against TLC `ee917f6` and everystate `v0.4.7`. Every everystate result in this report was
also checked on everystate `fa1dad3`, the head of `main` on 2026-12-11.

"Known" means recorded in [`findings/`](../../findings/) or
[`conformance/`](../../conformance/) at FuzzTLA `603c7f92`, or in an earlier triage report.

## Summary

- **everystate, new defects.** Three, all still in `fa1dad3`:
  - [`everystate-006`](../../findings/everystate/everystate-006.md), 2 entries: everystate
    gives `{82, 750}` and `{178, 398}`, and `{32, 222}` and `{121, 137}`, the same state
    fingerprint and drops the second state. It is unsound: a module whose invariant TLC finds
    violated in an initial state passes.
  - [`everystate-007`](../../findings/everystate/everystate-007.md), about 178 entries: everystate
    evaluates the body of a function constructor, and so of a `Variant`, in other places than
    TLC. It was recorded as conformance in corpus96-everystate; it is filed now because everystate
    follows TLC.
  - [`everystate-008`](../../findings/everystate/everystate-008.md), 32 entries and about 9.5%
    of the entries where both tools found a counterexample: everystate simplifies `<>FALSE`, so
    a violated `P ~> FALSE` exits 12 where TLC exits 13, is reported before an error TLC meets
    first, and an error in `Q` of `<>[]FALSE ~> Q` is not reported.
- **everystate, known.** [`everystate-005`](../../findings/everystate/everystate-005.md) explains
  about 1,680 entries, nearly all deviations that remain on `fa1dad3`. everystate's own
  CONFORMANCE.md lists it as a known difference.
- **everystate, fixed upstream.** 773 of the rerun deviations differ on `v0.4.7` and not on
  `fa1dad3`: the constant-level properties of corpus102-everystate (40,805 aggregator
  deviations; 300 of 300 sampled are fixed), the comparisons of `Int` or `Nat` with a finite set
  (49), a filter over `Nat` (30, [filter-over-infinite-set](../../conformance/filter-over-infinite-set.md#everystate)),
  all fixed by `2376fbf` or earlier, and the status of an error in a function value (8, fixed by
  `0d28521`).
- **TLC.** No new TLC defect. The crashes are the known `tlc-010` (6,224), `tlc-009` (4,300),
  `tlc-002` (1,420), the documented temporal-formula limits (433) and small groups.
- **Rendering.** The entries were first rendered with a FuzzTLA built from a branch whose
  generator draws one more byte per record literal; 394 of 3,111 rendered differently. Everything
  below comes from renders and reruns with FuzzTLA `603c7f92`, which the campaign ran.

## Setup

| Item | Value |
|---|---|
| Technique, kind | `pbt`, `module`; `ignore = ["unbound", "exotic"]`; `always`, `eventually`, `leads_to` and `enum_set` weighted ×16, `name` ×8; the `recursion` library as custom operators, `link = "diff"` |
| Generator | `max_steps = 5`, `max_variables = 3`, `integer_literals = "boundary"`, `max_collection_size = 8`, seed `1818069589734676347`; generations of 1,000 with `feedback_ratio = 0.5` |
| Checkers | `tlc` (1 worker, 4,096 MB) and `generic` (16 concurrent invocations, 4,096 MB enforced by a cgroup scope); timeouts 300 s for both |
| Known-defect quarantine | `signatures/known-defects.toml`; 1,062 candidates kept in `00-known-defects` |
| TLC | `tools/tla2tools.jar`, tlaplus/tlaplus `ee917f6` (`ee917f66ce5cd75fe18845f5fdd9aa0dbdf41e9c`, tla2tools 2026-12-06), `-fp 71` |
| everystate | `tools/everystate-bebe03c3ca59`, mattzcarey/everystate `bebe03c3ca59a197176f4d373771cf75bcd0307e` (`v0.4.7`, 2026-12-09), an x86-64 build; arguments `-workers 1 -deadlock -config {config} {module}`, `errors = "exact"` |
| Apalache | not run |
| FuzzTLA | `603c7f92`, used to triage, render and rerun the entries |
| Run | 2026-12-10 13:50 to 23:28 (CET), until `max_entries = 500000`; TLC took 8,844 minutes of worker time, everystate 1,010 |

| Directory | Entries | Classified by the triager | `NEW` after triage |
|---|---:|---:|---:|
| `01parser-fail` | 62 | not read | — |
| `02tlc-crash` | 12,449 | 12,011 | 434, and 4 timeouts |
| `02tlc-fail` | 1,588 | 1,565 | 23 |
| `02gen-crash` | 7,412 | 0 | 7,412 |
| `02gen-fail` | 4,025 | 0 | 4,025 |
| `02gen-counterexample` | 2,404 | — | — |
| `02gen-pass` | 201 | — | — |
| `03aggregator-fail` | 41,285 | 41,239 | 46 |

The triager has no rules for the generic checker, so it leaves every everystate crash and
failure `NEW`. The 500,000 entries split by outcome pair; `spec_eval` and `parse` are FuzzTLA's
failure codes for TLC's exit 75 and 150 or 151.

| TLC | everystate | Aggregator | Entries |
|---|---|---|---:|
| fail (`spec_eval`) | fail (`spec_eval`) | pass | 194,194 |
| counterexample | counterexample | pass | 121,259 |
| pass | pass | pass | 115,887 |
| fail (`parse`) | counterexample | fail | 39,125 |
| fail (`parse`) | fail (`spec_eval`) | pass | 13,271 |
| crash | crash | — | 5,819 |
| crash | fail (`spec_eval`) | — | 4,025 |
| crash | counterexample | — | 2,404 |
| fail (`parse`) | pass | fail | 1,678 |
| fail (`spec_eval`) | crash | — | 1,502 |
| fail (`spec_eval`) | counterexample | fail | 349 |
| crash | pass | — | 201 |
| fail (`spec_eval`) | pass | fail | 94 |
| fail (`parse`) | crash | — | 86 |
| parser failure | — | — | 62 |
| counterexample | fail (`spec_eval`) | fail | 23 |
| pass | fail (`spec_eval`) | fail | 14 |
| counterexample | crash | — | 3 |
| pass | crash | — | 2 |
| pass | pass | fail | 2 |

## 1. everystate

3,111 entries were rendered and rerun on TLC, everystate `v0.4.7` and everystate `fa1dad3`: the
780 aggregator deviations outside the constant-level class, the 1,593 everystate crashes where
TLC did not crash, the 438 TLC crashes and timeouts the triager left `NEW`, and 300 sampled
constant-level deviations. On the rerun, 1,942 differ on both everystate revisions, 773 differ on
`v0.4.7` only, 395 agree on both, and on one TLC times out and `fa1dad3` passes.

### 1.1. New findings

[`everystate-006`](../../findings/everystate/everystate-006.md) explains the 2 aggregator
deviations on which both tools passed: `6fe52e61` and `15b15949` have 952,122 distinct states in
TLC and 952,114 in everystate. A diff of the two state dumps gives the 8 missing states, each with
`{82, 750}` in `var0` at step 5. A transcription of everystate's fingerprint gives them the
fingerprints of the same states with `{178, 398}`.

[`everystate-007`](../../findings/everystate/everystate-007.md) explains about 178 deviations:
139 where TLC evaluates a function constructor's undefined body and everystate does not, and 39
the other way. They were attributed by where each tool's error lies, inside a `Variant` or a
function constructor, and by rerunning each without its property; a sample was checked by hand.

[`everystate-008`](../../findings/everystate/everystate-008.md) explains 32 deviations: on 19,
everystate reports `P ~> FALSE` violated, exit 12, before the evaluation error that TLC reports
(75, 76 or 151); on 13, the property is `<>[]FALSE ~> Q` and TLC reports an error in `Q`. The
aggregator maps exits 12 and 13 to one verdict, so the main effect is hidden: of 400 sampled
entries where both tools found a counterexample, 38 differ in exit status.

### 1.2. everystate-005

Each deviation that involves a property was rerun without its `PROPERTY`. About 1,680 then agree,
and on them TLC fails while it evaluates the property on the initial states:
everystate exits 255 (1,452), reports a violation (191) or passes (6), and on 32 TLC's error is
"the identifier ... is either undefined" (error 2280, exit 151), which also comes from `ENABLED`
of an unassigned primed variable. The finding now records these counts.

### 1.3. Fixed after v0.4.7

| Rerun entries | Cause | `v0.4.7` | `fa1dad3` | Fixed by |
|---:|---|---|---|---|
| 685 | TLC rejects a constant-level property before the search (151 or 77) | 0, 12, 13 or 255 | TLC's | `3e5ba2b` (#169) |
| 49 | `Int` or `Nat` compared with a finite set | 0, 12 or 13 | 75 | `2376fbf` (#170) |
| 30 | A filter over `Nat`, `{n \in Nat : P}` | 0, 12 or 13 | 75 | `2376fbf` (#170) |
| 8 | An error in a function value, such as `Head(<<>>)` | 255 | 75 | `0d28521` (#171) |
| 1 | `CHOOSE` without a witness, `b3491f2d` | 12 | 75 | `2376fbf` or earlier |

The filter row was bisected: `3e5ba2b` still differs, `2376fbf` does not. The function-value row
differs on `2376fbf` and not on `e25c2a6`; between them is `0d28521`, "Report an error in a
function value as TLC does".

### 1.4. Crashes and resources

On the 433 TLC crashes on [temporal formulas it cannot check](../../conformance/tlc-temporal-formula-limits.md),
everystate also exits 255 on 392, most with TLC's "TLC cannot handle the temporal formula". It
checks the other 41, mostly a label on `[A]_v` (TLC's [`tlc-013`](../../findings/TLC/tlc-013.md)),
`SF_v(A)` or a negated `WF_v(A)` under `[]`, and passes (8), reports a violation (5) or an
evaluation error (28).

everystate exceeded its 4,096 MB on 10 entries. On 3, such as `915c73fa`, TLC's periodic
liveness check, which runs by the clock, finds a violation after 3 s, and everystate, whose check
runs at state counts, generates more than 100 million states first; everystate's CONFORMANCE.md
documents the different schedule. On 1, `8f7b5d87`, TLC stops at its limit of 1,000,000 set
elements, which everystate documents that it does not enforce. On the others TLC reports an
error (3) or times out (3).

The aggregator compares nothing where TLC crashed. Of all 12,449 TLC crashes, everystate crashed
on 5,819, failed on 4,025, found a counterexample on 2,404 and passed 201. Beyond the classes
above, these were not examined.

## 2. TLC

| Count | Cause | Document |
|---:|---|---|
| 6,224 | evaluation error while checking liveness, escaped as error 1000 | [`tlc-010`](../../findings/TLC/tlc-010.md) |
| 4,300 | evaluation error in a constant eventuality, escaped as error 1000 | [`tlc-009`](../../findings/TLC/tlc-009.md) |
| 1,420 | a standard-module error that exits 255 | [`tlc-002`](../../findings/TLC/tlc-002.md) |
| 433 | "must be of forms" (345) or "cannot handle" (88) | [tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md) |
| 38, 28, 1, 1 | as triaged | [`tlc-performance-001`](../../findings/tlc-performance/tlc-performance-001.md) and `-002`, [`tlc-003`](../../findings/TLC/tlc-003.md), [`tlc-012`](../../findings/TLC/tlc-012.md), [`tlc-001`](../../findings/TLC/tlc-001.md) (`5279a1d5`, an index into `<<>>` in `Init`) |

The triager has no rule for the temporal-formula limits and leaves them `NEW`, as in the earlier
everystate campaigns. 4 TLC workers timed out after 300 s. The 23 `NEW` TLC failures are error
2280 in a property (22) and one set of more than 1,000,000 elements; §1.2 and §1.4 cover them.

## Follow-ups

- **Upstream reports.** `everystate-006` is the most serious: it makes everystate miss
  reachable states. `everystate-007` and `everystate-008` are ready to report as well.
- **Pin.** `fa1dad3` fixes every upstream class of corpus102-everystate and this campaign; a
  campaign pinned to it would see only the open findings.
- **Aggregator.** The aggregator compares exits 12 and 13 as one verdict, so `errors = "exact"`
  does not see `everystate-008`.
- **Triager rules.** The triager still has no rules for the generic checker, for `tlc-015` or for
  the temporal-formula limits.

## Method

- **Triage.** `script/triager.py` classified every crash, failure and aggregator entry. A scan
  of all envelopes gave the outcome pairs and stage times.
- **Rendering.** The 3,111 entries and a sample of 400 entries where both tools found a
  counterexample were decoded and rendered in one JVM per shard with FuzzTLA `603c7f92`, as
  `FuzzInput.tla` and `FuzzInput.cfg` with `Apalache.tla`, `Variants.tla` and `RecursionTLC.tla`.
- **Reruns.** Each rendered entry was rerun on TLC with the corpus's `tla2tools.jar`,
  `-fp 71` and its seed on OpenJDK 25.0.5.1, and on everystate `v0.4.7` (`bebe03c3`) and `fa1dad3`
  (`fa1dad38bf6fcbd4fb44690d7b485adc8315cbbe`), built with cargo 1.99.1 on aarch64 Linux
  (`make everystate-build`), with the corpus's command line and a 120 s limit. Each persisting
  deviation with a property was rerun on TLC and `fa1dad3` without it.
- **Classes.** The fixed classes were bisected on `3e5ba2b`, `2376fbf` and `e25c2a6`. The
  findings were reduced by hand, and every row of their tables was run on TLC and both everystate
  revisions. For `everystate-006`, both tools dumped their state graphs with `-dump`, and a Python
  transcription of everystate's `value_word`, `elem_term` and `fp_finish` from `src/value.rs` and
  `src/checker.rs` reproduces the colliding fingerprints.
