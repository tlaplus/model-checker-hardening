# corpus106-warpspec-gpu: a pbt campaign of TLC against WarpSpec v0.4.0 on a GPU

This report records what corpus106-warpspec-gpu found. It is the third campaign against
[WarpSpec](https://github.com/praveenperera/warpspec), after
[corpus98-warpspec](corpus98-warpspec-pbt.md) and
[corpus99-warpspec-gpu](corpus99-warpspec-gpu-pbt.md). WarpSpec v0.4.0 (`67b6b00`) checked
on an NVIDIA GPU as the generic checker ([ADR 0033](../decisions/0033-generic-checker.md)),
with a separate build phase. It is a `pbt` campaign of 250,000 `module` entries against TLC
`308bdb6`, with invariants only and with the recursion library. `67b6b00` is the head of
WarpSpec's `master` on 2026-12-13, so every result holds for it.

WarpSpec claims TLC compatibility, so a deviation that WarpSpec could avoid is a WarpSpec
finding. Only a result that TLA+ leaves open is a conformance difference. "Known" means recorded
in [`findings/`](../../findings/) or [`conformance/`](../../conformance/) at FuzzTLA `b8386c43`,
or in an earlier triage report. praveenperera/warpspec had 33 issues on 2026-12-13; judged by
their titles, none covers the new findings.

## Summary

- **Four new WarpSpec findings.** Each reproduces on the CPU with the Cranelift JIT
  (`--cpu-backend jit`), which gave the GPU's verdict on every deviation:
  - [`warpspec-009`](../../findings/warpspec/warpspec-009.md), 145 deviations: a constant
    invariant that fails to evaluate stops WarpSpec with exit 75 even when `Init` has no state;
    TLC never evaluates it and passes.
  - [`warpspec-010`](../../findings/warpspec/warpspec-010.md), 82 entries: a constant `FALSE`
    invariant over a set of functions, such as `{[i \in {1} |-> 1]} = {}`, is not rejected with
    TLC's exit 151. WarpSpec reports a violation (50 deviations) or the error of `Init` (32,
    which the aggregator passes because it does not compare failure codes).
  - [`warpspec-011`](../../findings/warpspec/warpspec-011.md), 1 (`5e75a197`): the body of a
    function constructor under `DOMAIN` in a tuple is evaluated, where TLC does not evaluate it.
  - [`warpspec-012`](../../findings/warpspec/warpspec-012.md), 1 (`59af288b`): the compiled
    pipeline, which the GPU runs, stops at the first true disjunct of a `RECURSIVE` operator in
    an action and passes, where TLC stops on an error in a later disjunct. This is ttla's
    [`ttla-004`](../../findings/ttla/ttla-004.md).
- **Configuration, not WarpSpec.** 290 deviations, and 176 entries with different failure codes
  that pass the aggregator, are [integers outside TLC's
  range](../../conformance/integer-outside-tlc-range.md#warpspec): the campaign ran `warpspec
  check` without `--tlc-ints`. With `--tlc-ints`, WarpSpec exits 255 on all 290 with "TLC can't
  handle a number this big", as TLC does.
- **Interpreter and compiled pipeline differ.** WarpSpec's default CPU backend, `auto`, runs the
  interpreter on a cold check; the GPU and `jit` run the compiled pipeline. On the CPU, `auto`
  agrees with TLC on 138 of the 145 `warpspec-009` entries and refuses `59af288b`, where the two
  pipelines disagree. A CPU rerun with the default backend does not show GPU verdicts.
- **Refusals.** 49,574 entries were refused in the prepare phase with exit 1, 6,565 of them
  where TLC passed and 7,511 where it found a counterexample; the reasons are those of
  corpus99-warpspec-gpu, led by a missing `TypeOK` whose inference from `Init` fails. 312 more
  stopped at run time with "Encoding overflow", exit 1. The campaign's limits, 512 MB and 30 s,
  killed or timed out 1,321 WarpSpec runs.
- **TLC.** No new TLC defect. The crashes are [`tlc-002`](../../findings/TLC/tlc-002.md)
  (1,377), [`tlc-003`](../../findings/TLC/tlc-003.md) (27), 3 timeouts and 1 out of memory.
  On the 584 `tlc-002` entries WarpSpec reaches, it exits 255 too.

## Setup

| Item | Value |
|---|---|
| Technique, kind | `pbt`, `module`; `ignore = ["unbound", "exotic"]`; `always`, `eventually`, `leads_to` and `enum_set` weighted ×16, `name` ×8; the `recursion` library as custom operators, `link = "diff"`. `[generic] apalache = false`, `fairness = false`, `properties = false`, so no folds, variants, fairness or temporal properties |
| Generator | `max_steps = 5`, `max_variables = 3`, `integer_literals = "boundary"`, `max_collection_size = 8`, seed `167829311805730085`; 250 generations of 1,000 with `feedback_ratio = 0.5` |
| Checkers | `tlc` (1 worker, 512 MB, 30 s) and `generic` (16 processes, 512 MB, 30 s per phase, one run phase at a time); no `apalache`, no `tlcn` |
| Known-defect quarantine | `signatures/known-defects.toml`; 503 entries kept in `00-known-defects`, matching `sequence-set`, `string-set`, `integer-literal-outside-tlc-range`, `division-by-literal-zero`, `modulo-by-literal-zero` and `zero-power-zero` |
| TLC | `tools/tla2tools.jar`, tlaplus/tlaplus `308bdb6` (`308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11), `-fp 114` |
| WarpSpec | `tools/warpspec`, praveenperera/warpspec `67b6b00` (`67b6b00dcc2d50fd059a29d8ca277471787706e9`, v0.4.0, 2026-12-11), an x86-64 build, on an NVIDIA RTX A4000 (`sm_86`). Prepare phase `check --gpu --build-only --cache-dir {cache} {module} {config}`, run phase `check --gpu --cache-dir {cache} --threads 1 {module} {config}`; `config_lines = ["CHECK_DEADLOCK FALSE"]`, `errors = "exact"` |
| Apalache | not run; the corpus holds the Apalache `0.63.0` (`67b8ec69`) JAR only because `init` copies it |
| FuzzTLA | `b8386c43`, the head of `main` when the campaign started; used to triage, export and render the entries |
| Run | 2026-12-12 14:31 to 2026-12-13 05:32 (UTC). Worker time: TLC 2,581 min, WarpSpec 14,401 min |

| Directory | Entries | Classified by the triager | `NEW` after triage |
|---|---:|---:|---:|
| `01parser-fail` | 82 | not read | — |
| `02tlc-crash` | 1,408 | 1,404, and 3 `TIMEOUT` | 1 |
| `02tlc-fail` | 35,429 | 35,428 | 1 |
| `02gen-crash` | 51,799 | 0, and 193 `TIMEOUT` | 51,606 |
| `02gen-fail` | 9 | 0 | 9 |
| `03aggregator-fail` | 487 | 341 | 146 |
| `04quality-pass`, `04quality-fail` | 3,755, 193,868 | — | — |

The entries split by outcome pair. An entry on which either tool crashed is stored in `02tlc-*`
and `02gen-*` and not aggregated; `spec_eval` and `parse` are FuzzTLA's failure codes.

| TLC | WarpSpec | Aggregator | Entries |
|---|---|---|---:|
| fail (`spec_eval`) | fail (`spec_eval`) | pass | 75,131 |
| pass | pass | pass | 58,561 |
| counterexample | counterexample | pass | 49,357 |
| fail (`parse`) | fail (`parse`) | pass | 14,366 |
| fail (`spec_eval`) | fail (`parse`) | pass | 176 |
| fail (`parse`) | fail (`spec_eval`) | pass | 32 |
| fail (`spec_eval`) | pass | fail | 151 |
| pass | fail (`spec_eval`) | fail | 145 |
| fail (`spec_eval`) | counterexample | fail | 140 |
| fail (`parse`) | counterexample | fail | 50 |
| counterexample | fail (`spec_eval`) | fail | 1 |
| fail, counterexample, pass, crash | crash | — | 35,429, 8,146, 6,825, 1,399 |
| crash | fail (`spec_eval`) | — | 9 |

## 1. WarpSpec

The 487 aggregator deviations and the 32 entries with TLC's `parse` and WarpSpec's
`spec_eval` were rendered and rerun on TLC and on WarpSpec `67b6b00` on the CPU, with the default
backend and with `--cpu-backend jit`. TLC gave the stored verdict on all 519, and `jit` the GPU's
exit status on all 519.

### 1.1. Deviations

| Deviations (of 487) | TLC | WarpSpec | Cause | Document |
|---:|---|---|---|---|
| 150 | fail | pass | Integer outside TLC's range, no `--tlc-ints` | [integer-outside-tlc-range](../../conformance/integer-outside-tlc-range.md#warpspec) |
| 140 | fail | counterexample | As above | as above |
| 145 | pass, no initial state | fail, exit 75 | Constant invariant that fails, evaluated without an initial state | [`warpspec-009`](../../findings/warpspec/warpspec-009.md) |
| 50 | fail, exit 151 | counterexample | Constant `FALSE` invariant over a set of functions not rejected | [`warpspec-010`](../../findings/warpspec/warpspec-010.md) |
| 1 | counterexample | fail, exit 75 | Function constructor's body under `DOMAIN` in a tuple | [`warpspec-011`](../../findings/warpspec/warpspec-011.md), `5e75a197` |
| 1 | fail, exit 75 | pass | First true disjunct of a `RECURSIVE` operator in an action | [`warpspec-012`](../../findings/warpspec/warpspec-012.md), `59af288b` |

- **`warpspec-009`.** Every one has an unsatisfiable `Init`, such as `var0 \in S \ S`, and a
  constant invariant that fails: a `CHOOSE` without a witness (49), a `CASE` without a true arm
  (36), `Head(<<>>)` (18), an application outside a domain (28), `Int` compared with `{}` (7)
  and others (7). `auto` passes 138 of them, as TLC does; on the 7 with `Int`, its interpreter
  declines and the compiled pipeline stops.
- **`warpspec-010`.** Each invariant builds sets of the functions `[indexedArg \in {k} |-> k]`;
  the interpreter finds the value `FALSE` and declines, and the compiled pipeline checks the
  invariant on the states. The 32 hidden entries are the same invariants with an `Init` that
  fails: TLC rejects the invariant first, WarpSpec stops on `Init`.
- **`warpspec-011` and `warpspec-012`.** Reduced by hand from the two entries; the reductions
  are in the findings. `auto` exits 75 on `5e75a197` and refuses `59af288b` with exit 1.
- **Integers.** The 290 hold a literal outside TLC's range, such as `2147483648`. Rerun with
  `--tlc-ints`, `jit` exits 255 on all 290, as TLC does. 176 entries where TLC fails on such a
  literal and WarpSpec rejects the input, and 8 where WarpSpec meets a later error and exits
  255, have the same cause.

### 1.2. Refusals and limits

WarpSpec crashed on 51,799 entries; it does not crash in the sense of a fatal signal, but
FuzzTLA stores every exit 1, every exit 255 without TLC's integer message, and every killed or
timed-out run as a crash:

| WarpSpec | TLC fail | TLC crash | TLC pass | TLC counterexample | Total |
|---|---:|---:|---:|---:|---:|
| Refused in the prepare phase, exit 1 | 34,691 | 807 | 6,565 | 7,511 | 49,574 |
| Killed by the 512 MB limit in the prepare phase | 514 | 4 | 126 | 459 | 1,103 |
| Exit 255 in the run phase | 8 | 584 | 0 | 0 | 592 |
| "Encoding overflow" in the run phase, exit 1 | 115 | 0 | 113 | 84 | 312 |
| Prepare phase timed out after 30 s | 86 | 2 | 14 | 89 | 191 |
| Killed by the 512 MB limit in the run phase | 13 | 2 | 7 | 3 | 25 |
| Run phase timed out after 30 s | 2 | 0 | 0 | 0 | 2 |

The prepare-phase refusals, grouped by their `warpspec: generation:` message:

| Reason | TLC fail | TLC crash | TLC pass | TLC counterexample | Total |
|---|---:|---:|---:|---:|---:|
| No `TypeOK`, and the inference from `Init` failed | 16,013 | 86 | 5,097 | 2,264 | 23,460 |
| Evaluation error while generating, or a check in `Init` that may fail | 12,546 | 497 | 53 | 2,726 | 15,822 |
| TLC's enumeration order or duplicate multiplicity not provable | 2,286 | 152 | 690 | 1,164 | 4,292 |
| `RECURSIVE` that neither unrolls nor lowers to a loop | 566 | 24 | 181 | 190 | 961 |
| Infinite set, `^` on run-time values and other unsupported constructs | 3,280 | 48 | 544 | 1,167 | 5,039 |

Refusals are WarpSpec's declared limits, not wrong verdicts, and none is filed. The
enumeration-order and recursion refusals have no row in corpus99-warpspec-gpu's table: v0.4.0
refuses where it cannot prove that it enumerates a set in TLC's order. The 312 run-time encoding overflows, which
corpus99-warpspec-gpu saw with exit 75 as [`warpspec-002`](../../findings/warpspec/warpspec-002.md),
now stop with exit 1 and "This is a limit of warpspec's state encoding, not an error TLC raises".
The 592 exits 255 are evaluation errors in `Next` that TLC reports with exit 255 too, mostly
`Head(<<>>)` under `tlc-002`; on the 8 where TLC fails, TLC stopped first on an integer outside
its range. The kills and timeouts come from the campaign's limits, an eighth of corpus99's
memory and a tenth of its time.

## 2. TLC

| Count | Directory | Cause | Document |
|---:|---|---|---|
| 1,377 | `02tlc-crash` | a standard-module error that exits 255 | [`tlc-002`](../../findings/TLC/tlc-002.md) |
| 27 | `02tlc-crash` | as triaged | [`tlc-003`](../../findings/TLC/tlc-003.md) |
| 3 | `02tlc-crash` | timeout after 30 s | — |
| 1 | `02tlc-crash` | out of memory under 512 MB, `dc5cea2e` | — |
| 35,428 | `02tlc-fail` | existing documents, led by [function-application-outside-domain](../../conformance/function-application-outside-domain.md) (12,233), [choose-without-witness](../../conformance/choose-without-witness.md) (8,978) and [case-without-matching-arm](../../conformance/case-without-matching-arm.md) (7,285) | — |
| 1 | `02tlc-fail` | `StackOverflowError`, `a2d29b30`; not reproduced | — |

`a2d29b30` stopped with a `StackOverflowError` in the campaign. Rerun with the same TLC and
`-fp 114`, it stops on a function applied outside its domain in an initial state, exit 75, the
failure code FuzzTLA stored with the overflow; the overflow depends on the campaign worker's
stack. On the 9
entries in `02gen-fail`, TLC crashed by `tlc-003` (7) or `tlc-002` (2), and WarpSpec reported
the evaluation error that the crash hides.

## Follow-ups

- **Upstream reports.** `warpspec-009` to `warpspec-012` are ready to report to
  praveenperera/warpspec, `warpspec-010` first, since it turns TLC's rejection into a
  violation on every backend.
- **Run with `--tlc-ints`.** It removes the 290 integer deviations and the 176 hidden ones;
  `generic/warpspec-gpu.toml` should pass it.
- **Recheck on the CPU with `jit`.** The default CPU backend's interpreter hides GPU verdicts;
  a CPU rerun of a GPU campaign should use `--cpu-backend jit`.
- **Limits.** 512 MB and 30 s per phase killed or timed out 1,321 WarpSpec runs and 4 TLC runs;
  corpus99-warpspec-gpu used 4,096 MB and 300 s.
- **Failure codes.** 208 entries pass the aggregator with different failure codes on the two
  tools, 32 of them `warpspec-010`; comparing failure codes, or reporting them, would expose
  such classes.

## Method

- **Triage.** `script/triager.py` classified every crash, failure and aggregator entry, and
  `fuzztla export-db` at FuzzTLA `b8386c43` gave the outcome pairs and stage times. The WarpSpec
  crashes were grouped by their first stored line and their first `warpspec: generation:`
  message, and joined with TLC's outcome by entry hash.
- **Rendering.** The 487 deviations, the 32 entries with TLC's `parse` and WarpSpec's
  `spec_eval`, the 9 entries of `02gen-fail` and `a2d29b30` were decoded and rendered in one JVM
  with FuzzTLA `b8386c43`, as `FuzzInput.tla` without `Apalache` and `Variants` in `EXTENDS` and
  `FuzzInput.cfg` with `CHECK_DEADLOCK FALSE`, as the generic stage writes them, beside
  `RecursionTLC.tla`.
- **WarpSpec reruns.** On WarpSpec `67b6b00`, built with `make warpspec-build` (cargo 1.99.1) on
  aarch64 Linux without a GPU, with `check --cpu --threads 1` and `--cpu-backend auto` and
  `jit`, one cache directory per run and a 300 s limit; the integer deviations also with
  `--tlc-ints`.
- **TLC reruns.** With the corpus's `tla2tools.jar`, `-workers 1 -fp 114`, on OpenJDK 25.0.5.1.
- **Reduction.** The findings were reduced by hand, and every row of their tables was run on
  TLC and on WarpSpec with `auto` and `jit`, and, where the table says so, `rustc`. The issues
  of praveenperera/warpspec were read by title on 2026-12-13.
