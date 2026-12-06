# corpus100-tlx: a pbt campaign of TLC against tlx 0.2.1

This report records what corpus100-tlx found. It is the first campaign with tlx, a model checker
that reads TLC's configuration and claims its exit statuses (`tlx check -tlc`), run as the generic
checker ([ADR 0033](../decisions/0033-generic-checker.md)). It is a `pbt` campaign of 100,000
`module` entries against TLC `5073dc5`, with temporal properties, fairness and the folds of the
`Apalache` module enabled. The report covers:
1. tlx's disagreements with TLC, its failures and its timeouts;
2. TLC's failures, and whether any of them is new.

tlx claims TLC compatibility, so a deviation that tlx could avoid is a tlx finding, as for
WarpSpec in [corpus99-warpspec-gpu](corpus99-warpspec-gpu-pbt.md). Where the deviation comes from
TLC's side, it is a TLC finding.

"Known" means recorded in [`findings/`](../../findings/) or
[`conformance/`](../../conformance/) at FuzzTLA `33c70e52`, or in an earlier triage report.

## Summary

- **Six new tlx findings**, each with a reproduction checked against TLC:
  - [`tlx-001`](../../findings/tlx/tlx-001.md), 2,358 entries: `TRUE` or `FALSE` as the
    subscript of `WF_`, `SF_` or `[A]_` is rejected as "Unknown operator", exit 150. It is the
    largest class of the campaign; 728 of the entries are aggregator deviations.
  - [`tlx-002`](../../findings/tlx/tlx-002.md), 136 entries: `ENABLED` in `Init` stops with
    "ENABLED evaluated without a current state", exit 75, where TLC evaluates it.
  - [`tlx-003`](../../findings/tlx/tlx-003.md): a Boolean `ApaFoldSet` conjunct before the
    primed assignments of `Next` makes the compiled tier loop; `-interp` finishes at once.
  - [`tlx-004`](../../findings/tlx/tlx-004.md): nested folds whose innermost operator fails take
    time exponential in the nesting, in both tiers, where TLC stops at once. With `tlx-003`, it
    accounts for the 322 tlx runs that timed out or were killed.
  - [`tlx-005`](../../findings/tlx/tlx-005.md), 42 entries: a property with a constant `FALSE`
    conjunct, which TLC rejects with exit 151, is checked.
  - [`tlx-006`](../../findings/tlx/tlx-006.md), 6 entries: the eventuality of `FALSE ~> Q` is
    evaluated, which TLC's liveness translation removes, so tlx stops on an error TLC never meets.
- **One new TLC finding**, [`tlc-026`](../../findings/TLC/tlc-026.md): an evaluation error in a
  temporal property on an initial state exits 255, or 75 when TLC's diagnostic replay meets
  another error. It explains 1,068 entries on which TLC exited 75 and tlx 255. tlx reports the
  same error with 255 in every case.
- **Agreement.** TLC and tlx agreed on 93,583 of the 99,977 checked entries, including the exit
  status of 48,898 failures.
- **TLC.** No other new TLC defect. The crashes are the known
  [temporal-formula limits](../../conformance/tlc-temporal-formula-limits.md) (2,281),
  [`tlc-010`](../../findings/TLC/tlc-010.md) (970), [`tlc-009`](../../findings/TLC/tlc-009.md)
  (708), [`tlc-002`](../../findings/TLC/tlc-002.md) (163), `tlc-003` and `tlc-012` (1 each), and
  one worker that the campaign host's full disk stopped.
- **Not reduced:** 3 aggregator deviations (§1.1).

## Setup

| Item | Value |
|---|---|
| Technique, kind | `pbt`, `module`; `ignore = ["unbound", "exotic"]`; `always`, `eventually`, `leads_to` and `enum_set` weighted ×16, `name` ×8 |
| Generator | `max_steps = 5`, `max_variables = 3`, `integer_literals = "boundary"`, `max_collection_size = 8`; seed `1459794594067802223`. `[generic] apalache = true`, `fairness = true`, `properties = true`, so folds, variants, fairness and temporal properties are generated |
| Checkers | `tlc` (1 worker, 4,096 MB, 300 s) and `generic` (16 processes, 4,096 MB, 300 s); no `apalache`, no `tlcn` |
| Known-defect quarantine | none (`known_defects = []`) |
| TLC | `tools/tla2tools.jar`, tlaplus/tlaplus `5073dc5` (`5073dc59fc5b1e90558b178f034f910a0d1aab2d`, tla2tools 2026-12-03), `-fp 91` |
| tlx | `tools/tlx-1140ecb59284`, tlx 0.2.1, build `1140ecb59284`, an x86-64 build with debug information. Command line `check -tlc -workers 1 -deadlock -config {config} {module}`, `errors = "exact"`. The generic stage writes the module with `Apalache` and `Variants` in `EXTENDS` and copies FuzzTLA's two modules beside it |
| Apalache | not run; the corpus holds the Apalache `0.63.0` (`67b8ec69`) JAR only because `init` copies it |
| FuzzTLA | `33c70e52`, used to triage, render and rerun the entries. It decoded every entry |
| Run | 2026-12-05 19:46 to 2026-12-06 10:32 (UTC), until `max_entries = 100000`, resumed once at 09:49. Worker time: TLC 1,523 min, tlx 2,212 min, of which 1,626 on the 6,394 entries outside `04quality-*` |

| Directory | Entries | Classified by the triager | `NEW` after triage |
|---|---:|---:|---:|
| `01parser-fail` | 22 | not read | — |
| `01parser-crash` | 1 | 0 | 0, host disk full (§1.5) |
| `02tlc-crash` | 4,125 | 1,843 | 0 |
| `02tlc-fail` | 1,341 | 1,331 | 0 |
| `02gen-crash` | 2,331 | 0, and 308 `TIMEOUT` | 0 |
| `02gen-fail` | 3,000 | 0 | 0 |
| `03aggregator-fail` | 880 | 44 | 3, not reduced |
| `02gen-counterexample`, `02gen-pass` | 130, 53 | — | — |
| `02tlc-counterexample`, `02tlc-pass` | 33, 15 | — | — |

The triager has no signatures for tlx yet, so every tlx failure is `NEW` to it; this triage
classified them. The 99,977 checked entries split by outcome pair:

| TLC | tlx | Aggregator | Entries |
|---|---|---|---:|
| fail | fail | pass | 48,898 |
| counterexample | counterexample | pass | 22,474 |
| pass | pass | pass | 22,211 |
| crash | fail | — | 3,000 |
| fail | crash | — | 1,341 |
| crash | crash | — | 942 |
| counterexample | fail | fail | 533 |
| pass | fail | fail | 302 |
| crash | counterexample, pass | — | 130, 53 |
| fail | counterexample | fail | 38 |
| counterexample, pass | crash | — | 33, 15 |
| fail | pass | fail | 7 |

A tlx crash is an exit status that TLC does not use for a verdict, here 255, or a timeout or a
kill. The generic stage stores tlx's output for a crash but not for a failure, so the failures
were rendered and rerun (see [Method](#method)).

## 1. tlx

### 1.1. Deviations

The 880 aggregator deviations:

| Count | TLC | tlx | Cause | Example |
|---:|---|---|---|---|
| 728 | 261 pass, 467 counterexample | fail, exit 150 | [`tlx-001`](../../findings/tlx/tlx-001.md): `WF_FALSE(A)`, `[A]_FALSE` and the like are "Unknown operator" | `000d8c82` |
| 106 | 40 pass, 66 counterexample | fail, exit 75 | [`tlx-002`](../../findings/tlx/tlx-002.md): `ENABLED` in `Init` | `0c8e5027` |
| 42 | fail, exit 150, "trivially false because FALSE is false" | 37 counterexample, 5 pass | [`tlx-005`](../../findings/tlx/tlx-005.md) | `66dea24e` |
| 1 | fail, exit 150 | pass | TLC's parse failed while the host's disk was full (§1.5); a rerun agrees | `11872cbe` |
| 1 | fail, exit 75, function application outside the domain | pass | on a rerun, TLC exits 75 with "TLC threw an unexpected exception"; not reduced | `45f018ef` |
| 1 | fail, exit 75, function application outside the domain in `Init` | counterexample, invariant violated by an initial state | different evaluation order in the initial states; not reduced | `b7875cad` |
| 1 | pass, no initial state | fail, exit 75, `CASE` error under `IsFiniteSet` in `Init` | TLC does not evaluate the failing set; not reduced | `946800dd` |

### 1.2. tlx crashes where TLC completed

| Count | TLC | tlx | Cause |
|---:|---|---|---|
| 1,068 | fail, exit 75 | exit 255, an evaluation error in `Prop` | [`tlc-026`](../../findings/TLC/tlc-026.md) on TLC's side |
| 305 | 263 fail, 29 counterexample, 13 pass | 291 timeouts, 14 killed at 4,096 MB | [`tlx-003`](../../findings/tlx/tlx-003.md) and [`tlx-004`](../../findings/tlx/tlx-004.md) |
| 7 | fail, exit 150, "the identifier step is either undefined" in `ENABLED` of a primed expression | exit 255, "the identifier step' is either undefined" | both refuse; TLC's side is the shape of [`tlc-012`](../../findings/TLC/tlc-012.md) |
| 6 | 2 pass, 2 counterexample, 2 invariant violation | exit 255, an evaluation error in the consequent of `FALSE ~>` | [`tlx-006`](../../findings/tlx/tlx-006.md) |
| 3 | fail | exit 255 or "No space left on device" | host disk full (§1.5) |

- **`tlc-026`.** In all 1,068 entries tlx stops on an evaluation error of the temporal property,
  with 255, the status TLC gives the same error when nothing else fails. TLC's 75 comes from its
  call-stack replay: rerun without the invariants, TLC exits 255 on 553 entries, 544 of which
  have one initial state, and 75 on 510, 501 of which have two or more. tlx's messages for a
  function applied outside its domain differ in wording from TLC's ("Attempted to apply function
  to argument ..." against "In applying the function ..."), which is not a verdict difference.
- **`tlx-003` and `tlx-004`.** 321 of the 322 runs that did not finish, including 17 where TLC
  crashed, apply `ApaFoldSet`. On a random sample of 39, replacing `ApaFoldSet` by its
  `RECURSIVE` definition let 14 finish, with TLC's verdict or `tlc-026`'s status; the other 25
  still did not finish in 90 s under emulation. The inspected ones nest folds of lambdas around
  an operator that fails, as `1b45f07f`, which was reduced to `tlx-004`. The two that TLC fails
  with a `StackOverflowError` are among them.

### 1.3. Results where TLC crashed

Of the 4,125 entries on which TLC crashed, tlx failed 3,000, crashed on 942 and decided 183:

| TLC crash | tlx |
|---|---|
| [Temporal-formula limits](../../conformance/tlc-temporal-formula-limits.md), 2,281 | 1,469 `tlx-001`; 484 exit 75; 97 exit 255; 128 counterexample, 52 pass; 40 exit 150 on an evaluation error; 11 timeouts |
| [`tlc-010`](../../findings/TLC/tlc-010.md), 970 | 697 exit 255, as TLC; 146 exit 75; 120 `tlx-001`; 5 timeouts; 2 counterexample |
| [`tlc-009`](../../findings/TLC/tlc-009.md), 708 | 653 exit 150 with the evaluation error; 32 `tlx-001`; 15 exit 75; 6 exit 255; 1 timeout, 1 pass |
| [`tlc-002`](../../findings/TLC/tlc-002.md), 163 | 123 exit 255, as TLC; 31 exit 75; 9 `tlx-001` |
| `tlc-003`, `tlc-012`, host disk full | 1 each |

TLC gives no reference verdict for these, so they were not compared further. tlx checks the
shapes TLC cannot handle; whether its 183 verdicts are right is open. Where TLC escapes with
error 1000 on an error in a constant eventuality (`tlc-009`), tlx reports the error itself and
exits 150.

### 1.4. New findings

Every reduction was run with the corpus's tlx binary and TLC JAR, as in [Method](#method).

- **`tlx-001`.** `000d8c82` has `Fairness == WF_FALSE(([FALSE]_FALSE <=> FALSE))`. The
  reduction keeps one keyword subscript; parenthesized, `(FALSE)`, it parses.
- **`tlx-002`.** `0c8e5027` assigns `var0` an element of `VariantGetOrElse("Tag3", IF ENABLED
  FALSE THEN ... ELSE ..., ...)`; it reduces to `Init == x = ENABLED FALSE`. All 136 errors are
  in `Init`.
- **`tlx-003`.** `4281e75e`, which TLC passes with one state, has
  `ApaFoldSet(Lambda6, FALSE, {[field4 |-> TRUE], [field4 |-> FALSE]})` as a conjunct of `Next`;
  replacing `Next` by `UNCHANGED` lets tlx finish. It reduces to
  `Next == ApaFoldSet(L, TRUE, {1, 2}) /\ x' = x`.
- **`tlx-004`.** `1b45f07f` still hung with `-interp` and with a `RECURSIVE` fold; TLC stops at
  once on a `CHOOSE` without a witness inside its innermost fold. It reduces to three nested
  `ApaFoldSet` whose innermost operator is `<<>>[1]`; the time grows with the sizes of the
  folded sets, from 0.5 s to more than 300 s.
- **`tlx-005`.** TLC's `SpecProcessor.processConfigProps` rejects a conjunct of the property
  that evaluates to `FALSE`; tlx does so only for a property that is `FALSE` as a whole, with
  another message and exit 150.
- **`tlx-006`.** In `bb806dd3`, `Prop == [](FALSE ~> <<TRUE, FALSE>>[step])` with `step = 0` in
  the initial state. TLC simplifies the formula before it evaluates any state predicate.
- **`tlc-026`.** Read from TLC's `ModelChecker`: `liveCheck.addInitState` evaluates the property
  before the invariants, and the replay under `CallStackTool` skips it for seen states.

### 1.5. Failures of the campaign host

At 2026-12-06 00:18:54 to 00:18:56 UTC the disk of the campaign host was full: 1 parser worker
and 1 TLC worker exited, TLC reported "Parsing or semantic analysis failed" on 2 entries, and tlx
could not be run on 3. None is a defect.

## 2. TLC

| Count | Directory | Cause | Document |
|---:|---|---|---|
| 1,764 | `02tlc-crash` | "Temporal formulas containing actions must be of forms <>[]A or []<>A" (2214) | [tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md) |
| 517 | `02tlc-crash` | "TLC cannot handle the temporal formula" (2213) | [tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md) |
| 970 | `02tlc-crash` | an evaluation error while checking liveness | [`tlc-010`](../../findings/TLC/tlc-010.md) |
| 708 | `02tlc-crash` | an evaluation error in a constant eventuality | [`tlc-009`](../../findings/TLC/tlc-009.md) |
| 163 | `02tlc-crash` | a standard-module error that exits 255 | [`tlc-002`](../../findings/TLC/tlc-002.md) |
| 1, 1 | `02tlc-crash` | as triaged | [`tlc-003`](../../findings/TLC/tlc-003.md), [`tlc-012`](../../findings/TLC/tlc-012.md) |
| 1 | `02tlc-crash` | worker exited, host disk full | — |
| 1,331 | `02tlc-fail` | existing documents, led by [function-application-outside-domain](../../conformance/function-application-outside-domain.md) (635), [choose-without-witness](../../conformance/choose-without-witness.md) (291) and [case-without-matching-arm](../../conformance/case-without-matching-arm.md) (244) | — |
| 7 | `02tlc-fail` | `ENABLED` of a primed expression such as `(CASE step > 1 -> step)'`, "the identifier step is either undefined or not an operator", exit 150 | shape of [`tlc-012`](../../findings/TLC/tlc-012.md) |
| 2 | `02tlc-fail` | "This was a Java StackOverflowError", exit 75, on a recursion through folds | — |
| 1 | `02tlc-fail` | "Parsing or semantic analysis failed", host disk full | — |

The temporal-formula limits are the largest share of TLC's crashes because the campaign ran
without a known-defect quarantine. [`tlc-026`](../../findings/TLC/tlc-026.md) is new; it shows
only against a second checker, since TLC's exit status is the only symptom outside its printed
positions. The 22 SANY rejections were not read.

## Follow-ups

- **A signature for `tlx-001`.** `WF_`, `SF_` or `[A]_` with `TRUE` or `FALSE` as the subscript
  is a structural shape; quarantining it would recover 2,358 entries, 2.4% of the campaign.
- **Store the generic checker's output for failures**, as recommended after corpus98-warpspec:
  this triage again reran the 3,000 failures to see tlx's messages.
- **Separate `tlx-003` and `tlx-004` one by one.** Only a sample was rerun, because each tlx
  rerun under emulation takes up to two minutes. A native x86-64 host, or a native tlx build,
  would make it cheap.
- **Check tlx's verdicts where TLC cannot.** The 183 entries that TLC cannot check and tlx
  decides could be compared with Apalache.
- **Report `tlx-001` to `tlx-006` upstream** once the tlx source revision is known; the
  executable carries its version, 0.2.1, and the build `1140ecb59284` only.

## Method

- **Triage.** `script/triager.py` classified the crashes, failures and aggregator entries. The
  TLC crashes it left `NEW` were grouped by TLC's error code in the first line of the stored
  output. tlx's crashes were grouped by exit status and first `Error:` line of the stored output,
  and by the definition that the reported line falls into.
- **Rendering.** All 6,394 entries outside `04quality-*` with a checker result were decoded and
  rendered in one JVM with FuzzTLA `33c70e52`, as `FuzzInput.tla` with `Apalache` and `Variants`
  in `EXTENDS`, FuzzTLA's `Apalache.tla` and `Variants.tla`, and `FuzzInput.cfg`, as the
  generic stage writes them.
- **tlx reruns.** This host is aarch64 Linux, and the corpus's tlx is an x86-64 executable. It
  ran through `qemu-x86_64` 8.2.2 with the amd64 `libc6` and `libgcc-s1` of Ubuntu 24.04 and a
  preloaded library that replaces `pthread_getattr_np` for the main thread, because qemu 8.2
  crashes when the guest reads `/proc/self/maps`. The command line was the campaign's. All 3,051
  failures with exit 150 and the 136 with "ENABLED evaluated without a current state" were rerun;
  the timeouts were rerun on a sample with `-interp` and with `ApaFoldSet` replaced by its
  `RECURSIVE` definition. Times under emulation are slower than the campaign's and are given only
  to compare rows.
- **TLC reruns.** With the corpus's `tla2tools.jar` on OpenJDK 25.0.5.1, `-workers 1 -deadlock
  -fp 91` and the campaign's seed, on all 1,082 entries where TLC completed and tlx exited 255,
  once with the campaign's configuration and once without its `INVARIANT`. TLC's sources at
  `5073dc5` were read for `tlc-026` and `tlx-006`.
- **Reduction.** By hand, guided by replacing top-level definitions of an entry; every row of
  every finding was run on both tools.
