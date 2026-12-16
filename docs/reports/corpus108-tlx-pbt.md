# corpus108-tlx: a pbt campaign of TLC against tlx 0.3.0

This report records what corpus108-tlx found. It is the third campaign with tlx, run as the
generic checker ([ADR 0033](../decisions/0033-generic-checker.md)) in its TLC-compatible mode
(`tlx check -tlc`), and the first with tlx 0.3.0, which fixes every finding of
[corpus100-tlx](corpus100-tlx-pbt.md) and [corpus101-tlx](corpus101-tlx-gbt.md). It is a `pbt`
campaign of 500,000 `module` entries against TLC `308bdb6`. The report covers:
1. tlx's disagreements with TLC, its failures and its timeouts;
2. TLC's failures, and whether any of them is new.

As in the earlier tlx campaigns, a deviation that tlx could avoid is a tlx finding, and one that
comes from TLC's side is a TLC finding. Every tlx result below was also checked with tlx 0.3.1
(`6a309fe`, 2026-12-15), the latest release.

"Known" means recorded in [`findings/`](../../findings/) or
[`conformance/`](../../conformance/) at FuzzTLA `79b72755`, or in an earlier triage report.

## Summary

- **Seven new tlx findings**, each reduced, checked against TLC, and still present in tlx 0.3.1:
  - [`tlx-011`](../../findings/tlx/tlx-011.md), 53 deviations and 114 hidden ones: TLC rejects a
    property that reduces to a constant `FALSE` through an operator, a `LET` operator or an `\A`
    over a domain that evaluates without a state; tlx checks it.
  - [`tlx-012`](../../findings/tlx/tlx-012.md), 1 deviation and 3,656 entries where TLC crashed:
    tlx evaluates constant subformulas of a temporal property before the search and exits 150, the
    parse-error status, on their errors.
  - [`tlx-013`](../../findings/tlx/tlx-013.md), 1 deviation: for `x \in {1} \union (Int \ {0})`,
    tlx reports an invariant violation at `x = 1` where TLC stops because it cannot enumerate the
    union.
  - [`tlx-014`](../../findings/tlx/tlx-014.md), 8 deviations, 1 more not reduced: tlx and TLC defer
    the value of a variant in different contexts.
  - [`tlx-015`](../../findings/tlx/tlx-015.md), up to 116 timeouts: the compiled tier's lowering
    time multiplies with the nesting of recursive definitions in an `ApaFoldSet` operator.
  - [`tlx-016`](../../findings/tlx/tlx-016.md), 288 timeouts: tlx evaluates constant bounds and
    subexpressions of the next-state action before the search, where TLC never needs them.
  - [`tlx-017`](../../findings/tlx/tlx-017.md), 24 entries: tlx evaluates the action of
    `[](WF_v(A))` before a state's invariants and reports `A`'s error instead of TLC's violation.
- **Two new TLC findings**, from aggregator deviations:
  - [`tlc-027`](../../findings/TLC/tlc-027.md), 9 deviations: a `LET` definition named `step` in
    the recursion library's `TransitiveClosure`, instantiated next to `VARIABLE step`, makes TLC's
    level bound treat a constant invariant as state-level.
  - [`tlc-028`](../../findings/TLC/tlc-028.md), 3 deviations: a label in a property stops TLC's
    decomposition, so TLC checks a constant `FALSE` conjunct that it otherwise rejects.
- **Known.** [`tlc-026`](../../findings/TLC/tlc-026.md) accounts for 6,027 entries where TLC
  exits 75 and tlx 255 on an evaluation error in a temporal property;
  [`tlc-008`](../../findings/TLC/tlc-008.md) for 18 more. TLC's crashes are `tlc-010` (5,774),
  `tlc-009` (3,679), `tlc-002` (1,324), the documented temporal-formula limits (458) and small
  groups.
- **Agreement.** 481,974 of the 482,057 aggregated entries agreed. The aggregator counts two
  failures as agreement whatever their codes; 327 such pairs differ, 114 of them `tlx-011`.

## Setup

| Item | Value |
|---|---|
| Technique, kind | `pbt`, `module`; `ignore = ["unbound", "exotic"]`; `always`, `eventually`, `leads_to` and `enum_set` weighted ×16, `name` ×8; the `recursion` library as custom operators, `link = "diff"` |
| Generator | `max_steps = 5`, `max_variables = 3`, `integer_literals = "boundary"`, `max_collection_size = 8`, seed `4556395186985475356`; generations of 1,000 with `feedback_ratio = 0.5` |
| Checkers | `tlc` (1 worker, 8,192 MB, 300 s) and `generic` (16 concurrent invocations, 8,192 MB enforced by a cgroup scope, 300 s) |
| Known-defect quarantine | `signatures/known-defects.toml`; 46,011 candidates matched 12 signatures, led by `sequence-set` (22,207), `tlc-eventually-action` (5,120) and `integer-literal-outside-tlc-range` (5,053); 1,066 kept in `00-known-defects` |
| TLC | `tools/tla2tools.jar`, tlaplus/tlaplus `308bdb6` (`308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11), `-fp 117` |
| tlx | `tools/tlx`, tlx 0.3.0 (tlaplus-x/tlx `e5efd8880ed34d0f505bab0da7d4a5d16b7166c3`), x86-64. Command line `check -tlc -workers 1 -deadlock -config {config} {module}`, `errors = "exact"`; `fairness`, `apalache` and `properties` enabled |
| Apalache | not run; the corpus holds the Apalache `0.63.0` (`67b8ec69`) JAR only because `init` copies it |
| FuzzTLA | a build of 2026-12-13 whose sources equal `79b72755`, which was used to triage, render and rerun the entries |
| Run | 2026-12-15 10:50 to 2026-12-16 09:40 (UTC), until `max_entries = 500000`; TLC took 6 d 1 h of worker time, tlx 3 d 7 h |

| Directory | Entries | Classified by the triager | `NEW` after triage |
|---|---:|---:|---:|
| `01parser-fail` | 53 | not read | — |
| `02tlc-crash` | 11,414 | 10,952 | 0 |
| `02tlc-fail` | 6,381 | 6,355 | 0 |
| `02gen-crash` | 12,788 | 0, and 424 `TIMEOUT` | 0 |
| `02gen-fail` | 4,860 | 0 | 0 |
| `03aggregator-fail` | 83 | 58 | 0; 3 agree on a rerun |
| `02gen-counterexample`, `02gen-pass` | 124, 118 | — | — |
| `02tlc-counterexample`, `02tlc-pass` | 65, 30 | — | — |
| `04quality-pass`, `04quality-fail` | 11,505, 470,469 | — | — |

The triager has no tlx signatures, so this triage classified tlx's results. The 500,000 entries
split by outcome pair; a tlx crash is an exit status that TLC does not use for a verdict, here
255, or a timeout.

| TLC | tlx | Aggregator | Entries |
|---|---|---|---:|
| fail (75) | fail (75) | pass | 184,678 |
| counterexample | counterexample | pass | 133,506 |
| pass | pass | pass | 109,358 |
| fail (150) | fail (150) | pass | 54,105 |
| fail | crash | — | 6,381 |
| crash | crash | — | 6,312 |
| crash | fail | — | 4,860 |
| fail (75), fail (150) | fail (150), fail (75) | pass | 205, 122 |
| crash | counterexample, pass | — | 124, 118 |
| counterexample, pass | crash | — | 65, 30 |
| fail | counterexample, pass | fail | 56, 6 |
| counterexample, pass | fail | fail | 16, 5 |
| parse failure | — | — | 53 |

## 1. tlx

### 1.1. Deviations

All 83 aggregator deviations reproduce with tlx 0.3.0 and 0.3.1:

| Count | TLC | tlx | Cause | Example |
|---:|---|---|---|---|
| 51 | fail, exit 151, "trivially false because FALSE is false" | 49 violation, 2 pass | [`tlx-011`](../../findings/tlx/tlx-011.md): 31 through an operator, 20 through an `\A` | `00318b01` |
| 2 | fail, exit 77, tautology | 1 violation, 1 pass | `tlx-011`: the `\A` domain evaluates to `{}` | `e6b81fcb` |
| 9 | invariant violated by the initial state | fail, exit 150, "invariant of Inv is equal to FALSE" | [`tlc-027`](../../findings/TLC/tlc-027.md) on TLC's side | `01fe8bde` |
| 8 | 3 pass, 3 invariant violation, 2 property violation | fail, exit 75, undefined variant value | [`tlx-014`](../../findings/tlx/tlx-014.md) | `b871987a` |
| 4 | fail, exit 151, "identifier step is either undefined" | 2 pass, 2 violation | [`tlc-015`](../../findings/TLC/tlc-015.md): a state variable under `*` in an operator argument of a recursive operator | `f404b8d9` |
| 3 | 2 invariant violation, 1 pass | fail, exit 151, "trivially false" | [`tlc-028`](../../findings/TLC/tlc-028.md) on TLC's side: `lbl :: (LET ... IN FALSE)` | `fceeb405` |
| 3 | fail, exit 75, "TLC threw an unexpected exception" | invariant violation by the initial state | [`tlc-010`](../../findings/TLC/tlc-010.md): TLC checks a labelled `[]P` by its tableau and an error in `Next` escapes | `1187977d` |
| 1 | fail, exit 75, `Int \ S` is not enumerable | invariant violation | [`tlx-013`](../../findings/tlx/tlx-013.md) | `8662d8e2` |
| 1 | pass, no initial state | fail, exit 150, `CASE` error in `Prop` | [`tlx-012`](../../findings/tlx/tlx-012.md) | `73ae35e7` |
| 1 | fail, exit 75, `EXCEPT` index outside the domain | pass | the opposite direction of `tlx-014`; not reduced | `e7f7c6e6` |

The triager labels most of them by TLC's message: the 53 `tlx-011` entries as
[constant-property-tlc-rejects](../../conformance/constant-property-tlc-rejects.md), and the
`tlc-010` entries by their inner `CHOOSE` or function error.

- **`tlx-014`.** Redefining `Variant(t, v)` as `IF v = v THEN [x \in {t} |-> v] ELSE [x \in {t}
  |-> v]`, which forces `v`, makes TLC fail with tlx's error on all 8 entries.
- **`tlc-027`.** All 9 invariants are constant expressions over `TransitiveClosure`, whose `LET
  step` shares its name with the generated `VARIABLE step`. tlx's exit 150 and TLC's 151 for a
  constant `FALSE` invariant are the same failure code in FuzzTLA.

### 1.2. tlx crashes where TLC completed

| Count | TLC | tlx | Cause |
|---:|---|---|---|
| 6,027 | fail, exit 75 | exit 255, the same error, in `Prop` (4,964), without a position (1,044), in an operator, the fairness condition or `Next` (19) | [`tlc-026`](../../findings/TLC/tlc-026.md) on TLC's side |
| 288 | 258 fail, 21 counterexample, 9 pass | timeout before "Starting..." | [`tlx-016`](../../findings/tlx/tlx-016.md) |
| 116 | 96 fail, 16 counterexample, 4 pass | timeout while compiling or searching | [`tlx-015`](../../findings/tlx/tlx-015.md), partly not reduced |
| 24 | invariant violation, 18 in the initial state | exit 255, an error in `A` of `[](WF_e(A))` | [`tlx-017`](../../findings/tlx/tlx-017.md) |
| 18 | 15 pass, 3 property violation | exit 255, an error under `<>` or `~>` | [`tlc-008`](../../findings/TLC/tlc-008.md) on TLC's side |
| 3 | pass, counterexample | exit 255 | agree on a rerun |

- **`tlc-026`.** On a seeded sample of 80, rerun without the invariants, TLC exits 255 on 50 and
  75 on 30; the 30 print "The error occurred when TLC was evaluating the nested expressions" or
  "TLC was unable to fingerprint", the replay of `tlc-026`. tlx 0.3.1 exits 255 on all 80.
  corpus100-tlx had 1,068 such entries; the fixes in tlx 0.3.0, such as that of
  [`tlx-005`](../../findings/tlx/tlx-005.md), let many more entries reach the property.
- **Timeouts.** tlx 0.3.0 timed out after 300 s on 404 entries; TLC finished 311 of them in under
  2 s. With tlx 0.3.1 and a 30 s limit, 379 still time out: 285 of the 288 that stop before
  "Starting..." and 94 of the other 116. The early ones also time out under `-interp`, and 11 of a
  sample of 12 finish when `Next` is replaced by `UNCHANGED`. A sample of 12 of the late ones
  finishes at once under `-interp`. Of the 404, 403 apply `ApaFoldSet` or `ApaFoldSeqLeft`.
- **`tlx-017`.** The other 21 of the 45 tlx exits 255 where TLC passed or reported a violation are
  the 18 `tlc-008` entries and the 3 that agree on a rerun.

### 1.3. Differences hidden by agreeing failures

The aggregator compares verdicts, so a pair of failures agrees whatever its codes. Of the 327
pairs with different codes:

| Count | TLC | tlx | Cause |
|---:|---|---|---|
| 174 | exit 255, "TLC can't handle a number this big" | exit 150, constant `FALSE` invariant or property | order of two start-up errors: TLC rejects an out-of-range literal anywhere in the module before it reads the configuration, tlx checks the constant first; not filed |
| 114 | exit 151, "trivially false" | exit 75, an evaluation error | [`tlx-011`](../../findings/tlx/tlx-011.md): 30 operator, 84 quantifier |
| 13 | exit 255, out-of-range literal | exit 150, another error | the same start-up order |
| 8 | exit 151, "identifier ... is either undefined" | exit 75, an evaluation error | [`tlc-015`](../../findings/TLC/tlc-015.md) |
| 7 | exit 75, function applied outside its domain | exit 150, constant `FALSE` invariant or property | TLC evaluates the error before the constant check; not reduced |
| 11 | exit 75 | exit 150 | mixed pairs of start-up and evaluation errors, partly `tlx-012`; not reduced |

### 1.4. Results where TLC crashed

TLC gives no reference verdict for these, so they were not compared further:

| TLC crash | tlx |
|---|---|
| [`tlc-009`](../../findings/TLC/tlc-009.md), 3,679 | 3,586 exit 150 ([`tlx-012`](../../findings/tlx/tlx-012.md)), 66 exit 75, 17 exit 255, 8 decide, 2 time out |
| [`tlc-010`](../../findings/TLC/tlc-010.md), 5,774 | 4,994 exit 255, 759 exit 75, 1 exit 150, 7 decide, 12 time out, 1 panics (below) |
| [`tlc-002`](../../findings/TLC/tlc-002.md), 1,324 | 1,176 exit 255, 144 exit 75, 2 pass, 2 time out |
| temporal-formula limits, 458 | 209 exit 75, 70 exit 150, 98 exit 255, 79 decide, 2 time out |
| [`tlc-performance-001`](../../findings/tlc-performance/tlc-performance-001.md), 140 | 76 pass, 57 counterexample, 5 exit 75, 2 time out |
| other, 39 | `tlc-019`, `tlc-003`, `tlc-performance-002`, `tlc-012`, `tlc-018`, host disk and heap exhaustion |

- **A tlx panic, fixed in 0.3.1.** On `34f08cf4`, tlx 0.3.0 exits 101 with "tlx: internal error:
  cannot compare values <<1>> and [x \in Int |-> ...]" (`crates/tlx-value/src/value.rs:776`), also
  when built natively. tlx 0.3.1 exits 255 on an undefined `CHOOSE` instead, the error behind TLC's
  `tlc-010` crash. Not filed.

## 2. TLC

| Count | Directory | Cause | Document |
|---:|---|---|---|
| 5,774, 3,679, 1,324 | `02tlc-crash` | as triaged | [`tlc-010`](../../findings/TLC/tlc-010.md), [`tlc-009`](../../findings/TLC/tlc-009.md), [`tlc-002`](../../findings/TLC/tlc-002.md) |
| 458 | `02tlc-crash` | "must be of forms" (387) or "cannot handle the temporal formula" (71) | [tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md) |
| 140, 15, 13, 4, 2, 1 | `02tlc-crash` | as triaged | `tlc-performance-001`, `tlc-003`, `tlc-019`, `tlc-performance-002`, `tlc-012`, `tlc-018` |
| 3 | `02tlc-crash` | "No space left on device" while TLC writes its state queue, after 139 to 239 s | — |
| 1 | `02tlc-crash` | "OutOfMemoryError: Java heap space" | — |
| 6,355 | `02tlc-fail` | existing documents, led by [function-application-outside-domain](../../conformance/function-application-outside-domain.md) (2,943), [choose-without-witness](../../conformance/choose-without-witness.md) (1,356) and [case-without-matching-arm](../../conformance/case-without-matching-arm.md) (1,206) | — |
| 13 | `02tlc-fail` | "identifier ... is either undefined", exit 151, under `ENABLED` of a primed expression; tlx exits 255 with "identifier ...' is either undefined" | the shape of [`tlc-012`](../../findings/TLC/tlc-012.md), as in corpus100-tlx |
| 7 | `02tlc-fail` | "This was a Java StackOverflowError", exit 75, on nested folds | the stack depth of [`tlc-performance-001`](../../findings/tlc-performance/tlc-performance-001.md), as in corpus101-tlx |
| 6 | `02tlc-fail` | "Attempted to construct a set with too many elements", exit 75; tlx builds the set and times out | TLC's enumeration limit |
| 9, 3 | `03aggregator-fail` | a constant invariant treated as state-level; a label in a property | [`tlc-027`](../../findings/TLC/tlc-027.md), [`tlc-028`](../../findings/TLC/tlc-028.md) |

The triager left the 462 temporal-formula, disk and heap crashes and the 26 failures above `NEW`;
none is a new TLC defect. The 53 SANY rejections were not read.

## Follow-ups

- **Report the new tlx findings upstream**, with the reproductions of `tlx-011` to `tlx-017`.
- **Report `tlc-027` and `tlc-028` to TLC.** Both are small: `getLevelBound` tests a name where it
  should test a declaration, and `processConfigProps` lacks a `LabelNode` case.
- **Compare failure codes in the aggregator.** 327 pairs of failures with different codes passed;
  comparing the FuzzTLA failure code, or its class, would have surfaced `tlx-011` 114 more times.
- **tlx signatures for the triager.** tlx's stored output identifies `tlc-026` (exit 255 with
  "Implied-temporal checking"), `tlx-016` (a timeout before "Starting...") and `tlx-012` (exit 150
  on an evaluation error), which together cover 9,971 of the tlx crashes and failures.
- **Reduce the rest of the late timeouts** of `tlx-015`, which may hold more than one cause.

## Method

- **Triage.** `script/triager.py` at `79b72755` classified the TLC crashes, the TLC failures and
  the aggregator entries. The rest were grouped by script: tlx's crashes by exit status, timeout
  and first `Error:` line of the stored output, its failures by the stored exit status and detail,
  and the agreeing entries of `04quality-*` by their pair of failure codes. A tlx error was placed
  in a definition by its line in the rendered module.
- **Rendering.** The 6,718 entries outside `04quality-*` where at least one checker did not crash,
  the 83 aggregator entries and the 327 pairs of differing failures were decoded and rendered in one
  JVM per shard with FuzzTLA `79b72755`, as `FuzzInput.tla` and `FuzzInput.cfg` with FuzzTLA's
  `Apalache.tla` and `Variants.tla` and the recursion library's modules, as the generic stage
  writes them.
- **tlx reruns.** tlx 0.3.0 (`e5efd88`, the campaign's revision) and 0.3.1 (`6a309fe`) were built
  natively on aarch64 with `make tlx-build`, which runs `cargo build --release --locked`, and run
  with the campaign's command line. Rerun: all 83 aggregator entries, the 45 exits 255 where TLC
  passed or reported a violation, and all 404 timeouts (with 0.3.1, 30 s), plus the samples named
  above.
- **TLC reruns.** With the corpus's `tla2tools.jar` on OpenJDK 25.0.5.1, `-workers 1 -deadlock
  -fp 117` and the campaign's seed, on the same entries and every reduction. This TLC snapshot
  needs the JavaMail API and Gson on the class path; FuzzTLA's JAR provides Gson. The commands in
  the findings omit them.
- **Reduction.** By hand, and for `tlx-014` by wrapping subexpressions in `Print` to see which ones
  each tool evaluates. TLC's behaviour was traced in its sources at `308bdb6`. Every row of every
  finding was run on TLC and on both tlx builds.
