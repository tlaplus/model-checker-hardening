# corpus101-tlx: a gbt campaign of TLC against tlx 0.2.1

This report records what corpus101-tlx found. It is the second campaign with tlx, run as the
generic checker ([ADR 0033](../decisions/0033-generic-checker.md)) in its TLC-compatible mode
(`tlx check -tlc`), and the first with graph-based testing
([ADR 0023](../decisions/0023-graph-based-testing.md)): 1,000,000 `graph` entries, half of each
generation mutated from earlier ones, checked by TLC `ee917f6` and tlx. The report covers:
1. tlx's disagreements with TLC, its failures and its timeouts;
2. TLC's failures, and whether any of them is new.

As in [corpus100-tlx](corpus100-tlx-pbt.md), a deviation that tlx could avoid is a tlx finding,
and one that comes from TLC's side is a TLC finding.

"Known" means recorded in [`findings/`](../../findings/) or
[`conformance/`](../../conformance/) at FuzzTLA `fba71085`, or in an earlier triage report.

## Summary

- **Four new tlx findings**, each reduced and checked against TLC:
  - [`tlx-007`](../../findings/tlx/tlx-007.md), 12 entries: under `ENABLED`, tlx applies a
    function constructor to an argument outside its domain and uses the body's value, where TLC
    stops with exit 75. 8 of them report an invariant violation that the specification does not
    define.
  - [`tlx-008`](../../findings/tlx/tlx-008.md), 1 entry: tlx evaluates `(ENABLED P)'` in the
    current state. The reduction is a verdict difference: TLC reports an invariant violation,
    tlx passes.
  - [`tlx-009`](../../findings/tlx/tlx-009.md), 1 entry: `IsFiniteSet` of a set holding a
    function over `Int` and another element makes tlx's interpreter enumerate `Int` and exit 75;
    TLC evaluates it to `TRUE`. The compiled tier fails where it hands the action to the
    interpreter.
  - [`tlx-010`](../../findings/tlx/tlx-010.md), 1,338 entries: on states with long sequences,
    tlx's compiled tier re-encodes every state on each layout miss and needs several times
    the memory of TLC. It was killed at 4,096 MB or stopped "out of memory" where TLC finished,
    mostly in seconds.
- **Known tlx findings** account for most other deviations: [`tlx-004`](../../findings/tlx/tlx-004.md)
  (2,467 timeouts), [`tlx-002`](../../findings/tlx/tlx-002.md) (1,632),
  [`tlx-001`](../../findings/tlx/tlx-001.md) (514, also in the form `<<A>>_FALSE`) and
  [`tlx-003`](../../findings/tlx/tlx-003.md) (156 timeouts, with the fold under `ENABLED`).
  `tlx-001` and `tlx-003` are extended with these forms.
- **Recheck with tlx `ca9b3ae`**, the head of tlx's `main` on 2026-12-09, which `main` now pins
  ([section 3](#3-recheck-with-tlx-ca9b3ae)): it fixes `tlx-001`, `tlx-002`, `tlx-003`,
  `tlx-005`, `tlx-006` and `tlx-008`, which are closed, and `tlx-004` except for folds in an
  applied function constructor. `tlx-007`, `tlx-009` and `tlx-010` reproduce.
- **No new TLC finding.** TLC's crashes are [`tlc-002`](../../findings/TLC/tlc-002.md)
  (16,956), heap or disk exhaustion on huge values (197), and known findings. 13,098 of the
  `tlc-002` entries end with the same error and exit 255 in tlx.
- **Agreement.** 976,790 of the 999,951 parsed entries agreed and went to the quality gate.
- **Not reduced:** 6 tlx timeouts where TLC finished; 1 aggregator entry did not reproduce.

## Setup

| Item | Value |
|---|---|
| Technique, kind | `gbt`, `graph`; 20 to 32 nodes, up to 2 extra successors per node, no edge guards, no temporal properties (`[graph] properties = false`) |
| Generator | `max_variables = 3`, `integer_literals = "boundary"`, `max_collection_size = 8`, `ignore = ["unbound", "exotic"]`; `always`, `eventually`, `leads_to` and `enum_set` weighted ×16, `name` ×8; seed `623350097279782297` |
| Mutator | generations of 1,000; `feedback_ratio = 0.5`, `max_edits = 1`, `select_fraction = 0.05` |
| Checkers | `tlc` (1 worker, 4,096 MB, 300 s) and `generic` (16 processes, 4,096 MB, 300 s) |
| Known-defect quarantine | `signatures/known-defects.toml`: 69,642 candidates quarantined, led by `sequence-set` (37,288), `string-set` (16,701) and `integer-literal-outside-tlc-range` (14,002) |
| TLC | `tools/tla2tools.jar`, tlaplus/tlaplus `ee917f6` (`ee917f66ce5cd75fe18845f5fdd9aa0dbdf41e9c`, tla2tools 2026-12-06), `-fp 99` |
| tlx | `tools/tlx-1140ecb59284`, tlx 0.2.1, build `1140ecb59284`, x86-64. Command line `check -tlc -workers 1 -deadlock -config {config} {module}`, `errors = "exact"`; `fairness`, `apalache` and `properties` enabled, so folds and variants are generated |
| Apalache | not run; the corpus holds the Apalache `0.63.0` (`67b8ec69`) JAR only because `init` copies it |
| FuzzTLA | `fba71085`, used to triage, render and rerun the entries |
| Run | 2026-12-06 17:32 to 2026-12-09 07:43 (UTC), until `max_entries = 1000000`; interrupted at 2026-12-07 16:15 and resumed at 19:43. Worker time: TLC 26,349 min, tlx 23,401 min |

| Directory | Entries | Classified by the triager | `NEW` after triage |
|---|---:|---:|---:|
| `01parser-fail` | 49 | not read | — |
| `02tlc-crash` | 17,391 | 17,189 | 0 |
| `02tlc-fail` | 2,680 | 2,673 | 0 |
| `02gen-crash` | 17,454 | 0, and 2,685 `TIMEOUT` | 6 timeouts, not reduced |
| `02gen-fail` | 3,919 | 0 | 0 |
| `03aggregator-fail` | 1,715 | 12 | 0; 1 did not reproduce |
| `02gen-counterexample`, `02gen-pass` | 39, 34 | — | — |
| `02tlc-counterexample`, `02tlc-pass` | 629, 746 | — | — |
| `04quality-pass`, `04quality-fail` | 49,240, 927,550 | — | — |

The triager has no tlx signatures, so this triage classified tlx's results. The generic stage
now stores tlx's exit status and first error line for a failure, so the failures were grouped
without rerunning them. The 23,161 entries outside `04quality-*` split by outcome pair:

| TLC | tlx | Aggregator | Entries |
|---|---|---|---:|
| crash | crash | — | 13,399 |
| crash | fail | — | 3,919 |
| fail | crash | — | 2,680 |
| counterexample | fail | fail | 894 |
| pass | fail | fail | 807 |
| pass | crash | — | 746 |
| counterexample | crash | — | 629 |
| crash | counterexample, pass | — | 39, 34 |
| fail | counterexample, pass | fail | 8, 5 |
| counterexample | counterexample | fail | 1 |

A tlx crash is an exit status that TLC does not use for a verdict, here 255, a signal, a
timeout or a kill.

## 1. tlx

### 1.1. Deviations

The 1,715 aggregator deviations:

| Count | TLC | tlx | Cause | Example |
|---:|---|---|---|---|
| 1,496 | 700 pass, 796 counterexample | fail, exit 75, "ENABLED evaluated without a current state" | [`tlx-002`](../../findings/tlx/tlx-002.md); every entry has `ENABLED` in `Init` | `2b11436e` |
| 203 | 105 pass, 98 counterexample | fail, exit 150, "Unknown operator: `FALSE'" | [`tlx-001`](../../findings/tlx/tlx-001.md): `ENABLED [A]_FALSE` or `ENABLED <<A>>_FALSE` | `9c68c897` |
| 12 | fail, exit 75, function applied outside its domain | 4 pass, 8 counterexample | [`tlx-007`](../../findings/tlx/tlx-007.md); the triager labels them [function-application-outside-domain](../../conformance/function-application-outside-domain.md) | `6f19a343` |
| 1 | fail, exit 75, "In computing ENABLED, TLC expected a boolean expression" | pass | [`tlx-008`](../../findings/tlx/tlx-008.md); TLC cannot evaluate the outer `ENABLED` of `ENABLED ((ENABLED var0)')` | `e26cadb5` |
| 1 | pass | fail, exit 75, `IsFiniteSet` enumerates `Int` | [`tlx-009`](../../findings/tlx/tlx-009.md) | `51c1097f` |
| 1 | pass | fail, exit 75, `CASE` error under `IsFiniteSet` in `Init` | the operand is a `Variant` whose value is an undefined `CASE`; TLC defers it, tlx does not, as in [lazy-function-constructor](../../conformance/lazy-function-constructor.md). The shape of corpus100-tlx's `946800dd` | `018c8172` |
| 1 | counterexample, trace length 0 | counterexample | the stored TLC trace was empty; a rerun prints 20 states in both tools | `3f2c4420` |

### 1.2. tlx crashes where TLC completed

| Count | TLC | tlx | Cause |
|---:|---|---|---|
| 2,467 | fail, exit 75 | timeout | [`tlx-004`](../../findings/tlx/tlx-004.md): folds nested two or more deep in a definition around an operator that fails |
| 1,338 | 722 pass, 602 counterexample, 14 fail | 650 killed at 4,096 MB, 511 "out of memory", 164 exit 255 after a layout miss, 13 `SIGSEGV` | [`tlx-010`](../../findings/tlx/tlx-010.md) |
| 156 | 20 pass, 21 counterexample, 115 fail | timeout | [`tlx-003`](../../findings/tlx/tlx-003.md), with a Boolean `ApaFoldSet` as the operand of `ENABLED` |
| 77 | fail, exit 75 | exit 255, the same error | [`tlc-002`](../../findings/TLC/tlc-002.md) on TLC's side: TLC meets the `Head`, `Tail`, `%` or `^` error while fingerprinting and exits 75, otherwise 255; tlx exits 255 |
| 11 | 4 counterexample, 4 fail, 3 pass | exit 129, `SIGHUP` | the campaign was interrupted at 2026-12-07 16:12 to 16:15 |
| 6 | 1 pass, 2 counterexample, 3 fail | timeout | not reduced |

- **`tlx-004`.** All 2,467 entries nest `ApaFoldSet` or `ApaFoldSeqLeft` in lambdas, such as
  `6d1f50dd`, whose `Init` folds three deep around a `CHOOSE` without a witness. TLC's error is
  led by function application outside the domain (1,071), `CHOOSE` without a witness (808) and
  `CASE` without a matching arm (425).
- **`tlx-010`.** 1,306 of the 1,338 entries reach a state of 10,000 or more value nodes in TLC's
  run: generated actions such as `Append(var1 \o var1, ...)` double a sequence. The stored
  output of 164 entries is truncated after the layout miss, so their last message is not known;
  rerun under the 4,096 MB limit, `3969ece0` stopped "out of memory". The three `SIGSEGV`
  crashes that were inspected follow layouts of 1.6 to 3.1 million words. Under emulation the
  two that were rerun stopped on memory, so the crash was not reproduced.
- **`tlx-003`.** The 8 entries rerun with `-interp` finished at once with TLC's verdict.
  [Section 3](#3-recheck-with-tlx-ca9b3ae) shows that 53 of the 156 nest folds three or more
  deep around an operator that fails, and are `tlx-004`.

### 1.3. Results where TLC crashed

Of the 17,391 entries on which TLC crashed, tlx failed 3,919, crashed on 13,399 and decided 73:

| TLC crash | tlx |
|---|---|
| [`tlc-002`](../../findings/TLC/tlc-002.md), 16,956 | 13,098 exit 255 on the same error; 3,398 exit 75 on the same error, 3,360 of them in `SubSeq`; 309 `tlx-001`; 136 `tlx-002`; 15 timeouts |
| Heap or disk exhaustion, 197 | 177 out of memory or killed; 19 counterexample; 1 `SIGHUP` |
| [`tlc-performance-001`](../../findings/tlc-performance/tlc-performance-001.md), 90 | 41 timeouts; 26 pass, 19 counterexample; 4 exit 75 |
| `TIMEOUT`, 73 | 67 out of memory or killed; 4 pass, 1 counterexample, 1 `tlx-001` |
| [`tlc-021`](../../findings/TLC/tlc-021.md), 63 | exit 75 on an enumeration error |
| Worker exit at the interruption, 5 | 4 pass, 1 exit 75 |
| `tlc-003`, `tlc-performance-002` | 5, 2: exit 75 or `tlx-001` |

TLC gives no reference verdict for these, so they were not compared further. TLC reports
standard-module errors in `Head`, `Tail` and `SubSeq` with exit 255
([`tlc-002`](../../findings/TLC/tlc-002.md)). tlx copies the 255 for `Head` and `Tail` but
exits 75 for `SubSeq`, the status `tlc-002` expects of TLC. That is not a tlx defect.

### 1.4. New findings

Every reduction was run with the corpus's tlx binary and TLC JAR, as in [Method](#method).

- **`tlx-007`.** In `6f19a343`, `var0' = ENABLED ([t \in {Variant("Tag1", <<TRUE>>),
  Variant("Tag1", <<FALSE>>)} |-> var0][Variant("Tag1", <<TRUE, FALSE>>)])`. Under `ENABLED`,
  tlx substitutes the argument into the body: `ENABLED ([i \in {1} |-> i = 2][2])` is `TRUE`.
- **`tlx-008`.** `e26cadb5` has `Node5 == var0' = (ENABLED ((ENABLED var0)'))`. TLC fails on
  the outer `ENABLED`, so the reduction drops it: with `b' = TRUE`, `c' = (ENABLED b)'` is
  `TRUE` in TLC and `FALSE` in tlx.
- **`tlx-009`.** `51c1097f` reduces, by rewriting `Init` one subexpression at a time, to
  `{IsFiniteSet({[i \in Int |-> 1], [i \in Int |-> 2]})}`. The `CASE` that fails in its
  function body is not needed. Natively, tlx's native code evaluates it; the interpreter does
  not.
- **`tlx-010`.** `036e8320` passes in TLC in 1.4 s with 200 MB, and in tlx `-interp` in 1.3 s
  with 100 MB. tlx's compiled tier grows to 3.5 GB and stalls at 2,476 of 4,983 states. The
  reduction doubles, extends or halves one sequence per step.

## 2. TLC

| Count | Directory | Cause | Document |
|---:|---|---|---|
| 16,956 | `02tlc-crash` | a standard-module error that exits 255, led by `Head` and `Tail` of `<<>>` and `SubSeq` out of range | [`tlc-002`](../../findings/TLC/tlc-002.md) |
| 189 | `02tlc-crash` | "OutOfMemoryError: Java heap space" at 4,096 MB, on doubled sequences | — |
| 8 | `02tlc-crash` | "No space left on device" while TLC writes its state queue, at different times, after about 5 min each | — |
| 5 | `02tlc-crash` | worker exited at 2026-12-07 16:15, the interruption | — |
| 90, 2 | `02tlc-crash` | a Java stack overflow in fold evaluation | [`tlc-performance-001`](../../findings/tlc-performance/tlc-performance-001.md), [`tlc-performance-002`](../../findings/tlc-performance/tlc-performance-002.md) |
| 73 | `02tlc-crash` | timeout after 300 s | — |
| 63, 5 | `02tlc-crash` | as triaged | [`tlc-021`](../../findings/TLC/tlc-021.md), [`tlc-003`](../../findings/TLC/tlc-003.md) |
| 2,673 | `02tlc-fail` | existing documents, led by [function-application-outside-domain](../../conformance/function-application-outside-domain.md) (1,114), [choose-without-witness](../../conformance/choose-without-witness.md) (846) and [case-without-matching-arm](../../conformance/case-without-matching-arm.md) (476) | — |
| 7 | `02tlc-fail` | "This was a Java StackOverflowError", exit 75, on folds nested up to seven deep in `Init` | — |

- **Stack overflows in `02tlc-fail`.** Rerun with `-Xss64m`, `095af934` and `12e75d38` report an
  ordinary evaluation error with exit 75, so the overflow is the stack depth of nested folds, as
  in [`tlc-performance-001`](../../findings/tlc-performance/tlc-performance-001.md); the exit
  status is the same. tlx timed out on 6 of them and was killed on 1 (`tlx-004`).
- **Resource exhaustion.** The 197 heap and disk failures are specifications whose values grow
  exponentially along the graph; tlx ran out of memory on 177 of them too and found a
  counterexample in 19.

`tlc-002` is 73% of the entries outside `04quality-*`. It shows only at run time, so no
known-defect signature quarantines it. The 49 SANY rejections were not read.

## 3. Recheck with tlx `ca9b3ae`

tlx has no release after 0.2.1, but its `main` branch had 17 commits after `1140ecb59284` on
2026-12-09, several of them fixes for these findings. `main` now pins the head, `ca9b3ae`
(tlaplus-x/tlx `ca9b3aebfb29bb6699545a559f4ea6a6bf24edc5`), in `TLX_REV` and in
`generic/tlx.toml`. Every commit from `1140ecb59284` to `ca9b3ae` was built natively on aarch64
and run on the reproduction of each finding; every variant row was run with `1140ecb59284`,
`ca9b3ae` and `ca9b3ae -interp`, and with TLC `ee917f6`.

| Finding | With `ca9b3ae` | Fixed by | corpus101-tlx entries rerun with `ca9b3ae` |
|---|---|---|---|
| [`tlx-001`](../../findings/tlx/tlx-001.md) | fixed, closed | `9066830` | all 203 that TLC completed agree |
| [`tlx-002`](../../findings/tlx/tlx-002.md) | fixed, closed | `9c73c93` | 1,495 of 1,496 agree; `f08bba73` then meets `tlx-010` |
| [`tlx-003`](../../findings/tlx/tlx-003.md) | fixed, closed | `e36a51e` | 103 of 156 agree; the other 53 are `tlx-004` |
| [`tlx-004`](../../findings/tlx/tlx-004.md) | partly fixed, open | `b93b7b9` | 5 of a sample of 36 agree |
| [`tlx-005`](../../findings/tlx/tlx-005.md) | fixed, closed | `ca9b3ae` | — |
| [`tlx-006`](../../findings/tlx/tlx-006.md) | fixed, closed | `1bb4a16` | — |
| [`tlx-007`](../../findings/tlx/tlx-007.md) | reproduces | — | none of the 12 |
| [`tlx-008`](../../findings/tlx/tlx-008.md) | fixed, closed | `9c73c93` | `e26cadb5` agrees |
| [`tlx-009`](../../findings/tlx/tlx-009.md) | reproduces | — | `51c1097f` does not |
| [`tlx-010`](../../findings/tlx/tlx-010.md) | reproduces | — | 12 of a sample of 41 agree, 9 with `1140ecb59284` |

The parent of each fixing commit fails the reproduction. "Agree" means TLC's exit status within
120 s, or 60 s for the `tlx-004` sample, under the 4,096 MB limit.

- **`tlx-003` and `tlx-004`.** The 53 `tlx-003` entries that still time out are evaluation errors
  in TLC, and each nests folds three or more deep; the 103 that agree mostly nest one deep. They
  are `tlx-004`, which section 1.2 counted under `tlx-003` because `ENABLED` precedes the folds.
  `b93b7b9` reports the error of `tlx-004`'s reproduction at once, but not when the folds are
  evaluated in the body of an applied function constructor, such as a `Variant` value.
  Reducing `0e669244` led to a small module whose time grows from 0.1 s to over 120 s
  with the folded set and sequence, with both builds; TLC reports the error in 0.3 s.
- **`tlx-009`.** Natively, tlx's compiled code evaluates the `IsFiniteSet`, and only its
  interpreter enumerates `Int`. The finding is revised accordingly.
- **`tlx-010`.** Natively, where tlx's C build loads, the compiled tier needs 2.1 GB on the
  reduction at `n < 14`, against TLC's 343 MB, and fails at `n < 16`, where TLC passes with 1 GB.
  The `SIGSEGV` also reproduces natively: on 4 of the 13 entries with both builds, and on 2 more
  with `1140ecb59284` only. For `bd114e51`, the native code of an action reserves a stack frame
  of about 512 MiB for a layout of 3,145,732 words.

## Follow-ups

- **tlx signatures for the triager.** tlx's stored detail identifies `tlx-002` ("ENABLED evaluated
  without a current state") and `tlx-010` ("out of memory", a kill at the limit). With
  `tlx-001`, `tlx-003` and `tlx-004`, signatures would classify 5,660 of the 5,756 tlx crashes and
  failures where TLC completed.
- **Keep the end of tlx's output.** The stored output of a crash is truncated from the end, so 164
  `tlx-010` entries lost their last message. Keeping the head and the tail would show it.
- **Report the open findings upstream.** `tlx-004` with `FoldInFunction.tla`, `tlx-007`,
  `tlx-009` and `tlx-010`, with the stack overflow of `bd114e51`, are open on `ca9b3ae`.
- **Rerun the campaign with `ca9b3ae`.** The fixes remove at least 1,802 of the deviations and
  crashes where TLC completed: 203 `tlx-001`, 1,495 `tlx-002`, 103 `tlx-003` and 1 `tlx-008`,
  and some `tlx-004`. A new campaign would show what they hid.

## Method

- **Triage.** `script/triager.py` classified the TLC crashes, the TLC failures and the aggregator
  entries. The rest were grouped by script: tlx's crashes by exit status, timeout or signal and
  the first `Error:` line of the stored output, its failures by the stored exit status and
  detail. The TLC crashes the triager left `NEW` were grouped by the first line of TLC's
  output.
- **Rendering.** All 9,762 entries outside `04quality-*` where at least one checker did not
  crash were decoded and rendered in one JVM with FuzzTLA `fba71085`, as `FuzzInput.tla` with
  `Apalache` and `Variants` in `EXTENDS`, FuzzTLA's `Apalache.tla` and `Variants.tla`, and
  `FuzzInput.cfg`, as the generic stage writes them. Fold nesting was measured as the depth of
  `LET` definitions in a top-level definition.
- **tlx reruns.** This host is aarch64 Linux and the corpus's tlx is an x86-64 executable. It ran
  through `qemu-x86_64` 8.2.2 with the amd64 `libc6` and `libgcc-s1` of Ubuntu 24.04 and a
  preloaded library that replaces `pthread_getattr_np` for the main thread. The command line was
  the campaign's, with `-interp` where stated. Rerun: all 514 failures with exit 150, the 16
  aggregator deviations other than `tlx-001` and `tlx-002`, 8 `tlx-003` timeouts and 4 `tlx-010`
  entries. Memory limits were set with `systemd-run --user --scope -p MemoryMax=4096M`, as the
  generic stage does. Times under emulation are slower than the campaign's and only compare rows.
  For [section 3](#3-recheck-with-tlx-ca9b3ae), tlx `1140ecb59284`, `ca9b3ae` and every commit
  between them were built natively on aarch64 with `cargo build --release --locked`, as
  `make tlx-build` does, and run without emulation.
- **TLC reruns.** With the corpus's `tla2tools.jar` on OpenJDK 25.0.5.1, `-workers 1 -deadlock
  -fp 99` and the campaign's seed, on the 16 aggregator deviations, the specimens and every
  reduction.
- **Reduction.** By hand, and for `51c1097f` and `018c8172` by a script that applies one rewrite
  of `Init` at a time and keeps it while TLC passes and tlx fails; every row of every finding was
  run on both tools.
