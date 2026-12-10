# corpus102-everystate: a pbt campaign of TLC against everystate v0.4.7

This report records what corpus102-everystate found. It is the second campaign of TLC against
[everystate](https://github.com/mattzcarey/everystate), run as the generic checker
([ADR 0033](../decisions/0033-generic-checker.md)), and the first that compares exit statuses
(`errors = "exact"`), which [`everystate-004`](../../findings/everystate/everystate-004.md)
prevented in [corpus96-everystate](corpus96-everystate-pbt.md). It is a `pbt` campaign of
200,000 `module` entries against TLC `ee917f6` and everystate `v0.4.7`. Every everystate
result in this report was also checked on everystate `e25c2a6`, the head of `main` on
2026-12-10.

"Known" means recorded in [`findings/`](../../findings/) or
[`conformance/`](../../conformance/) at FuzzTLA `68911d65`, or in an earlier triage report.

## Summary

- **FuzzTLA staging error.** The generator applies operators of the `recursion` library,
  which TLC reaches through `INSTANCE RecursionTLC`. The generic stage copies `Apalache.tla`
  and `Variants.tla` beside the module, but not the corpus classpath, so everystate stopped
  with "Cannot find source file for module RecursionTLC" (exit 150) on 103,414 of the 200,000
  entries, 28,423 of the 40,601 aggregator deviations among them. Rerun with the module
  present, everystate agreed with TLC on all 400 sampled deviations. Of 300 sampled entries
  that the aggregator counted as agreement because both tools failed, 38 hide a difference:
  37 of a class that `e25c2a6` fixes, and 1 known conformance row.
- **everystate, new defect.**
  [`everystate-005`](../../findings/everystate/everystate-005.md), 130 entries: everystate
  checks a tableau property only after the search. An evaluation error in it on the initial
  states exits 255, or yields to an invariant violation found later, where TLC exits 75. It
  reproduces on `e25c2a6`.
- **everystate, fixed upstream.** Two classes, 12,169 deviations, differ on `v0.4.7` and not
  on `e25c2a6`, so they are recorded in [conformance](../../conformance/README.md#everystate)
  and not filed: constant-level `FALSE` invariants and properties and tautological properties,
  which TLC rejects before the search (12,165, fixed by `3e5ba2b`), and comparisons of `Int`
  or `Nat` with a finite set (4, fixed by `2376fbf`).
- **TLC.** No new TLC defect. [`tlc-010`](../../findings/TLC/tlc-010.md) gains a detail: TLC
  exits 75 rather than 255 when a second initial state raises the error. The crashes are the
  known `tlc-010` (2,540), [`tlc-009`](../../findings/TLC/tlc-009.md) (1,292),
  [`tlc-002`](../../findings/TLC/tlc-002.md) (486), the documented temporal-formula limits
  (179) and small groups.
- **everystate is fast.** Its stage took 343 minutes of worker time against TLC's 3,327, but
  half of its invocations stopped at the missing module.

## Setup

| Item | Value |
|---|---|
| Technique, kind | `pbt`, `module`; `ignore = ["unbound", "exotic"]`; `always`, `eventually`, `leads_to` and `enum_set` weighted ×16, `name` ×8; the `recursion` library as custom operators, `link = "diff"` |
| Generator | `max_steps = 5`, `max_variables = 3`, `integer_literals = "boundary"`, `max_collection_size = 8`, seed `7652163088022828727`; 200 generations of 1,000 with `feedback_ratio = 0.5` |
| Checkers | `tlc` (1 worker, 4,096 MB) and `generic` (16 concurrent invocations, 4,096 MB enforced by a cgroup scope); timeouts 300 s for both |
| Known-defect quarantine | `signatures/known-defects.toml`; 1,014 candidates kept in `00-known-defects` |
| TLC | `tools/tla2tools.jar`, tlaplus/tlaplus `ee917f6` (`ee917f66ce5cd75fe18845f5fdd9aa0dbdf41e9c`, tla2tools 2026-12-06), `-fp 108` |
| everystate | `tools/everystate-bebe03c3ca59`, mattzcarey/everystate `bebe03c3ca59a197176f4d373771cf75bcd0307e` (`v0.4.7`, 2026-12-09), an x86-64 build; arguments `-workers 1 -deadlock -config {config} {module}`, `errors = "exact"` |
| Apalache | not run |
| FuzzTLA | `68911d65`, used to triage, render and rerun the entries |
| Run | 2026-12-09 21:38 to 23:46 (CET), until `max_entries = 200000` |

| Directory | Entries | Classified by the triager | `NEW` after triage |
|---|---:|---:|---:|
| `01parser-fail` | 23 | not read | — |
| `02tlc-crash` | 4,511 | 4,332 | 179 |
| `02tlc-fail` | 137 | 137 | 0 |
| `02gen-crash` | 1,070 | 0 | 1,070 |
| `02gen-fail` | 3,407 | 0 | 3,407 |
| `02gen-counterexample` | 156 | — | — |
| `02gen-pass` | 15 | — | — |
| `03aggregator-fail` | 40,601 | 12,175 | 28,426 |

The 200,000 entries split by outcome pair. "Missing module" is everystate's exit 150 for the
absent `RecursionTLC`; `spec_eval` and `parse` are FuzzTLA's failure codes for TLC's exit 75
and 150 or 151.

| TLC | everystate | Aggregator | Entries |
|---|---|---|---:|
| fail (`spec_eval`) | missing module | pass | 59,702 |
| pass | pass | pass | 39,579 |
| counterexample | counterexample | pass | 30,108 |
| counterexample | missing module | fail | 15,792 |
| pass | missing module | fail | 12,631 |
| fail (`parse`) | missing module | pass | 12,452 |
| fail (`parse`) | counterexample | fail | 11,877 |
| fail (`spec_eval`) | fail (`spec_eval`) | pass | 11,780 |
| crash | missing module | — | 2,837 |
| fail (`parse`) | fail (`spec_eval`) | pass | 1,107 |
| crash | crash | — | 933 |
| crash | fail (`spec_eval`) | — | 570 |
| fail (`parse`) | pass | fail | 290 |
| crash | counterexample | — | 156 |
| fail (`spec_eval`) | crash | — | 125 |
| parser failure | — | — | 23 |
| crash | pass | — | 15 |
| fail (`parse`) | crash | — | 12 |
| fail (`spec_eval`) | counterexample | fail | 8 |
| fail (`spec_eval`) | pass | fail | 3 |

The aggregator counts two failures as agreement whatever their codes, so 72,154 entries on
which TLC failed and everystate missed the module passed it.

## 1. everystate

### 1.1. The missing module

FuzzTLA's `GenericCheckerBackend` writes the module and its configuration, and copies its
bundled `Apalache.tla` and `Variants.tla`. The generator's `classpath` (`tla/recursion`) is
not copied, so a module that applies a `recursion` operator instantiates a module that
everystate cannot find. TLC receives the classpath and is unaffected. One example,
`002145e7`, passes on TLC; everystate `v0.4.7` exits 150, and passes with `RecursionTLC.tla`
beside the module.

Two samples measure what the error hid:
- 400 of the 28,423 aggregator deviations, 232 TLC counterexamples and 168 passes: everystate
  `v0.4.7` gives TLC's verdict on all 400.
- 300 of the 72,154 entries on which TLC failed: everystate `v0.4.7` fails as TLC does on 257.
  On 5 more it prints TLC's "TLC can't handle a number this big" and exits 255 as TLC does;
  FuzzTLA classifies that as a TLC failure but as an everystate crash
  ([integer-outside-tlc-range](../../conformance/integer-outside-tlc-range.md)). The other 38
  are the constant-level class of §1.3 (37), which `e25c2a6` fixes, and `db14d01c`, `DOMAIN` of
  a function constructor whose body is undefined, which TLC evaluates and everystate does not,
  a known row of [lazy-function-constructor](../../conformance/lazy-function-constructor.md).

### 1.2. New finding

[`everystate-005`](../../findings/everystate/everystate-005.md) explains every everystate
crash on which TLC reported an evaluation error, 124 of the 125 `spec_eval`/crash entries, and
6 of the 8 `spec_eval`/counterexample entries. In all 130, TLC stopped at its second initial
state with exit 75 on an error in `Prop`: an out-of-bounds tuple index (66), a `CASE` without
a matching arm (48), a function applied outside its domain (9), a `CHOOSE` without a witness
(3), an identifier `step` reported undefined (2), `SubSeq` (1) and `\div` by zero (1).
everystate exits 255 after the search (92), or right after the initial states (32), there with
TLC's message of an unexpected exception. In the 6 others it
reports a violation of `Inv` in a successor that TLC never reaches.

The status of TLC itself depends on the initial states: with only one initial state raising
the error, TLC exits 255 ([`tlc-010`](../../findings/TLC/tlc-010.md)), and everystate agrees.

### 1.3. Fixed after v0.4.7

| Count | Cause | `v0.4.7` | `e25c2a6` | Document |
|---:|---|---|---|---|
| 11,874 | TLC rejects a constant-level `FALSE` invariant or property before the search (exit 151); everystate reports a violation | 12 or 13 | 151 | [constant-false-invariant](../../conformance/constant-false-invariant.md), [constant-property-tlc-rejects](../../conformance/constant-property-tlc-rejects.md) |
| 290 | The same, without an initial state: everystate passes | 0 | 151 | as above |
| 12 | The same; everystate rejects the property first, with "cannot handle the temporal formula" or "tautology" | 255 | 151 | as above |
| 2 | TLC rejects a tautological property (exit 77) | 12 or 255 | 77 | [constant-property-tlc-rejects](../../conformance/constant-property-tlc-rejects.md) |
| 4 | `Int # {1, 2, 3}`, `Nat \in {{1}, {2}, {3}}`, a union with `Nat`: TLC cannot compare them (exit 75) | 0 or 12 | 75 | [finite-set-containing-infinite-set](../../conformance/finite-set-containing-infinite-set.md#everystate) |

Bisected on aarch64 builds: `3e5ba2b` ("Decide constant invariants and properties before the
search, as TLC does", #169) fixes the first four rows, and its parent `5f492bc` does not;
`2376fbf` (#170) fixes the last, and its parent `3e5ba2b` does not.

The remaining 3 deviations of the `parse`/counterexample pair are TLC's
[`tlc-015`](../../findings/TLC/tlc-015.md): TLC reports "the identifier step is either
undefined" at startup for a `*` on `step` in an `ApaFoldSet` or `ApaFoldSeqLeft` lambda under
`<>`, and everystate checks the property.

### 1.4. everystate on TLC crashes

TLC crashed on 4,511 entries, so the aggregator compared nothing there. everystate missed the
module on 2,837, crashed on 933, failed on 570, found a counterexample on 156 and passed 15.
On 32 of the shared crashes both tools reject the property, TLC with "must be of forms" and
everystate with "cannot handle the temporal formula". On 3 entries that TLC rejects with "must
be of forms", everystate reports a violation; for `0ed3dc49`, `[](~WF_FALSE(A))`, which equals
`FALSE`, that is correct. The rest were not examined.

## 2. TLC

| Count | Cause | Document |
|---:|---|---|
| 2,540 | evaluation error while checking liveness, escaped as error 1000 | [`tlc-010`](../../findings/TLC/tlc-010.md) |
| 1,292 | evaluation error in a constant eventuality, escaped as error 1000 | [`tlc-009`](../../findings/TLC/tlc-009.md) |
| 486 | a standard-module error that exits 255 | [`tlc-002`](../../findings/TLC/tlc-002.md) |
| 179 | "must be of forms" (153) or "cannot handle" (26) | [tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md) |
| 8, 3, 2, 1 | as triaged | [`tlc-003`](../../findings/TLC/tlc-003.md), [`tlc-012`](../../findings/TLC/tlc-012.md), [`tlc-performance-001`](../../findings/tlc-performance/tlc-performance-001.md), [`tlc-007`](../../findings/TLC/tlc-007.md) |

The triager has no rule for the temporal-formula limits and leaves them `NEW`, as in
corpus96-everystate. The 137 TLC failures left in `02tlc-fail`, where everystate crashed, are
the known conformance documents of their diagnostics; §1.2 and §1.3 explain everystate's side.
No TLC worker timed out.

## Follow-ups

- **Generic stage.** Copy the corpus classpath beside the module, as TLC receives it, and rerun
  the campaign: half of this one tested only whether everystate finds `RecursionTLC`.
- **Pin.** `e25c2a6` fixes both upstream classes; pinning it would leave `everystate-005` as
  the only known deviation besides the conformance documents.
- **Upstream report.** `everystate-005` is ready to report to mattzcarey/everystate.
- **Triager rules.** `tlc-015` has no triager rule, and the triager attributes a constant
  `FALSE` invariant to the TLC–Apalache conformance document whatever the other checker is.

## Method

- **Triage.** `script/triager.py` classified every crash, failure and aggregator entry. A scan
  of all envelopes gave the outcome pairs and stage times.
- **Rendering.** The 1,070 everystate crashes, the 3 + 6 + 4 aggregator entries outside the
  constant-level class, and the two samples of §1.1 were decoded and rendered in one JVM per
  shard, as `FuzzInput.tla` and `FuzzInput.cfg` with `Apalache.tla`, `Variants.tla` and
  `RecursionTLC.tla`.
- **everystate reruns.** Rendered entries were rerun on everystate `v0.4.7` (`bebe03c3`) and
  `e25c2a6` (`e25c2a6b6ddd47238743e00c5ac58a938e89d7be`), both built with cargo 1.99.1 on
  aarch64 Linux (`make everystate-build`), with the corpus's command line and a 300 s limit.
  The fixed classes were bisected on `5f492bc`, `3e5ba2b` and `2376fbf`.
- **TLC reruns.** Representatives of every class were rerun with the corpus's
  `tla2tools.jar` on OpenJDK 25.0.5.1, with `-workers 1 -deadlock`.
- **Reduction.** The finding and the fixed classes were reduced by hand, and every row of the
  tables was run on TLC and both everystate revisions.
