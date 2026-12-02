# corpus95-manyan: a pbt campaign of TLC against Manyan v0.19.1

This report records what corpus95-manyan found. corpus95-manyan is a `pbt` campaign of
10^6 `module` entries that runs TLC `40a7882` against Manyan `v0.19.1` as the generic
checker ([ADR 0033](../decisions/0033-generic-checker.md)). It repeats
[corpus94-manyan](corpus94-manyan-pbt.md) with another seed, four times as many entries and
the generic checker's 2,048 MB memory limit. Manyan `v0.20.3`, released while the campaign
ran, fixes `manyan-015` to `manyan-019`; every Manyan result was therefore checked on both
versions. The report covers both tools:
1. Manyan's disagreements with TLC, new and known;
2. TLC's failures, and whether any of them is new.

"Known" means recorded in [`findings/`](../../findings/) or
[`conformance/`](../../conformance/) at FuzzTLA `669da5c0`, or in an earlier triage report.

## Summary

- **Manyan, new.** Two defects, filed with this report. Both reproduce on Manyan `v0.20.3`
  (`11aa630`, the head of `main` on 2026-12-02).
  - [`manyan-020`](../../findings/manyan/manyan-020.md), 12 entries: Manyan cannot evaluate
    `[D -> {}]` when `D` is infinite, as in `x' \in [STRING -> {}] \union {f}`; TLC evaluates
    it as the empty set. TLC passed 7 of these entries and reported a counterexample on 5.
  - [`manyan-021`](../../findings/manyan/manyan-021.md), 1 entry: in `<>[][A]_v`, Manyan
    evaluates `v` on steps where `A` holds, and reports an error of `v` on a property that
    holds.
- **Manyan, known.** 130 entries on which TLC passed or found a counterexample and Manyan
  reported a property's evaluation error are the mechanism of
  [`manyan-017`](../../findings/manyan/manyan-017.md): Manyan evaluated tableau literals that
  TLC's tableau never reaches. All 130 fail on Manyan `8b29a2a` and pass on `v0.20.3`. 30 more
  entries are [`manyan-019`](../../findings/manyan/manyan-019.md) and corpus94's unreduced
  exit-status class, fixed in `v0.20.3`; 5 such entries still exit 255 there.
- **No verdict disagreement is a soundness defect.** Every entry on which the tools reached
  different verdicts is explained by `manyan-020`, a documented TLC limit, a difference in
  check order, or one of the classes that corpus94 did not file (§1.3).
- **Manyan reproduces TLC's diagnostics.** On 41,789 entries both tools crashed, and on
  39,805 of them they printed the same error. On the 4,370 entries where TLC cannot handle a
  temporal equivalence and Manyan completed or failed, TLC's verdict on the expanded property
  has Manyan's exit status on 4,302.
- **TLC.** No new TLC defect. 25,165 crashes reject a temporal formula of a documented shape
  ([tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md)); the
  others are the known `tlc-010` (12,888), `tlc-009` (7,425), `tlc-002` (3,693), and smaller
  groups of known findings, timeouts and exhausted heaps on large values.

## Setup

| Item | Value |
|---|---|
| Technique, kind | `pbt`, `module`; `ignore = ["unbound", "exotic"]`; `always`, `eventually`, `leads_to` and `enum_set` weighted ×16, `name` ×8 |
| Generator | as corpus94-manyan: `max_steps = 5`, `max_variables = 3`, `integer_literals = "boundary"`, `max_collection_size = 8` |
| Checkers | `tlc` (1 worker, 2,048 MB) and `generic` (2,048 MB, enforced by a cgroup scope); no `apalache`, no `tlcn`; timeouts 300 s for both |
| Known-defect quarantine | none (`known_defects = []`) |
| TLC | `tools/tla2tools.jar`, tlaplus/tlaplus `40a7882` (`40a7882d69f4d99c29b431d53345417a17812625`, tla2tools 2026-11-28) |
| Manyan | `tools/manyan-5a9b46a24045`, soasme/manyan `5a9b46a24045f397216034a3a4fb24a0e73a46d0` (`v0.19.1`, 2026-11-29), an x86-64 build; arguments `-workers 1 -deadlock -config {config} {module}`, 2 concurrent invocations |
| Apalache | not run; the corpus holds the Apalache `0.63.0` (`67b8ec69`) JAR only because `init` copies it |
| FuzzTLA | `669da5c0`, used to render and match the entries. Its generator and libraries equal those of `eac7b85c`, which generated corpus94-manyan |
| Run | 2026-12-01 11:33 to 2026-12-02 08:58 (CET), until `max_entries = 1000000` |

| Directory | Entries | Classified by the triager | `NEW` after triage |
|---|---:|---:|---:|
| `01parser-fail` | 248 | not read | — |
| `02tlc-crash` | 49,288 | 24,076 | 25,212 |
| `02tlc-fail` | 40 | 38 | 2 |
| `02gen-crash` | 41,972 | 384 | 41,588 |
| `02gen-fail` | 5,747 | 0 | 5,747 |
| `03aggregator-fail` | 124 | 84 | 40 |
| `02gen-counterexample`, `02gen-pass` | 1,086, 666 | — | — |
| `02tlc-counterexample`, `02tlc-pass` | 9, 134 | — | — |

An entry appears in a `02tlc-*` and a `02gen-*` directory when one tool crashed. The other
entries are 950,157 quality-gate results and 1,428 agreeing entries in `03aggregator-pass`.
The 49,595 failing entries split by outcome pair:

| TLC | Manyan | Entries |
|---|---|---:|
| crash | crash | 41,789 |
| crash | fail | 5,747 |
| crash | counterexample | 1,086 |
| crash | pass | 666 |
| pass | crash | 134 |
| fail | crash | 40 |
| counterexample | crash | 9 |
| both completed, different verdicts (`03aggregator-fail`) | | 124 |

The generic stage records a failure's exit status but not Manyan's output, and the TLC stage
records no output for a failure. Every entry outside the crash/crash pair was therefore
rendered and rerun on both tools, see [Method](#method).

## 1. Manyan

### 1.1. New findings

| Finding | Entries | TLC on these entries | Manyan `v0.19.1` and `v0.20.3` |
|---|---:|---|---|
| [`manyan-020`](../../findings/manyan/manyan-020.md) | 12 | 7 pass, 5 counterexample | exit 75, "Attempted to enumerate" |
| [`manyan-021`](../../findings/manyan/manyan-021.md) | 1 | counterexample, once the equivalence is expanded | exit 255, evaluation error in the subscript |

- **`manyan-020`.** Eleven entries write `[STRING -> (S \ S)] \union {f1, f2, f3}` with a
  finite `S`, `3683808f` writes `[Int -> {e \in {} : P}]`. With a finite domain both tools
  agree; with a non-empty range both fail.
- **`manyan-021`.** In `5c170b0d` the property is `var0 <=> <>[][step <= step]_(e)` with a
  failing `e`. TLC cannot handle the equivalence; the expanded property shows the defect, and
  the reduction is `<>[][x >= 0]_(Head(<<>>))`.

### 1.2. Known findings

The 183 entries on which Manyan crashed and TLC did not:

| Count | Cause | `v0.20.3` | Example |
|---:|---|---|---|
| 130 | Manyan evaluates a tableau literal that TLC's tableau never reaches, the mechanism of [`manyan-017`](../../findings/manyan/manyan-017.md). TLC passes 128 and finds a counterexample in 2; without the `PROPERTY`, Manyan agrees | fixed | `0b44d837` |
| 17 | [`manyan-019`](../../findings/manyan/manyan-019.md): "unable to fingerprint", exit 255 instead of 75 | fixed | `e0f99af1` is a residual, below |
| 13 | The same error in `Next`; Manyan exits 255 instead of 75 only when the configuration checks the `PROPERTY`. corpus94 recorded 10 such entries, not reduced | fixed | `0c576baa` |
| 5 | Residuals of the two rows above: "unable to fingerprint" (3: `059d5d80`, `dd870b5e`, `e0f99af1`) and the `PROPERTY`-only class (2: `707bee93`, `888ee826`). Not reduced, see below | exit 255 | `dd870b5e` |
| 7 | The generic stage's memory limit killed Manyan, see §1.4 | passes without the limit | `2c388398` |
| 8 | Check order, see §1.3 | unchanged | `cf737506` |
| 3 | TLC rejects the property: `WF_v(A)` of [`tlc-012`](../../findings/TLC/tlc-012.md) (1), and error 2280 "the identifier step is either undefined" (2, not reduced) | — | `c0264c03` |

The shapes of the `manyan-017` row are wider than that finding's `[]P ~> Q`. In `0b44d837`,
TLC passes `((<<FALSE = var0>> \o <<TRUE, FALSE>>)[step] ~> FALSE) ~> var0` in a state where
`var0` is `TRUE`; the reduction `(<<1>>[x] ~> FALSE) ~> b`, with `b` always `TRUE`, fails on
Manyan `8b29a2a` and passes on `v0.20.3`. The fix of `manyan-017`
(soasme/manyan `f62184c`) evaluates tableau literals in TLC's order, which covers both.

The residual "unable to fingerprint" entries resist reduction. In `dd870b5e` the failing
`SubSeq` is reached through `ENABLED`, `ApaFoldSet`, `ApaFoldSeqLeft`, `EXCEPT` and `CHOOSE`
inside the bound of a `\E` in `Next`. Line-based delta debugging stopped at 290 lines, and
every hand-written shape of these operators exits 75 on `v0.20.3`.

### 1.3. Differences not filed

These entries disagree with TLC, but Manyan's result is allowed by the semantics of TLA+,
the difference is a known TLC limit, or the tools only check in a different order. The
first rows are the 124 aggregator entries.

| Count | Cause | Example |
|---:|---|---|
| 65 | A set map `{e : a \in {}, b \in S}` where `S` fails or is `STRING`: Manyan does not evaluate `S` after an empty first bound; TLC does, as in corpus94 (5 entries there). The empty bound is often disguised: `UNION {{}}`, `<<{}>>[1]`, `VariantFilter(t, {})`, `label :: {}`. TLC reports the error; Manyan passes (55) or reports a violation (10) | `05d4fe04` |
| 12 | [`manyan-020`](../../findings/manyan/manyan-020.md) | `2923c8b7` |
| 10 | A constant property ([constant-property-tlc-rejects](../../conformance/constant-property-tlc-rejects.md)): TLC rejects it as trivially false or a tautology; Manyan reports a violation, or rejects it after an invariant violation that TLC reports first | `0397cadc` |
| 8 | An infinite set compared with another element of a set: `IsFiniteSet({Nat, {1, 2, 3}})`, `IsFiniteSet({[a \in Seq(Int) \|-> 1], ...})` or a set literal holding `Nat`. Manyan compares the elements and fails; TLC does not compare them, as in corpus94 | `aa883ccb` |
| 5 | `[f EXCEPT ![""] = v]` for the empty function `f`: TLC returns `f`, Manyan fails as both tools do for `f = <<>>`, as in corpus94 | `0644e494` |
| 5 | `ENABLED` over a primed variable that no conjunct binds: TLC reports "the identifier is either undefined", the `ENABLED` class of corpus94 | `4a7a0493` |
| 4 | [`tlc-015`](../../findings/TLC/tlc-015.md): a variable under `*` in a fold's operator argument under `<>`; TLC rejects the property with error 2280 | `51f4af18` |
| 1 | [`tlc-012`](../../findings/TLC/tlc-012.md) | `963db746` |
| 13 | Check order, aggregator: TLC reports a property violation before it reaches an error of `Next` that it reports without the property (9); Manyan checks a labelled `[]P` property as an invariant of the initial state, TLC defers it to the liveness check (2); TLC fails while fingerprinting an initial state that Manyan first finds to violate the invariant (2) | `16ce62a4`, `31bc67f0` |
| 8 | Check order, Manyan crashes: TLC reports a property violation before an error of `Next` (6); TLC reports an invariant violation, Manyan an error of `Init`'s fingerprint (`1b05edbc`) or of the property (`cf737506`) | `8399f84d` |
| 1 | Not reduced: TLC passes without the invariant; Manyan reports a domain error while fingerprinting a lazily applied `Variant` function in `Init`. Delta debugging stopped at 600 lines | `8d81f398` |

`cf737506` reduces to `Prop == WF_x(1 \div x = 1) => b` with `Inv == b` violated by the
initial state: TLC reports the invariant, Manyan, also `v0.20.3`, the `\div` error. Without
the invariant both tools report the error, so this is check order and not
[`manyan-016`](../../findings/manyan/manyan-016.md), whose property holds; it is the case
that `manyan-016`'s fix does not order.

### 1.4. Resource limits

The generic stage's new 2,048 MB limit killed Manyan on 9 entries. Seven of them TLC passed
or failed; Manyan completes them without the limit, using 3.2 to 8.3 GB of RSS, where TLC
used 0.8 GB on the two entries measured. In each, `Next` concatenates a sequence with itself
inside a fold, so after five steps a state holds a sequence of tens of millions of
elements. In two more, both tools timed out or exhausted
their memory. No Manyan run timed out where TLC completed.

## 2. TLC

### 2.1. Crashes

| Count | Cause | Document |
|---:|---|---|
| 25,165 | "must be of forms" (18,335) or "cannot handle" (6,830) | [tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md) |
| 12,888 | evaluation error while checking liveness, escaped as error 1000 | [`tlc-010`](../../findings/TLC/tlc-010.md) |
| 7,425 | evaluation error in a constant eventuality, escaped as error 1000 | [`tlc-009`](../../findings/TLC/tlc-009.md) |
| 3,693 | a standard-module error that exits 255; 4 of them raised inside the Java override of `Cardinality` or `IsFiniteSet` (2154), which the triager leaves `NEW` | [`tlc-002`](../../findings/TLC/tlc-002.md) |
| 32, 7, 5, 3, 1, 1 | as triaged | [`tlc-performance-001`](../../findings/tlc-performance/tlc-performance-001.md), [`tlc-003`](../../findings/TLC/tlc-003.md), [`tlc-012`](../../findings/TLC/tlc-012.md), [`tlc-performance-002`](../../findings/tlc-performance/tlc-performance-002.md), [`tlc-performance-003`](../../findings/tlc-performance/tlc-performance-003.md), [`tlc-019`](../../findings/TLC/tlc-019.md) |
| 1 | `056e228d`: error 1000 while fingerprinting an initial state, reduced to `Init == x = {<<Variant("T", CASE FALSE -> 1)>>[1], Variant("T", 1)}` | [`tlc-001`](../../findings/TLC/tlc-001.md) |
| 25 | timeouts: 20 while printing a counterexample whose state holds a sequence of 10^6 elements, which Manyan reports; 5 on state spaces where Manyan also timed out or was killed | none, large values |
| 42 | heap exhausted; in 41, a fold doubles a sequence with `\o` | none, large values |

The 25,165 temporal-formula crashes were classified by their message. Manyan's outcomes on
the TLC crashes:
- 41,789 crashes, 39,805 of them with TLC's diagnostic. Of the others, 854 reject the
  temporal formula with the other tool's message, 834 are equivalences that TLC cannot handle
  and on which Manyan reports an evaluation error (expanded below), and 185 are `tlc-012`,
  where Manyan reports the unbound variable instead.
- 5,747 failures: in 2,477 of the 2,494 `tlc-010` entries Manyan reports TLC's error with
  exit 75; 2,897 are equivalences, expanded below.
- 1,752 completed checks: 1,474 equivalences and the entries of `tlc-010`, `tlc-009`,
  `tlc-002`, `tlc-025` and the timeouts. On 159 of the passes TLC stops on an evaluation
  error of `tlc-010`, `tlc-009` or `tlc-002`, as in corpus94: TLC evaluates an operand that
  Manyan does not need, such as `A` in `WF_FALSE(A)`.

The temporal equivalences that TLC cannot handle were checked against TLC by expanding
`A <=> B` to `(A => B) /\ (B => A)`:
- of the 4,370 equivalences that Manyan completed or failed, TLC's exit status on the
  expanded property equals Manyan's on 4,302, and both report the same error on 2,810 of the
  2,828 shared evaluation failures. Of the 68 others, 45 are the same error with TLC's exit
  255 of `tlc-002`, `tlc-009` or `tlc-010`; 8 time out in TLC's tableau; 8 remain beyond TLC
  after the expansion ("must be of forms" or "cannot handle"); 4 report a different first
  error; 2 are [`tlc-025`](../../findings/TLC/tlc-025.md), `UNCHANGED (CHOOSE b \in S :
  FALSE)` under `[A]_FALSE`; and 1 is TLC's error 2280;
- of the 834 equivalences on which both tools crashed, TLC reports Manyan's error on 795 and
  a different first error on 32. Of the 7 others, 2 pass on Manyan `v0.20.3` (the `manyan-017`
  mechanism), 4 are the `WF_x(e) => b` check order of §1.3, and 1 is `manyan-021`.

### 2.2. Failures

The 40 `02tlc-fail` entries are entries on which Manyan crashed; §1.2 attributes them.

### 2.3. Parser failures

All 248 are SANY semantic errors of the FuzzTLA generator, not of either checker. 228 are
label errors ("must contain formal parameter"), and 20 are level errors of `ApaFoldSet` or
`ApaFoldSeqLeft`, as in corpus94. 239 match `printer-nested-case-arm`
([`apalache-printer-009`](../../findings/apalache-printer/apalache-printer-009.md)); the
signature misses 5 label errors and 4 level errors.

## Follow-ups

- **Store the checkers' output on failure.** As in corpus94, the `02gen-fail` and
  `02tlc-fail` entries and the aggregator results carry no detail. Triage reran 7,806 entries
  on both tools.
- **Triager rules.** The triager has no rule for `tlc-001` in initial states, for the
  temporal-formula limits, which make up all 25,212 `NEW` TLC crashes but 47, or for
  Manyan's crashes that repeat TLC's diagnostic. It files the `ENABLED` class under
  `apalache-printer-008`, as in corpus94.
- **Conformance documents.** The empty-first-bound set map (65 entries, half the aggregator
  failures), the infinite set compared inside `IsFiniteSet` (8) and `EXCEPT` on the empty
  function (5) recur from corpus94 at a higher rate. Each is a candidate for a document in
  [`conformance/`](../../conformance/), with a signature for the set map.
- **Quarantine.** A Manyan campaign should list `manyan-defects.toml` and
  `all-defects.toml`. Without them, 51% of the failing entries are TLC's temporal-formula
  limits.
- **Manyan `v0.20.3`.** A campaign against it would confirm the fixes of `manyan-015` to
  `manyan-019` at scale and measure the residuals of §1.2.

## Method

- **Triage.** `script/triager.py` classified every crash, failure and aggregator entry.
- **Rendering.** All 7,682 entries outside the crash/crash pair, the 124 aggregator entries,
  the 834 crash/crash equivalences and the 248 parser failures were decoded and rendered in
  one JVM per shard with FuzzTLA `669da5c0`. Each was written as `FuzzInput.tla` and
  `FuzzInput.cfg`, with `Apalache.tla` and `Variants.tla`, as the generic stage writes them,
  and matched against `signatures/all-defects.toml` and `signatures/manyan-defects.toml`.
- **Manyan reruns.** The rendered entries were rerun on Manyan `v0.19.1` and `v0.20.3`
  (`11aa630f6e713214bd9819f740e45b79b3aa3f65`), both built with GCC 13.3.0 on aarch64 Linux
  (`make manyan-build`), with the corpus's command line and a 60 s limit, and the
  `manyan-017` entries on `8b29a2a`. Every stored outcome reproduced on `v0.19.1`, except the
  7 memory kills, which the reruns did not limit, and 3 passes that need 17 GB in the aarch64
  build and were killed when run in parallel; run alone, they pass.
- **TLC reruns.** Entries that a classification depended on, and all aggregator entries,
  were rerun with the corpus's `tla2tools.jar` on OpenJDK 25.0.5.1, with `-workers 1
  -deadlock -fp 45 -seed 8875134826933148733 -noGenerateSpecTE` and a 120 s limit.
- **Variants.** For the Manyan crashes and the aggregator entries with an evaluation error,
  the configuration was rerun on both tools without its `PROPERTY` and without its
  `INVARIANT`, which separates property evaluation from check order.
- **Equivalence expansion.** For the 5,204 temporal equivalences that TLC cannot handle, the
  decoded module's `Prop` was rewritten in the IR, replacing each `A <=> B` with
  `(A => B) /\ (B => A)` and dropping labels from the copied operand, rendered, and run on
  TLC with a 120 s limit.
- **Reduction.** The new findings and the classes of §1.2 and §1.3 were reduced by hand or by
  line-based delta debugging, and every row of the findings' tables was run on TLC and on
  both Manyan versions.
