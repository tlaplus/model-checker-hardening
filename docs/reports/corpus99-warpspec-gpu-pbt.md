# corpus99-warpspec-gpu: a pbt campaign of TLC against WarpSpec 6ba9097 on a GPU

This report records what corpus99-warpspec-gpu found. corpus99-warpspec-gpu repeats
[corpus98-warpspec](corpus98-warpspec-pbt.md) with
[WarpSpec](https://github.com/praveenperera/warpspec) `6ba9097` checking on an NVIDIA GPU
instead of the CPU, run as the generic checker ([ADR 0033](../decisions/0033-generic-checker.md))
with a separate build phase. It is a `pbt` campaign of 100,000 `module` entries against TLC
`5073dc5`, with invariants only. Every deviation was rerun on the CPU with `6ba9097` and with
WarpSpec `3ba4f18`, the head of the default branch on 2026-12-05. The report covers:
1. WarpSpec's disagreements with TLC, its refusals and the failures of the GPU set-up;
2. TLC's failures, and whether any of them is new.

WarpSpec claims TLC compatibility. A deviation that WarpSpec could avoid is therefore a WarpSpec
finding, even where TLC's behavior is a restriction or an evaluation order. Only a result that
TLA+ leaves open, which `CHOOSE` picks, is a conformance difference.

"Known" means recorded in [`findings/`](../../findings/) or
[`conformance/`](../../conformance/) at FuzzTLA `d6ce11e4`, or in an earlier triage report.

## Summary

- **Three new WarpSpec findings from the campaign**, all reproducing on WarpSpec `3ba4f18`, including its
  TLC-compatible command line `warpspec tlc`:
  - [`warpspec-003`](../../findings/warpspec/warpspec-003.md), 1 entry (`06ab5186`): WarpSpec
    evaluates the body of a function constructor in a tuple or an unapplied record field,
    which TLC never evaluates, and fails with exit 75 where TLC passes.
  - [`warpspec-004`](../../findings/warpspec/warpspec-004.md), 9 entries: WarpSpec compares
    `Nat`, `Int` or `Seq(S)` with a finite set and gives a verdict, where TLC stops with
    "Attempted to compare" and exit 75.
  - [`warpspec-005`](../../findings/warpspec/warpspec-005.md), 120 entries: in a search level
    with both a violation and an evaluation error, WarpSpec reports the violation, exit 12,
    where TLC first stops on the error, exit 75 or 76. `3ba4f18` fixes this for errors in
    actions (61 entries) but reverses it: it stops on an action's error even where TLC
    reaches the violation first.
- **The GPU changes no verdict.** All 298 deviations on which WarpSpec completed reproduce on
  the CPU with the same exit status, and the 5 with differing state counts with the same
  counts. The GPU-specific failures are of the campaign host, not of WarpSpec (§1.4).
- **WarpSpec, known defects.**
  - [`warpspec-002`](../../findings/warpspec/warpspec-002.md), 292 aggregator deviations: the
    encoding inferred from `Init` keeps the domain of a tuple or record, and WarpSpec stops
    with "Encoding overflow" and exit 75. `3ba4f18` agrees with TLC on 268 of them and refuses
    23. One, `1719fcca`, still overflows: `3ba4f18` does not widen a tuple of sets that `Next`
    lengthens with `\o` or `Append`. The finding now records this.
  - [`warpspec-001`](../../findings/warpspec/warpspec-001.md), 14 aggregator deviations:
    `Tail` and `SubSeq` of a constant sequence outside its domain. `3ba4f18` stops on all 14
    with exit 75, as TLC does. Fixed by warpspec `3407a6e8`, so the finding is now closed.
- **WarpSpec, fixed upstream.** `6ba9097` reports a violation of a constant `FALSE` invariant
  that TLC rejects (3,930 entries), and reads integer literals outside TLC's range (179).
  `3ba4f18` rejects the invariant with TLC's exit 151, and `warpspec tlc` (or
  `check --tlc-ints`) stops on the literals with TLC's exit 255. No finding is filed.
- **WarpSpec, conformance.** [`CHOOSE` with several witnesses](../../conformance/choose-multiple-witnesses.md#warpspec),
  5 entries: WarpSpec orders strings and record field names lexicographically, TLC by when it
  interned them, so a `CHOOSE` among them can pick another witness. Both tools passed, with
  state counts that differ by 4. WarpSpec documents this from `0fe8c52` on.
- **TLC.** No new TLC defect. The crashes are [`tlc-002`](../../findings/TLC/tlc-002.md)
  (560) and [`tlc-003`](../../findings/TLC/tlc-003.md) (5), 3 workers killed when the run was
  interrupted, and 1 timeout on a large state space.

## Setup

| Item | Value |
|---|---|
| Technique, kind | `pbt`, `module`; `ignore = ["unbound", "exotic"]`; `always`, `eventually`, `leads_to` and `enum_set` weighted ×16, `name` ×8 |
| Generator | as corpus98-warpspec: `max_steps = 5`, `max_variables = 3`, `integer_literals = "boundary"`, `max_collection_size = 8`; seed `8190861042166314445`. `[generic] apalache = false`, `fairness = false`, `properties = false`, so no folds, variants, fairness or temporal properties |
| Checkers | `tlc` (1 worker, 4,096 MB, 300 s) and `generic` (16 processes, 4,096 MB, 300 s per phase); no `apalache`, no `tlcn` |
| Known-defect quarantine | none (`known_defects = []`) |
| TLC | `tools/tla2tools.jar`, tlaplus/tlaplus `5073dc5` (`5073dc59fc5b1e90558b178f034f910a0d1aab2d`, tla2tools 2026-12-03), `-fp 21` |
| WarpSpec | `tools/warpspec` and `tools/tla-gpu-gen`, praveenperera/warpspec `6ba9097` (`6ba9097e5be6f13ccf717d711c2acc7022a17bef`), an x86-64 build, on an NVIDIA RTX A4000 (`sm_86`). Prepare phase `check --gpu --build-only --cache-dir {cache} {module} {config}`, which builds the PTX and the runner; run phase `check --gpu --cache-dir {cache} --threads 1 {module} {config}`, one at a time (`run_workers = 1`); `config_lines = ["CHECK_DEADLOCK FALSE"]`, `errors = "exact"` |
| Apalache | not run; the corpus holds the Apalache `0.63.0` (`67b8ec69`) JAR only because `init` copies it |
| FuzzTLA | `d6ce11e4`, used to triage, export and render the entries. It decoded every entry |
| Run | 2026-12-04 08:45 to 2026-12-05 15:26 (UTC), until `max_entries = 100000`, interrupted and resumed several times. Worker time: TLC 1,979 min, WarpSpec 15,335 min |

| Directory | Entries | Classified by the triager | `NEW` after triage |
|---|---:|---:|---:|
| `01parser-fail` | 38 | not read | — |
| `02tlc-crash` | 569 | 565, and 1 `TIMEOUT` | 3 |
| `02tlc-fail` | 42,713 | 42,713 | 0 |
| `02gen-crash` | 46,906 | 0, and 9 `TIMEOUT` | 46,897 |
| `02gen-fail` | 57 | 0 | 57 |
| `03aggregator-fail` | 4,550 | 4,252, and 5 `STATE_COUNT` | 293 |
| `02gen-counterexample`, `02gen-pass` | 2, 6 | — | — |
| `02tlc-counterexample`, `02tlc-pass` | 1,761, 1,928 | — | — |

The 99,962 checked entries split by outcome pair:

| TLC | WarpSpec | Aggregator | Entries |
|---|---|---|---:|
| fail | crash | — | 42,713 |
| pass | pass | pass | 25,998 |
| counterexample | counterexample | pass | 12,868 |
| fail | fail | pass | 9,575 |
| fail | counterexample | fail | 4,184 |
| pass | crash | — | 1,928 |
| counterexample | crash | — | 1,761 |
| crash | crash | — | 504 |
| pass | fail | fail | 264 |
| fail | pass | fail | 68 |
| crash | fail, pass, counterexample | — | 57, 6, 2 |
| counterexample | fail | fail | 29 |
| pass | pass, other state count | fail | 5 |

A WarpSpec crash is a refusal with exit 1 (§1.3) or a failure of the GPU set-up (§1.4). As in
corpus98-warpspec, the generic stage stores no output for a WarpSpec failure or a completed
run, so the deviations were rendered and rerun (see [Method](#method)).

## 1. WarpSpec

### 1.1. Deviations

The 4,550 aggregator deviations:

| Count | TLC | WarpSpec `6ba9097` | Cause | Example |
|---:|---|---|---|---|
| 3,930 | fail | counterexample | TLC rejects a constant `FALSE` invariant ([constant-false-invariant](../../conformance/constant-false-invariant.md)); `3ba4f18` rejects it too | — |
| 179 | fail | 123 counterexample, 56 pass | An integer literal outside TLC's range ([integer-outside-tlc-range](../../conformance/integer-outside-tlc-range.md#warpspec)); `warpspec tlc` of `3ba4f18` stops on it | — |
| 292 | 263 pass, 29 counterexample | fail, exit 75 | [`warpspec-002`](../../findings/warpspec/warpspec-002.md) | `1719fcca` |
| 120 | fail | counterexample | [`warpspec-005`](../../findings/warpspec/warpspec-005.md): TLC stops on an evaluation error, a `CASE` without a matching arm (83), a `CHOOSE` without a witness (27) or an application outside the domain (10), in one initial state (59) or successor (61), and WarpSpec reports a violation in another | `0a9ed0e4`, `06a690af` |
| 14 | fail | 6 pass, 8 counterexample | [`warpspec-001`](../../findings/warpspec/warpspec-001.md) | — |
| 9 | fail | 6 pass, 3 counterexample | [`warpspec-004`](../../findings/warpspec/warpspec-004.md): TLC cannot compare an infinite set with a finite one, WarpSpec can | `48026b53` |
| 5 | pass | pass, other state count | [`CHOOSE` with several witnesses](../../conformance/choose-multiple-witnesses.md#warpspec) | `7f71d1aa` |
| 1 | pass | fail, exit 75 | [`warpspec-003`](../../findings/warpspec/warpspec-003.md): a function constructor's body that TLC does not evaluate | `06ab5186` |

- **`warpspec-002`.** All 292 reproduce on the CPU with "Encoding overflow". On `3ba4f18`,
  243 pass with TLC's number of distinct states and 25 report a counterexample, as TLC does;
  23 are refused with exit 1, mostly "members of types ... and ..." or "cannot range over";
  one, `1719fcca`, still overflows. It reduces to `Init == x = <<{TRUE}>>` and
  `Next == x' = x \o <<{TRUE}, {FALSE}>>`; the variants are in the finding.
- **`warpspec-005`.** For the 59 that differ in an initial state, TLC run from WarpSpec's
  violating initial state reports the same violation. For the 61 that differ in a successor,
  WarpSpec `6ba9097` reports a violation in a successor of a state from which TLC, evaluating
  the disjuncts of `Next` in order, first meets the error; one of them, `06a690af`, was read.
  `3ba4f18` stops on the error in all 61, as TLC does, and still reports the violation in the
  59. Reduced variants in the finding show the reverse on `3ba4f18`: it stops on an action's
  error where TLC reports a violation found first.
- **`warpspec-004`.** On `3ba4f18`, 6 pass, 2 report a counterexample and 1, `bf220d53`, is
  rejected as a constant `FALSE` invariant.
- **`warpspec-001`.** The 14 are labeled `tail-of-empty-sequence` (9) and
  `subseq-outside-domain` (5) by the triager. `3ba4f18` exits 75 on all of them, with TLC.

The 65 entries on which TLC crashed and WarpSpec completed, 57 with exit 75, 6 passes and 2
counterexamples, are [`tlc-002`](../../findings/TLC/tlc-002.md) on TLC's side (64) and one
worker killed by the interrupted run. They were not rerun.

### 1.2. New findings and conformance

Every reduction below was run on WarpSpec `6ba9097`, `0fe8c52` and `3ba4f18`, on the CPU, and
the findings' reductions also through `warpspec tlc -workers 1` of `3ba4f18`.

- **`warpspec-003`.** `06ab5186` passes `arg`, an application outside the domain, to
  `Act3(a1, a2) == var0' \in [field0 |-> S, field1 |-> [t \in BOOLEAN |-> a1]]["field0"]`.
  TLC never evaluates `a1`; WarpSpec does. It reduces to
  `x' = <<x + 1, [t \in BOOLEAN |-> (1 :> 1)[2]]>>[1]`.
- **`warpspec-004`.** It reduces to `Inv == x \in {Nat, {0}}` with `x = {0}`, which TLC
  cannot evaluate and WarpSpec passes.
- **`warpspec-005`.** It reduces to `Init == x \in 1..3` and
  `Inv == IF x = 1 THEN <<1>>[2] = 1 ELSE FALSE`: TLC stops on the error at `x = 1`, and
  WarpSpec reports the violation at `x = 2`. `3ba4f18` documents its precedence of a false
  invariant over an error.
- **`CHOOSE` order (conformance).** In each of the 5 entries, a variable is assigned a set
  holding `CHOOSE b \in var0 : P`, with `P` true for every `b`, over records or functions that
  differ first in a string, such as `<<"1">>` and `<<"">>`. TLC interned `"1"` before `""` and
  picks the first; WarpSpec picks the second. The tools then reach different states, 11 and 7
  in `7f71d1aa`.

### 1.3. Refusals

WarpSpec exited 1 on 46,875 entries in the prepare phase. Grouped by the first `warpspec:`
message and by TLC's outcome:

| Reason | TLC fail | TLC crash | TLC pass | TLC counterexample |
|---|---:|---:|---:|---:|
| No `TypeOK`, and evaluating `Init` failed while compiling | 24,204 | 8 | 10 | 5 |
| Evaluation error in `Next`, an invariant or a constant | 10,077 | 434 | 6 | 934 |
| No `TypeOK`, and the inference from `Init` failed | 2,782 | 30 | 1,650 | 404 |
| `Init` contains a check that may fail, such as a `CASE` with no arm | 3,791 | 0 | 0 | 0 |
| Unsupported construct: `^` or `SubSeq` on run-time values, a function over a run-time domain, an infinite set | 1,590 | 30 | 197 | 326 |
| Other, such as integer literals that do not fit in 64 bits, "not a boolean", `\` on run-time elements | 232 | 2 | 41 | 67 |
| The runner did not compile (§1.4) | 20 | 0 | 19 | 16 |
| Total | 42,696 | 504 | 1,923 | 1,752 |

The rows have the shape of corpus98-warpspec's. Of the 3,640 refusals of specifications that TLC
passed or found a counterexample in, other than build failures, most are, as there, a missing
`TypeOK` whose inference from `Init` fails.

### 1.4. Failures of the GPU set-up

86 WarpSpec crashes come from the campaign's set-up; the 55 build failures among them are
counted in §1.3 too. None is a WarpSpec defect:

| Count | Stored diagnostic | Cause |
|---:|---|---|
| 55 | exit 1, "build: compiling the runner failed", `rustc` exit 101 or 1 | The disk of the campaign host was full: the failures come in four bursts (2026-12-04 20:2x and 21:2x, 2026-12-05 08:3x and 10:4x UTC), and in each burst some of them report "No space left on device" (18 of 55); the others' output is truncated |
| 6 | "WarpSpec GPU could not be run", `No space left on device` from FuzzTLA | The same bursts |
| 16 | exit 130 in the prepare phase | All end at 2026-12-04 08:45:57 UTC, 30 s before the run was resumed, with the 3 TLC workers killed at that time: the run was interrupted |
| 9 | the prepare phase timed out after 300 s, while building the PTX | Not reproduced: this host has no NVIDIA GPU. WarpSpec announces the build as "minutes for a large model" |

### 1.5. GPU against CPU

Rerun on the CPU, all 293 GPU failures exit 75 and all 5 passes with differing state counts
reach the GPU's counts. The campaign therefore shows no difference between the backends of
`6ba9097`; it does not test `3ba4f18`'s GPU backend, which writes PTX itself.

## 2. TLC

| Count | Directory | Cause | Document |
|---:|---|---|---|
| 560 | `02tlc-crash` | a standard-module error that exits 255 | [`tlc-002`](../../findings/TLC/tlc-002.md) |
| 5 | `02tlc-crash` | as triaged | [`tlc-003`](../../findings/TLC/tlc-003.md) |
| 3 | `02tlc-crash` | worker killed when the run was interrupted at 08:45:57 UTC | — |
| 1 | `02tlc-crash` | timeout: `Init` ranges over `SUBSET` of a function set; a rerun found 134 million distinct states after 10 min | — |
| 42,713 | `02tlc-fail` | existing documents, led by [choose-without-witness](../../conformance/choose-without-witness.md) (12,693), [function-application-outside-domain](../../conformance/function-application-outside-domain.md) (11,242) and [case-without-matching-arm](../../conformance/case-without-matching-arm.md) (8,007) | — |

With `properties = false`, the temporal-formula crashes of corpus98-warpspec, `tlc-009` and
`tlc-010` do not occur. The 38 SANY rejections were not read.

## Follow-ups

- **Use `warpspec tlc` in the next campaign.** Its exit codes and integer semantics are
  TLC's, which removes the integer deviations, and it picks the GPU when there is one. It has
  no `--cache-dir`, so parallel invocations would share the default cache; whether that is safe
  was not checked.
- **`SubSeq` at run time.** Rechecking `warpspec-001` found
  [`warpspec-006`](../../findings/warpspec/warpspec-006.md): `SubSeq` outside the domain of a
  variable's value, in an invariant, is reported as "Encoding overflow" with exit 76, where TLC
  exits 75 on an initial state. No corpus entry shows it.
- **Disk space for GPU campaigns.** The prepare phase builds a runner per input in a cache per
  slot; the campaign host ran out of space four times. Check free space before a run, or clean
  the caches between phases.
- **A campaign against `3ba4f18`.** It widens the encoding on overflow, which removes most of
  `warpspec-002`, and emits PTX without `cuda-oxide`, which may remove the PTX timeouts.
- **Store the generic checker's output**, as recommended after corpus98-warpspec: this triage
  again reran every deviation to see WarpSpec's message.

## Method

- **Triage.** `script/triager.py` classified every crash, failure and aggregator entry.
  `fuzztla export-db` exported the corpus. The WarpSpec crashes were grouped by the first line
  of their stored output and by the first `warpspec: generation:` or `warpspec: build:` line;
  their times come from the envelopes.
- **Rendering.** The 298 aggregator deviations on which TLC completed, the 143 on which TLC
  failed other than on a constant `FALSE` or an integer out of range, the 65 entries on which
  TLC crashed and WarpSpec completed, and the TLC timeout were decoded and rendered in one JVM
  with FuzzTLA `d6ce11e4`, as `FuzzInput.tla` without `Apalache` and `Variants` in `EXTENDS`
  and `FuzzInput.cfg` with `CHECK_DEADLOCK FALSE`, as the generic stage writes them.
- **WarpSpec reruns.** The 298 and the 143 were rerun with `check --cpu --threads 1` and a
  300 s limit on WarpSpec `6ba9097` and `3ba4f18`, built with `make warpspec-build` on aarch64
  Linux (no GPU), with one cache directory per parallel slot. The conformance MWEs and the
  variants of `warpspec-002` were also run on `0fe8c52`
  (`0fe8c526abf33be6f874c0d407ff142f2ca218fb`).
- **TLC reruns.** With the corpus's `tla2tools.jar` on OpenJDK 25.0.5.1 and `-workers 1`. For
  the 59 initial-state differences, WarpSpec's violating initial state was added to the module
  as the initial predicate and checked with TLC.
- **Reduction.** The conformance MWEs and the `warpspec-002` variants were reduced by hand; every
  row was run on TLC and on the three WarpSpec revisions.
