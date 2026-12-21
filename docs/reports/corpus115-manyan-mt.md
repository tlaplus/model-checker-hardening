# corpus115-manyan: an mt campaign of Manyan v0.30.1 against itself

This report covers corpus115-manyan, an `mt` campaign of `module` entries
([ADR 0016](../decisions/0016-metamorphic-testing.md),
[ADR 0027](../decisions/0027-temporal-metamorphic-testing.md)) that runs Manyan `v0.30.1` as
the only checker, the generic checker of [ADR 0033](../decisions/0033-generic-checker.md). The
metamorphic oracle compares Manyan with itself on a module and its rewrite. Half of each
generation adopts an entry of `04quality-pass` of
[corpus114-manyan](corpus114-manyan-pbt.md) with fresh rewrites; PBT generates the other half.
The campaign ran 1,001,103 entries. It has no aggregator failure: Manyan never reached
different verdicts on the two sides. TLC does not run in the campaign, so every Manyan crash and
parser failure was compared with TLC `7c00e6c` here, by rerunning a sample.

"Known" means recorded in [`findings/`](../../findings/) or
[`conformance/`](../../conformance/) at FuzzTLA `23f6d255`, in an earlier triage report, or
fixed upstream in soasme/manyan by 2026-12-21.

## Summary

- **Manyan, new.** Four findings.
  [`manyan-033`](../../findings/manyan/manyan-033.md), still in soasme/manyan `7f00845` (0.32.3),
  the head of `main` on 2026-12-21: Manyan cannot apply a function to `Nat`
  or `Int` as its argument: `[e \in {Nat} |-> x = 0][Nat]` stops it with its fingerprint error,
  "TLC has found a state in which the value of a variable contains Nat", where TLC evaluates the
  application. The rules `FunApplyConst` and `FunApplyCtor` produce it with `Nat` or `Int` as
  their fresh operand. It accounts for 5 Manyan crashes and, by a sample, about 40 of the
  `04quality-fail` entries, which a one-checker corpus counts as agreeing failures.
  [`manyan-034`](../../findings/manyan/manyan-034.md), closed: a segmentation fault on an
  evaluation error in an `\E` bound of `Next`, which Manyan evaluates without a state; 1 entry,
  fixed in `v0.31.0` by `cc0a3a00` with `manyan-032`.
  [`manyan-035`](../../findings/manyan/manyan-035.md), still at head: a segmentation fault from
  stack exhaustion when an action conjunct fails after an `\A` over 100,000 elements or
  `SUBSET` of 17; found while building the TLC module below, not in the corpus.
  [`manyan-036`](../../findings/manyan/manyan-036.md), still at head: Manyan's memory grows
  past 6 GB on a 6-state specification whose `SF` subscript applies an instantiated recursive
  operator twice, where TLC passes in a second; 1 of the 38 runs that the memory limit killed.
- **Manyan, known.** 7 of the 8 segmentation faults are
  [`manyan-032`](../../findings/manyan/manyan-032.md) by their crash site: they crash on
  `cd165c88` and give TLC's result on `cc0a3a00`, the fix in `v0.31.0`. 4 property runs have the shape of
  [`manyan-030`](../../findings/manyan/manyan-030.md) and give TLC's result on `v0.31.0` or at
  head.
- **Manyan reproduces TLC on the crashes.** Of 6,806 sampled crashes, rerun on TLC, 6,780 crash
  in TLC with the same exit status. Most are TLC's own limits, which Manyan follows: 91,327
  property runs that TLC "cannot handle", in the sample almost all on the rewritten property
  ([tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md)), and
  evaluation errors on which TLC also exits 255.
- **TLC, new conformance note.** In 9 crashes, TLC's verdict depends on time:
  [tlc-periodic-liveness-check](../../conformance/tlc-periodic-liveness-check.md). TLC checks
  liveness on the partial state graph 3 s after the start, and reports a violation there
  before its search reaches the evaluation error that Manyan reports. With `-lncheck final`,
  TLC reports Manyan's error.
- **Parser failures.** None is a checker defect. 202 of the 240 match the `printer-nested-case-arm`
  signature of [`apalache-printer-009`](../../findings/apalache-printer/apalache-printer-009.md).
  In 160 the label error is only in the rewritten definitions; in 82 of these, FuzzTLA's
  `ExistsPair` or `ForallPair` rule moves a labelled bound out of the scope of the binder its
  label declares, a rewriter defect left as a follow-up.

## Setup

| Item | Value |
|---|---|
| Technique, kind | `mt`, `module`; `ignore = ["unbound", "exotic"]`; `always`, `eventually`, `leads_to` and `enum_set` weighted ×16, `name` ×8; the `recursion` library as custom operators, `link = "diff"` |
| Base corpus | `../corpus114-manyan`, `adopt_ratio = 0.5`; the mutator is disabled (`[mutator] enabled = false`), so PBT fills the other half |
| Rules | `Rewrites` and `TemporalRewrites`; `max_rewrites = 16`, `max_rewrite_depth = 4`, `max_rewrite_growth = 2`, `max_rewrite_temporal_operators = 16` |
| Generator | `max_steps = 5`, `max_variables = 3`, `integer_literals = "boundary"`, `max_collection_size = 8`, seed `6757676863467797386`; generations of 1,000 |
| Checkers | `generic` only (16 concurrent invocations, 8,192 MB, 300 s); TLC and Apalache do not run |
| Known-defect quarantine | `signatures/known-defects.toml`; 1,103 entries in `00-known-defects` (157 adopted, 946 PBT) |
| Manyan | `tools/manyan`, soasme/manyan `v0.30.1` (`2b31769dbc86ae6edd67c404c53195c6cbb8441a`, 2026-12-19), an x86-64 build; arguments `-workers 1 -deadlock -config {config} {module}`, `errors = "exact"` |
| Reference TLC | `tools/tla2tools.jar`, tlaplus/tlaplus `7c00e6c` (`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16), `-fp 119 -seed -4383698267982946724`, not run by the campaign |
| FuzzTLA | `1c287b17`, the commit the campaign ran; the entries were rendered with a later build, whose renders of 12 compared entries differ from those of `1c287b17` only in the numbering of fresh names |
| Run | 2026-12-19 20:58 to 2026-12-21 16:54 UTC, to `max_entries = 1000000` |

| Directory | Entries | Adopted | PBT |
|---|---:|---:|---:|
| `00-known-defects` | 1,103 | 157 | 946 |
| `01parser-fail` | 240 | 0 | 240 |
| `02gen-crash` | 119,344 | 101,815 | 17,529 |
| `04quality-fail` | 880,416 | 398,185 | 482,231 |
| all | 1,001,103 | 500,157 | 500,946 |

Every other directory is empty. With one checker, the quality gate selects no parents, so
every entry that passes the oracle lands in `04quality-fail`: 518,580 entries where Manyan
passed, 353,679 where it failed with `spec_eval` (exit 75) and 8,157 with `parse` (exit 150 or
151). A crash of any of an entry's three Manyan runs makes it a `02gen-crash` entry: the
relation run, which checks `Inv` and the action property `StepProperty` on the explored side
`Spec`, and the property runs `Spec |= Prop` and `SpecC |= PropC`, which check the property of
the explored and of the other side alone. The fold of
[ADR 0027](../decisions/0027-temporal-metamorphic-testing.md) §4 reports a property run's crash
only when the relation run passed, and the run of `SpecC` only when the run of `Spec` decided.

| Crashed run | Class | Entries |
|---|---|---:|
| `Spec \|= Prop` | "TLC cannot handle the temporal formula" | 45,665 |
| | evaluation error | 9,874 |
| | "TLC threw an unexpected exception" | 4,386 |
| | exit 255 without an error message | 913 |
| | "must be of forms" | 55 |
| | timeout, memory limit, segmentation fault | 54, 1, 4 |
| `SpecC \|= PropC` | "TLC cannot handle the temporal formula" | 45,662 |
| | evaluation error | 7,164 |
| | "TLC threw an unexpected exception" | 2,084 |
| | exit 255 without an error message | 561 |
| | "must be of forms" | 1 |
| | timeout, memory limit, segmentation fault | 48, 2, 3 |
| relation run | evaluation error | 2,807 |
| | "TLC threw an unexpected exception" | 24 |
| | memory limit, segmentation fault | 35, 1 |

## 1. Manyan

### 1.1. Crashes against TLC

The stored diagnostics were grouped by the crashed run and the first error, into 116 groups.
Up to 150 entries of each group (200 of the "cannot handle" groups) and every timeout, memory
kill and segmentation fault were rendered, 6,954 entries. The crashed run of each was rerun on
native builds of Manyan `v0.30.1`, `v0.31.0` and `7f00845` and on TLC, with the corpus's command
lines and a 120 s limit (300 s for the deviations). `v0.30.1` gave the stored status on each of
the 6,806 crashes with exit 255 and the 8 segmentation faults.

Of the 6,806 crashes with exit 255, TLC also exits 255 on 6,780; on 5,844 of them the first
error is the same, and the others differ in TLC's context line ("The error occurred when TLC was
evaluating the nested expressions") or in the message that TLC prints with "TLC threw an
unexpected exception". The comparison is textual. The "cannot handle" groups agree on all 1,701 sampled entries, and
1,698 of those are runs of the rewritten property: rules such as `DoubleNeg`,
`EventuallyWeaken` and the `…ViaOp` rules, which wrap a formula in a `LET` operator, give
formulas that TLC's tableau construction rejects and Manyan rejects with it.

The other 26:

| Count | TLC | Manyan `v0.30.1` | Cause | Entries |
|---:|---|---|---|---|
| 9 | 13, or no result in 120 s | 255, an evaluation error | [tlc-periodic-liveness-check](../../conformance/tlc-periodic-liveness-check.md): with `-lncheck final`, TLC exits 255 as Manyan does | `489b313d`, `ef2ccc7e`, `f9122ae3` |
| 5 | 0 or 13 | 255, a variable contains `Nat` or `Int` | [`manyan-033`](../../findings/manyan/manyan-033.md) | `42c4bff2`, `c05a9655` |
| 4 | 12 | 255 | the shape of [`manyan-030`](../../findings/manyan/manyan-030.md): `v0.31.0` exits 12 on 3 and 151 on `c8720e79`, head 12 on all 4 | `b64f3185`, `ba9f16e6` |
| 4 | 75 | 255, the same error | TLC's exit status depends on the configured property, the open follow-up of corpus114-manyan (3 relation runs, which check `StepProperty`); `88a79f61` gives TLC's status at head | `ed64c7f4`, `871e31cb` |
| 4 | no result in 120 s, also with `-lncheck final` | 255 | not decided | `e14f7f37`, `393fcf36` |

Each of the 8 segmentation faults crashes on `v0.30.1` and on `cd165c88`, and gives TLC's
result on `cc0a3a00` (in `v0.31.0`), the fix of
[`manyan-032`](../../findings/manyan/manyan-032.md): 3 exit 0, 2 exit 13, 2 exit 255, and
`6c8dfed3`, the one in a relation run, exits 75. gdb on `cd165c88` places 7 of them in the
null read of `manyan-032`, `force` under `to_tf` while Manyan builds a property's tableau, and
`6c8dfed3` in the same read under `split_next`, while Manyan splits `Next`. `6c8dfed3` was
reduced, by delta debugging over lines and tokens, replacement of bracketed groups with
constants and by hand, to the reproduction of [`manyan-034`](../../findings/manyan/manyan-034.md),
the shape that corpus114-manyan's `eb004784` left unreduced.

The 38 runs that the 8,192 MB limit killed were rerun with a 3 GB limit for Manyan `7f00845`
and TLC, 120 s each:

| Count | Manyan `7f00845` | TLC | Cause | Entries |
|---:|---|---|---|---|
| 29 | killed | no result in 120 s | not decided: large state spaces | `28738363`, `9dd26142` |
| 1 | killed | 13 in 1 s, also with `-lncheck final` | [`manyan-036`](../../findings/manyan/manyan-036.md) | `cf9afe12` |
| 1 | killed | 13; no result with `-lncheck final` | [tlc-periodic-liveness-check](../../conformance/tlc-periodic-liveness-check.md) | `d6d6f94c` |
| 4 | killed | 75: `CHOOSE` without a witness (2), a set of more than 10^6 elements in `StepProperty`, an error in `StepProperty` | not reduced | `c1d23ad6`, `475476b3`, `065a8a6b`, `2c519c94` |
| 2 | 0 | 0 | `v0.30.1` is killed at 3 GB too; fixed or less memory at head | `97a5aee0`, `a978d1c9` |
| 1 | 75 | 75 | | `d8776ae8` |

TLC refuses to build a set of more than 10^6 elements and exits 75 in `065a8a6b`, where Manyan
builds it. 24 of the 102 timeouts were rerun the same way; all 24 time out in both tools.

### 1.2. Failures that the one-checker oracle accepts

A Manyan failure on both sides is an agreeing result, so `04quality-fail` holds failures that
TLC might not share. The stored first lines were grouped. Manyan's messages about `Nat` and
`Int` are the ones that can come from Manyan's representation rather than from TLC's:

| Message | Entries | Sampled | TLC differs |
|---|---:|---:|---:|
| "Attempted to compare overridden value `Nat`" or `Int` | 4,365 | 60 | 0 |
| "TLC has found a state in which the value of a variable contains" `Nat` or `Int` | 528 | 100 | 8, `manyan-033` |
| "Attempted to compute the number of elements in the overridden value" | 215 | 30 | 1, `manyan-033` |

Each sampled entry was rerun on all three runs on Manyan `7f00845` and TLC. The 8,157 `parse`
failures are TLC's constant properties equal to `FALSE` (7,561) or trivially false (558)
([constant-property-tlc-rejects](../../conformance/constant-property-tlc-rejects.md)) and the
undefined `step` or variable of [`tlc-015`](../../findings/TLC/tlc-015.md) (38). Of 68 sampled
entries, 66 give TLC's status on every run. In `8c5c21e0` and `e0882e39`, a property applies
`ENABLED` to `<<A>>_v` whose `A` leaves `v'` unconstrained, as `ENABLED <<TRUE>>_x ~> FALSE`:
TLC prints the `WF_v(A)` message of [`tlc-012`](../../findings/TLC/tlc-012.md) and exits 255, and
Manyan prints "the identifier x is either undefined", exit 151. TLC prints the same message, with
exit 151, for the expansion `ENABLED (TRUE /\ x' # x) ~> FALSE`, so Manyan follows TLC on the
equivalent formula; both should evaluate `ENABLED <<TRUE>>_x` to `TRUE`. Not filed.

### 1.3. Upstream

soasme/manyan has 52 issues on 2026-12-21, 4 of them open; none covers `manyan-033` or
`manyan-035`.
[#34](https://github.com/soasme/manyan/issues/34), closed, fixed the same refusal for the value
of `Append(s, Nat)`. Manyan `v0.31.0` closed `manyan-030` to `manyan-032`, and fixed
`manyan-034` with them; FuzzTLA pins it.

## 2. Parser failures

The 240 `01parser-fail` entries are PBT entries. Parsed with SANY of the corpus's
`tla2tools.jar`, 235 fail on label parameters ("Label … must contain formal parameter",
"Illegal parameter … of label") and 5 on level errors in applying an operator.

| Where the errors are | Entries | Matches `printer-nested-case-arm` |
|---|---:|---:|
| only in the rewritten definitions | 160 | 137 |
| in the original and the rewritten definitions | 42 | 42 |
| in shared operator definitions | 38 | 23 |

In 82 of the 160, the rules include `ExistsPair` or `ForallPair`:
`(\E e \in S : \E d \in T : P(e, d)) = (\E t \in S \X T : P(t[1], t[2]))`. In the original
module, `T` lies in the scope of `e`, so a label in `T` declares `e`; the rewrite moves `T` into
the bound of `t`, outside every binder, and SANY reports "Illegal parameter". The labels of `P`
now lie in the scope of `t` and lack it. In `e0eeabc3`, `label34(actionParam32)` ends up in
`\E t403 \in (CASE TRUE -> label34(actionParam32) :: …)`. The others are the `CASE` nesting of
`apalache-printer-009`, in which a nested `CASE` absorbs the next arm of the outer one and moves
its label under a `CHOOSE`, as in `562707a1`, or were not read. The 5 level errors were not
read; the [conformance catalogue](../../conformance/README.md) attributes the level errors of
action-level fold arguments in an earlier corpus to the generator.

## Follow-ups

- **FuzzTLA's pair rules and labels.** `ExistsPair` and `ForallPair` should skip a match whose
  `T` or `P` carries a label, as ADR 0017 says the rewriter does for labelled bindings that move
  into a `LET` definition.
- **Timeouts and memory kills.** 78 of the 102 timeouts were not rerun, and the 4 memory kills
  where TLC reports an evaluation error were not reduced (§1.1). `065a8a6b` suggests that Manyan
  has no counterpart of TLC's limit of 10^6 elements on a constructed set.
- **TLC's exit status after an error.** Three more relation runs where TLC exits 75 and Manyan
  255 on the same error (§1.1), as in corpus114-manyan.
- **`ENABLED <<A>>_v` in TLC.** TLC's message and exit status for `ENABLED <<TRUE>>_x` differ
  from those for its expansion (§1.2); decide whether `tlc-012` should record it.
- **Reruns at Manyan head.** A campaign on `v0.31.0` or later would not meet `manyan-030`,
  `manyan-032` and `manyan-034`.
- **TLC's stack on an action-level `\A`.** With its default stack, TLC overflows on
  `(\A s \in SUBSET (1 .. 12) : TRUE) /\ x' = …`, 4,096 elements, which `manyan-035` records as
  the reference; decide whether this belongs to
  [`tlc-performance-001`](../../findings/tlc-performance/tlc-performance-001.md) or is a finding
  of its own.

## Method

- **Grouping.** The first line of every `02gen-crash` diagnostic names the crashed run; the
  first `Error:` line after it, with numbers replaced, gave the groups. The `04quality-fail`
  details were read from the envelopes.
- **Rendering.** A scratch class in the `cli` package rendered each sampled entry in one JVM:
  `FuzzInput.tla`, the configuration of each run from `TlcConfiguration.texts`, and the pair.
  FuzzTLA's `Apalache.tla` and `Variants.tla` and the corpus's `RecursionTLC.tla` were put beside
  each module.
- **Manyan reruns.** `v0.27.0` (`faa057b`), `v0.30.1` (`2b31769`), `v0.31.0` (`0d4916a`),
  `cd165c88`, `cc0a3a00` and `7f00845`, built with `make manyan-build` on aarch64 Linux, in a
  4 GB memory scope.
- **TLC reruns.** The corpus's `tla2tools.jar` on OpenJDK 25.0.5.1, with `-workers 1 -deadlock
  -fp 119 -seed -4383698267982946724 -noGenerateSpecTE`, and with `-lncheck final` for the
  deviations.
- **Parser failures.** Each module was parsed with `tla2sany.SANY`; each error position was
  mapped to its top-level definition, and the pair's orientation tells the original definitions
  from the rewritten ones. `fuzztla print --known-defects signatures/all-defects.toml` gave the
  signature matches.
