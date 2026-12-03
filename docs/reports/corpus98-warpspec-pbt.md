# corpus98-warpspec: a pbt campaign of TLC against WarpSpec 6ba9097

This report records what corpus98-warpspec found. corpus98-warpspec is the first campaign of
TLC against [WarpSpec](https://github.com/praveenperera/warpspec), a TLC-compatible model
checker that compiles each specification to a Rust runner, run as the generic checker
([ADR 0033](../decisions/0033-generic-checker.md)) on the CPU. It is a `pbt` campaign of
100,000 `module` entries against TLC `faafd17` and WarpSpec `6ba9097`. Every WarpSpec defect in
this report was also checked on WarpSpec `0fe8c52`, the head of the default branch on
2026-12-03. The report covers both tools:
1. WarpSpec's disagreements with TLC and its refusals;
2. TLC's failures, and whether any of them is new.

"Known" means recorded in [`findings/`](../../findings/) or
[`conformance/`](../../conformance/) at FuzzTLA `96d57053`, or in an earlier triage report.

## Summary

- **WarpSpec, new defects.** Two findings, both reproducing on `0fe8c52`:
  - [`warpspec-001`](../../findings/warpspec/warpspec-001.md), 13 entries: WarpSpec evaluates
    `Tail` and `SubSeq` of a constant sequence without checking the domain, so `Tail(<<>>)` is
    `<<>>`. It passes, or reports a violation of, specifications on which TLC stops with an
    evaluation error.
  - [`warpspec-002`](../../findings/warpspec/warpspec-002.md), 521 aggregator deviations: the
    encoding that WarpSpec infers from `Init` keeps the domain of a tuple or record, and a
    successor with another domain stops the search with "Encoding overflow" and exit 75, TLC's
    status for an evaluation error. On 92 of these entries TLC reports a counterexample that
    WarpSpec does not reach.
- **WarpSpec, conformance.** No new document. 4,274 of the 4,863 aggregator deviations are
  rows of existing documents: TLC rejects a constant `FALSE` invariant (3,614), a constant
  property (488), an integer literal outside its 32-bit range that WarpSpec accepts (170), or a
  comparison with an infinite set (2).
- **No wrong verdict besides `warpspec-001`.** Every other deviation is `warpspec-002`, a
  documented TLC restriction, or a difference in check order. All 23,185 searches that both
  tools passed reached the same number of distinct states. On 341 properties that TLC rejects
  and WarpSpec checks, TLC's verdict on a rewritten equivalent agrees with WarpSpec on 327; the
  14 others are explained (§1.4).
- **WarpSpec refuses half of the inputs.** It exited 1 on 50,263 entries, 4,339 of which TLC
  checked without error. The largest refusals are a missing `TypeOK` and evaluation errors
  while it compiles the model (§1.3).
- **TLC.** No new TLC defect. 3,043 crashes reject a temporal formula of a documented shape
  ([tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md)); the others
  are the known [`tlc-010`](../../findings/TLC/tlc-010.md) (1,545),
  [`tlc-009`](../../findings/TLC/tlc-009.md) (960), [`tlc-002`](../../findings/TLC/tlc-002.md)
  (226) and 3 more.

## Setup

| Item | Value |
|---|---|
| Technique, kind | `pbt`, `module`; `ignore = ["unbound", "exotic"]`; `always`, `eventually`, `leads_to` and `enum_set` weighted ×16, `name` ×8 |
| Generator | as corpus96-everystate: `max_steps = 5`, `max_variables = 3`, `integer_literals = "boundary"`, `max_collection_size = 8`; seed `2064690712242779250`. `[generic] apalache = false`, so no folds or variants |
| Checkers | `tlc` (1 worker, 4,096 MB) and `generic` (`parallelism = "threads"`, 2 threads per invocation, 4,096 MB enforced by a cgroup scope); no `apalache`, no `tlcn`; timeouts 300 s for both |
| Known-defect quarantine | none (`known_defects = []`) |
| TLC | `tools/tla2tools.jar`, tlaplus/tlaplus `faafd17` (`faafd1753ce53f89ea378419a697cfd2c905f3b7`, tla2tools 2026-12-01), `-fp 113` |
| WarpSpec | `tools/warpspec` and `tools/tla-gpu-gen`, praveenperera/warpspec `6ba9097` (`6ba9097e5be6f13ccf717d711c2acc7022a17bef`, 2026-12-03), an x86-64 build; arguments `check --cpu --cache-dir {cache} --threads {workers} {module} {config}`, `config_lines = ["CHECK_DEADLOCK FALSE"]`, `errors = "exact"` |
| Apalache | not run; the corpus holds the Apalache `0.63.0` (`67b8ec69`) JAR only because `init` copies it |
| FuzzTLA | `96d57053`, used to render and match the entries. It decoded every entry it was given |
| Run | 2026-12-03 16:04 to 19:21 (CET), until `max_entries = 100000`. Worker time: TLC 1,191 min, WarpSpec 2,384 min, which includes compiling a runner for each input |

| Directory | Entries | Classified by the triager | `NEW` after triage |
|---|---:|---:|---:|
| `01parser-fail` | 36 | not read | — |
| `02tlc-crash` | 5,777 | 2,734 | 3,043 |
| `02tlc-fail` | 41,078 | 41,071 | 7 |
| `02gen-crash` | 50,263 | 0 | 50,263 |
| `02gen-fail` | 418 | 0 | 418 |
| `03aggregator-fail` | 4,863 | 4,342 | 521 |
| `02gen-counterexample`, `02gen-pass` | 286, 227 | — | — |
| `02tlc-counterexample`, `02tlc-pass` | 1,866, 2,473 | — | — |

The 99,964 checked entries split by outcome pair:

| TLC | WarpSpec | Aggregator | Entries |
|---|---|---|---:|
| fail | crash (refused) | — | 41,078 |
| pass | pass | pass | 23,185 |
| counterexample | counterexample | pass | 14,721 |
| fail | fail | pass | 6,001 |
| crash | crash (refused) | — | 4,846 |
| fail | counterexample | fail | 4,267 |
| pass | crash (refused) | — | 2,473 |
| counterexample | crash (refused) | — | 1,866 |
| crash | fail, counterexample, pass | — | 418, 286, 227 |
| pass | fail | fail | 429 |
| counterexample | fail | fail | 92 |
| fail | pass | fail | 75 |

WarpSpec exits 1 when it refuses a specification, which FuzzTLA records as a crash; every
WarpSpec crash has that status. The generic stage records no output for a WarpSpec failure or
for a completed run, so the entries of the aggregator and of the TLC crashes that WarpSpec
completed were rendered and rerun, see [Method](#method).

## 1. WarpSpec

### 1.1. New findings

| Finding | Entries | TLC on these entries | WarpSpec `6ba9097` and `0fe8c52` |
|---|---:|---|---|
| [`warpspec-001`](../../findings/warpspec/warpspec-001.md) | 13 | evaluation error | 7 pass, 6 counterexample |
| [`warpspec-002`](../../findings/warpspec/warpspec-002.md) | 521 | 429 pass, 92 counterexample | exit 75, "Encoding overflow" |

- **`warpspec-001`.** Seven are aggregator deviations, such as `0bd526bf` and `320058b8`. Six
  more are TLC crashes of `tlc-002` and `tlc-009` (`15826c86`, `660d5d98`) and one property
  that TLC rejects (`c9a7051f`, §1.4). In each, the module contains `Tail(<<>>)` or
  `SubSeq(<<>>, ...)`, and TLC's error points at it.
- **`warpspec-002`.** The count is the 521 aggregator deviations on which TLC completed and
  WarpSpec failed. A rerun of 120 of the 429 and of all 92 found the overflow on 209 and a
  difference in check order on 3: WarpSpec reports an evaluation error of an invariant or of
  `ENABLED` in a fairness condition on a state that TLC does not reach before its
  counterexample. None of the 256 overflows went away with `--int-bits 32`. For 30 sampled
  entries, a `TypeOK` listing the values that TLC reaches made WarpSpec pass with TLC's number
  of distinct states, so the inferred encoding, not a failed action, is the cause. In 247 of
  the 256, a variable is inferred as a tuple or record; the others infer a sequence or an enum
  from an `Init` value that does not show the shape `Next` produces.

### 1.2. Known and explained deviations

The 4,863 aggregator deviations:

| Count | TLC | WarpSpec | Cause | Example |
|---:|---|---|---|---|
| 3,614 | fail | counterexample | TLC rejects a constant `FALSE` invariant ([constant-false-invariant](../../conformance/constant-false-invariant.md)); 37 of 37 rerun | `0006435b` |
| 488 | fail | 484 counterexample, 4 pass | TLC rejects a constant property as `FALSE` or a tautology ([constant-property-tlc-rejects](../../conformance/constant-property-tlc-rejects.md)) | `0059839b` |
| 170 | fail | 102 counterexample, 68 pass | An integer literal outside TLC's range, which WarpSpec reads ([integer-outside-tlc-range](../../conformance/integer-outside-tlc-range.md#warpspec)) | `00595e0b` |
| 521 | pass or counterexample | fail | [`warpspec-002`](../../findings/warpspec/warpspec-002.md), and 3 check-order differences in the rerun sample | `0208ee77` |
| 7 | fail | 3 pass, 4 counterexample | [`warpspec-001`](../../findings/warpspec/warpspec-001.md) | `0bd526bf` |
| 61 | fail | counterexample | Check order: TLC stops on an evaluation error in one initial state (53) or action (4), and WarpSpec reports a violation in another; or TLC reports the property's violation and an error (4) | `0c9fec01` |
| 2 | fail | counterexample | TLC cannot compare `Int` or `Seq({"1"})` with a finite set; WarpSpec evaluates the membership ([finite-set-containing-infinite-set](../../conformance/finite-set-containing-infinite-set.md)) | `a884cbe1` |

The 931 entries on which TLC crashed and WarpSpec completed:

| Count | TLC | WarpSpec | Cause |
|---:|---|---|---|
| 390 | rejects the property ("must be of forms") | 187 counterexample, 141 pass, 62 fail | WarpSpec checks the property; see §1.4 |
| 194 | `tlc-010`, `tlc-009`, `tlc-002` | evaluation error, exit 76 | The error that TLC escapes as exit 255; WarpSpec reports it |
| 162 | `tlc-010`, `tlc-002`, `tlc-003` | encoding overflow, exit 75 | `warpspec-002`, or a failed action, which WarpSpec does not tell apart |
| 82 | `tlc-010`, `tlc-002` | pass | TLC evaluates an operand that WarpSpec does not need, such as `A` in `WF_FALSE(A)`, as in corpus95-manyan |
| 98 | `tlc-010`, `tlc-009`, `tlc-002` | counterexample | Check order: WarpSpec reports a violation, mostly of an invariant in an initial state, and TLC fails on the property first |
| 5 | `tlc-002`, `tlc-009` | 4 pass, 1 counterexample | `warpspec-001` |

The 418 WarpSpec failures on TLC crashes are in the first three rows; the 227 passes and 286
counterexamples are in the others.

### 1.3. Refusals

WarpSpec refuses a specification with exit 1 and a message that starts with
`warpspec: generation:`. Grouped by that message and by TLC's outcome:

| Reason | TLC fail | TLC crash | TLC pass | TLC counterexample |
|---|---:|---:|---:|---:|
| No `TypeOK`, and evaluating `Init` failed while compiling | 20,559 | 763 | 5 | 2 |
| Evaluation error in `Next`, an invariant or a constant | 8,447 | 832 | 2 | 684 |
| No `TypeOK`, and the inference from `Init` failed | 2,479 | 242 | 1,872 | 324 |
| `Init` contains a check that may fail, such as a `CASE` with no arm | 3,192 | 109 | 0 | 0 |
| Temporal formula outside WarpSpec's fragment, or one that TLC refuses | 1,003 | 1,523 | 54 | 99 |
| `ENABLED` in `Init` | 2,071 | 76 | 181 | 97 |
| Unsupported construct: `^` or `SubSeq` on run-time values, a range it cannot bound, `x'` read before it is assigned, an infinite set | 1,870 | 143 | 55 | 292 |
| Evaluation error in the property | 1,210 | 599 | 38 | 267 |
| Evaluation error in a fairness condition or its `ENABLED` | 65 | 549 | 260 | 70 |
| Other, such as integer literals that do not fit, `\` on run-time elements, "not a boolean" | 181 | 10 | 6 | 28 |
| `rustc` failed while compiling the runner | 1 | 0 | 0 | 3 |
| Total | 41,078 | 4,846 | 2,473 | 1,866 |

A refusal is not a verdict. On the 45,924 entries where TLC failed or crashed, 36,325
refusals stop on an evaluation error, or a check that may fail, in `Init`, `Next`, an
invariant, the property or a fairness condition. Where TLC passed, the evaluation-error rows are expressions that TLC never
evaluates, such as a failing constant subscript `v` of `WF_v(A)` in `3fb1afc3`: WarpSpec
evaluates constant subexpressions while it compiles the model and refuses when one of them
fails.

The four `rustc` failures are resource limits. In three, the cgroup killed `rustc`; in one,
`rustc` crashed with SIGSEGV. `f7759a58`, a 91-line module, generates 286,000 lines of Rust.
The reduction `\E p \in (CHOOSE f \in {[i \in D |-> x]} : TRUE)[1] : x' = {"1", "2", "3"}`,
with `x` a set of strings, generates 1,038, 7,862 and 116,982 lines for `|D|` = 1, 2 and 3,
and with `|D| = 3` `rustc` needs more than 16 GB. WarpSpec `0fe8c52` generates the same code
but compiles it with Cranelift in 0.5 s and 420 MB, checks `f7759a58` with TLC's verdict, and
refuses `|D| = 4`. No finding is filed.

### 1.4. Properties that TLC rejects

On 390 entries, TLC rejected the property with "Temporal formulas containing actions must be
of forms <>[]A or []<>A" and WarpSpec checked it. Most of these properties contain `[A]_v`,
`<<A>>_v`, `WF_v(A)` or `SF_v(A)` with a constant subscript `v`, such as `[A]_FALSE`. With a
constant `v`, `[A]_v` and both fairness forms equal `TRUE`, and `<<A>>_v` equals `FALSE`.
Rewriting them so in the IR made the property acceptable to TLC on 341 entries. TLC's verdict
on the rewritten property agreed with WarpSpec on 327. Of the other 14:
- 7 are `warpspec-002` overflows;
- 5 are WarpSpec's evaluation error in `A` of `WF_FALSE(A)` or `SF_FALSE(A)`, which the
  rewrite removes and which TLC reports as `tlc-010` on the original;
- 1 is a difference in check order (`19095d25`), and 1 is `warpspec-001` (`c9a7051f`).

The 49 entries with a subscript that is not constant were not verified.

## 2. TLC

### 2.1. Crashes

| Count | Cause | Document |
|---:|---|---|
| 3,043 | "must be of forms" (2,356) or "cannot handle" (687) | [tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md) |
| 1,545 | evaluation error while checking liveness, escaped as error 1000 | [`tlc-010`](../../findings/TLC/tlc-010.md) |
| 960 | evaluation error in a constant eventuality, escaped as error 1000 | [`tlc-009`](../../findings/TLC/tlc-009.md) |
| 226 | a standard-module error that exits 255 | [`tlc-002`](../../findings/TLC/tlc-002.md) |
| 2, 1 | as triaged | [`tlc-003`](../../findings/TLC/tlc-003.md), [`tlc-performance-003`](../../findings/tlc-performance/tlc-performance-003.md) |

The 3,043 temporal-formula crashes were classified by their message. The `tlc-performance-003`
entry is the campaign's only TLC timeout.

### 2.2. Failures

The triager classified 41,071 of the 41,078 `02tlc-fail` entries with existing documents, led
by [choose-without-witness](../../conformance/choose-without-witness.md) (11,015),
[function-application-outside-domain](../../conformance/function-application-outside-domain.md)
(10,463) and [case-without-matching-arm](../../conformance/case-without-matching-arm.md)
(7,053). The 7 others report "the identifier `var0` is either undefined or not an operator"
or "In computing ENABLED, TLC expected a boolean expression" for `ENABLED` over a primed
variable that no conjunct binds, the class of corpus94-manyan and corpus95-manyan. WarpSpec
refused all 41,078.

### 2.3. Parser failures

The 36 SANY rejections of generated modules were not read.

## Follow-ups

- **Triager rules for WarpSpec.** The triager has no rule for the generic checker's
  refusals, so all 50,263 WarpSpec crashes are `NEW`. The `warpspec: generation:` prefix and
  the reasons of §1.3 are stable enough for rules, and the TLC-side labels already explain
  41,071 of the 41,078 entries where TLC failed.
- **Store the generic checker's output.** As in the Manyan campaigns, `02gen-fail` and the
  aggregator records carry no detail; triage reran 1,427 entries. WarpSpec's exit 75 covers
  both an encoding overflow and a failed action, so the 6,001 entries on which both tools
  failed may include `warpspec-002` overflows that the aggregator counts as agreement.
- **Quarantine.** 84% of the aggregator deviations are TLC's constant-level restrictions.
  A WarpSpec campaign should list `all-defects.toml`.
- **WarpSpec `0fe8c52`.** A campaign against it would measure the Cranelift backend and the
  refusal rate with the same generator.

## Method

- **Triage.** `script/triager.py` classified every crash, failure and aggregator entry. The
  WarpSpec crashes were grouped by the first `warpspec: generation:` line of their stored
  output.
- **Rendering.** The 4,863 aggregator entries, the 931 TLC crashes that WarpSpec completed and
  the few entries cited above were decoded and rendered in one JVM per shard with FuzzTLA
  `96d57053`. Each was written as `FuzzInput.tla` without `Apalache` and `Variants` in
  `EXTENDS`, and `FuzzInput.cfg` with `CHECK_DEADLOCK FALSE`, as the generic stage writes them.
- **WarpSpec reruns.** The 244 aggregator entries on which TLC failed other than on a constant
  `FALSE`, 120 of the 429 and all
  92 TLC-completed failures, 40 constant-level entries and all 931 TLC crashes were rerun on
  WarpSpec `6ba9097`, built with cargo 1.99.1 on aarch64 Linux (`make warpspec-build`), with
  the corpus's arguments, one thread and a 300 s limit. The overflows were rerun with
  `--int-bits 32`. Findings and their variants were checked on `0fe8c52`
  (`0fe8c526abf33be6f874c0d407ff142f2ca218fb`).
- **TLC reruns.** The same entries were rerun with the corpus's `tla2tools.jar` on OpenJDK
  25.0.5.1, with `-workers 1 -deadlock -fp 113 -seed -1808544069513129999 -noGenerateSpecTE`.
- **Encoding check.** For 30 overflowing entries that TLC passes, TLC's `-dump` gave the
  reachable values of each variable, and a `TypeOK` with `v \in {...}` of those values was
  added to the invariants before rerunning WarpSpec.
- **Constant subscripts.** For the 390 properties that TLC rejects, `Prop` was rewritten in
  the IR, replacing `[A]_v`, `WF_v(A)` and `SF_v(A)` with `TRUE` and `<<A>>_v` with `FALSE`
  where `v` reads no variable and applies no operator, rendered, and run on TLC.
- **Reduction.** The findings and the build failure were reduced by hand; every row of the
  findings' tables was run on TLC and on both WarpSpec revisions.
