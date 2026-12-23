# corpus118-tlx: a pbt campaign of TLC against tlx 0.3.1

This report covers corpus118-tlx, a `pbt` campaign of 250,000 `module` entries. It ran tlx `v0.3.1`
(`6a309fe`), the version that `checkers/tlx` pinned, against TLC `7c00e6c` with `errors = "exact"`. It is the
fourth campaign with tlx, after [corpus108-tlx](corpus108-tlx-pbt.md). All deviations were rerun on TLC, on
`v0.3.1` and on `97da948`, the head of tlx's `main` on 2026-12-22. A sample of 30,000 entries on which
`v0.3.1` agrees with TLC was rerun on `97da948` as well (§3). "Known" means recorded in
[`findings/`](../../findings/) or [`conformance/`](../../conformance/) at FuzzTLA `f1a0d268`.

## Summary

- **Four new tlx findings**, all present on `97da948`. "Head" counts the entries that still deviate there.

  | Finding | Versions | Campaign | Head | Defect |
  | --- | --- | ---: | ---: | --- |
  | [`tlx-028`](../../findings/tlx/tlx-028.md) | both | 305 | 20 | Predicates that TLC never needs are evaluated, on the head if the property's tableau exceeds a budget |
  | [`tlx-029`](../../findings/tlx/tlx-029.md) | `97da948` | 0 | 7 | The subscript of `WF_v(A)` is evaluated where `<<A>>_v` is not enabled, a regression |
  | [`tlx-030`](../../findings/tlx/tlx-030.md) | both | 142 | 142 | Constant formulas are checked before an out-of-range literal is rejected |
  | [`tlx-031`](../../findings/tlx/tlx-031.md) | both | 2 | 2 | One action is compiled per value of a constant `\E` bound in `Next` |

  The 7 entries of `tlx-029` are from the sample of §3, not from the campaign's deviations.
- **The most serious** is what is left of [`tlx-014`](../../findings/tlx/tlx-014.md), which stays open: tlx
  reports success on `x = VariantGetUnsafe("A", Variant("A", e))` where TLC stops on an undefined variant value
  inside `e`. Among the new ones it is `tlx-029`, which hides violations of invariants and properties.
- **The head fixes most known findings.** `checkers/tlx` now pins `97da948`, and `tlx-011` to `tlx-013` and
  `tlx-015` to `tlx-025` are closed (§2). All 30 aggregator deviations and all 36 timeouts of the campaign
  agree on it.
- **No new defect of TLC and no new conformance issue** was found.
- **Every deviation has a cause.** 60 entries that the head fixes were classified by their messages and
  not reduced (§1.2), and so were most of those of `tlc-026`.

## 1. Outcomes

| TLC | tlx `v0.3.1` | Entries |
| --- | --- | ---: |
| error (75) | error (75) | 94,154 |
| counterexample | counterexample | 62,328 |
| pass | pass | 56,591 |
| rejected (150) | rejected (150) | 25,592 |
| error (75), rejected (150) | rejected (150), error (75) | 153, 57 |
| error | crash, 34 of them timeouts | 3,055 |
| pass | crash | 303 |
| counterexample | crash, 2 of them timeouts | 10 |
| crash | any | 7,675 |
| any | other verdict (`aggregator-fail`) | 30 |
| rejected by SANY | — | 52 |

A crash is an exit status that is no verdict, here always 255, or a timeout. tlx never panicked and no run
ended by a signal. 1,037 more entries are quarantined as known defects, of 26,491 candidates that matched.
Of the 52 SANY rejections, 50 are a label without a formal parameter, a known limit of the generated code,
and 2 (`b2f7d7ca`, `c26b0c97`) a level error in an argument of `ApaFoldSet`, not examined.

### 1.1. Verdict deviations (30 aggregator entries)

| Entries | TLC | tlx | Cause | Example |
| ---: | --- | --- | --- | --- |
| 27 | rejected, "trivially false" | 25 violation, 2 pass | [`tlx-011`](../../findings/tlx/tlx-011.md): 18 through `\A`, 9 through an operator | `82ea76a0` |
| 1 | error, `Nat` is not enumerable | invariant violation | [`tlx-013`](../../findings/tlx/tlx-013.md) | `4c634fc2` |
| 1 | error, `CASE` in the invariant | invariant violation | [`tlx-014`](../../findings/tlx/tlx-014.md) | `d3556945` |
| 1 | invariant violation | rejected, "trivially false" | [`tlx-021`](../../findings/tlx/tlx-021.md) | `9b3ca03f` |

### 1.2. tlx crashes where TLC completed (3,368 entries)

| Entries | TLC | tlx | Cause |
| ---: | --- | --- | --- |
| 2,944 | error, exit 75 | 255 | [`tlc-026`](../../findings/TLC/tlc-026.md) on TLC's side: the error of a temporal property on an initial state; the same on the head |
| 303 | pass | 255 | `tlx-028`: 283 are fixed on the head |
| 60 | error, exit 75 | 255 | fixed on the head: the order of successors, fairness conditions and properties ([`tlx-017`](../../findings/tlx/tlx-017.md), [`tlx-024`](../../findings/tlx/tlx-024.md)) and errors in function values ([`tlx-020`](../../findings/tlx/tlx-020.md)) |
| 36 | 34 error, 2 counterexample | timeout | [`tlx-016`](../../findings/tlx/tlx-016.md) (30, before "Starting...") and [`tlx-015`](../../findings/tlx/tlx-015.md) (6), fixed on the head |
| 17 | rejected, "identifier ... is either undefined" | 255 | the shape of [`tlc-012`](../../findings/TLC/tlc-012.md) and [`tlc-015`](../../findings/TLC/tlc-015.md) on TLC's side |
| 5 | invariant violation | 255 | `tlx-017`: `[](WF_FALSE(A))`, fixed on the head |
| 2 | 1 invariant violation, 1 property violation | 255 | `tlx-028`, fixed on the head |
| 1 | property violation | 255, no disk space | `fcb52e78`, below |

- **`tlc-026`.** Of a seeded sample of 120 entries of this group and the next ones, rerun without the
  invariant, TLC exits 255 on 64, 151 on 5 and 75 on 51, 50 of them with two or more states.
- **`tlx-028`.** TLC prints no error on the 303 entries, so they are not [`tlc-008`](../../findings/TLC/tlc-008.md),
  which TLC `7c00e6c` has fixed. Most have the shape `[]<>((P ~> FALSE) ~> v)` with an undefined `P`. The
  20 left on the head exceed its budget: with a budget 64 times as large, 19 of them pass.
- **`fcb52e78`** has 88,993 or more states with 29,663 successors each. TLC reports the violation from its
  periodic liveness check after 4 s ([conformance](../../conformance/tlc-periodic-liveness-check.md)), tlx
  checks liveness after the search. The compile time is `tlx-031`. `579e520a` has the same `Next`, and both
  tools fail on it.

### 1.3. Agreeing failures with different codes (210 entries)

| Entries | TLC | tlx | Cause |
| ---: | --- | --- | --- |
| 142 | "TLC can't handle a number this big" | another error or rejection | `tlx-030`, the same on the head |
| 54 | rejected, "trivially false" | error | `tlx-011`, fixed on the head |
| 9 | error | rejected, constant `FALSE` | the order of an evaluation error and the constant check, fixed on the head |
| 3 | rejected, "identifier ... is either undefined" | error | `tlc-015` on TLC's side |
| 2 | error | rejected, an evaluation error | [`tlx-012`](../../findings/tlx/tlx-012.md), fixed on the head |

Pairs with equal codes and different messages were compared too. Most differ only in wording, such as
"Attempted to enumerate" against "non-enumerable quantifier bound". Of 52 that name different errors, all
were rerun; both tools agree on the error on the head, but for 6 single entries and 16 on an unassigned
variable in `WF_v(A)`, which the tools describe differently. One of the 6, `12fa1572`, led to the open part
of `tlx-014`; the others were not reduced.

### 1.4. Crashes of TLC (7,675 entries)

[`tlc-010`](../../findings/TLC/tlc-010.md) (4,994), [`tlc-009`](../../findings/TLC/tlc-009.md) (1,738),
[`tlc-002`](../../findings/TLC/tlc-002.md) (681), the documented
[limits of temporal formulas](../../conformance/tlc-temporal-formula-limits.md) (252),
[`tlc-012`](../../findings/TLC/tlc-012.md) and [`tlc-003`](../../findings/TLC/tlc-003.md) (2 each), and 4
performance limits. The other 2, `4ddc959d` and `579e520a`, time out: each state has about 27,000 to 29,000
successors.

tlx fails with exit 75 on 2,126 of them and 150 on 1,733, crashes on 3,749, passes on 25 and reports a
counterexample on 42. TLC gives no reference verdict, so these were not compared further.

## 2. Known findings on tlx 97da948

The pin moved from `v0.3.1` to `97da948`, and all 1,235 regression tests were recorded with it. The records
before were from `v0.3.0`; the older `tlx-*` tests have the same results on `v0.3.1`. 102 tests no longer
violate and 20 are new violations: 14 by `tlx-029`, and 6 (`tlc-029-v5`, `-v7`, `manyan-037-v5`, `-v6`,
`manyan-040-v2`, `-v4`) where tlx now exits 75 on an evaluation error and TLC 255.

| Findings | On `97da948` | Upstream |
| --- | --- | --- |
| `tlx-011`, `tlx-013`, `tlx-015` to `tlx-017` | no violation | `143377e`, `167da11`, `91a4a93`, `b0ac815`, `ba4d0da` |
| `tlx-018` to `tlx-021` | no violation | `f5b3e89`, `c6d9604`, `28d4cf5`, `5348063` |
| `tlx-022` to `tlx-025` | no violation | `23a7cb2`, `5348063`, `50fa80f`, `fe19e27` |
| `tlx-012` | exits 75 instead of 150, the status it asks for; TLC exits 255 by `tlc-009` on two rows | `1b9bd3d` |
| `tlx-014` | partly fixed, rows 7 and 8 are new | `aeb3119` |
| `tlx-026`, `tlx-027` | unchanged | — |
| `manyan-016-repro`, `tla-rs-008-*`, `warpspec-015-*` | new violations | `tlx-029` |

Before closing the findings, 98 variants that they do not list were run on TLC, `v0.3.1` and `97da948`.
`97da948` follows TLC on all that TLC finishes, but for errors where TLC exits 255 by `tlc-009` and
[`tlc-013`](../../findings/TLC/tlc-013.md).

## 3. Entries on which v0.3.1 agrees with TLC

`97da948` was run on a seeded sample of 30,000 of the 238,665 entries with equal codes: 9,000 passes, 9,000
counterexamples, 9,000 errors and 3,000 rejections.

- **8 deviate**: 7 by `tlx-029`, 5 of them with an index out of bounds and 2 with a `CASE` error in the
  subscript, and `43d686c6` by `tlx-030`.
- **State counts and trace lengths** were compared with the ones that the campaign stored for TLC. The
  number of distinct states is equal on all 8,993 passes, and the length of the trace on all
  counterexamples, not counting a final stuttering step.
- **Kind of violation.** On 400 of the counterexamples TLC was rerun: both tools report the same kind of
  violation, 252 of an invariant and 148 of a property.

## 4. Selected entries on other checkers

On 2026-12-23 a random sample of 2,500 of the 5,789 entries of `04quality-pass`, and 2,500 of
`04quality-fail`, was run on the pinned Manyan, tlx, ttla and everystate. TLC and tlx `v0.3.1` agree on all of
them. 6 selected and 3 rejected entries deviate.

- **Manyan `v0.31.0`** exits 151 on 3 selected entries, `9f9c45e5`, `bb665533` and `16d434fb`, with "In
  evaluation, the identifier step is either undefined or not an operator", where TLC reports a violated
  property. This is [soasme/manyan#132](https://github.com/soasme/manyan/issues/132), a regression in
  `v0.31.0`, so no finding was filed. A `RECURSIVE` operator, such as the folds of the module `Apalache`, is
  applied to an operator argument that reads a variable, under a temporal operator:

  ```tla
  ---- MODULE RecursiveOperatorArgument ----
  EXTENDS Integers
  VARIABLE x
  RECURSIVE G(_, _)
  G(Op(_), n) == IF n = 0 THEN TRUE ELSE Op(n) /\ G(Op, n - 1)
  Below(n) == x < 3
  Init == x = 0
  Next == x' = (x + 1) % 3
  Spec == Init /\ [][Next]_x
  Prop == <>[]G(Below, 1)
  ====
  ```

  With `SPECIFICATION Spec` and `PROPERTY Prop`, TLC and the other pinned checkers exit 0 and Manyan
  exits 151. It also fails with `[][]`, `[]<>` and `~>`, and with a `LAMBDA`. It agrees with TLC if `G` is not
  recursive, if it takes `x` as a value, if its body reads `x` itself, or if the property is `[]G(Below, 1)`.
  `v0.30.1` (`2b31769`) exits 0. Fixed upstream by `34e56838`, released in `v0.32.0`: its parent `66c5ab61`
  exits 151 and `34e56838` exits 0. `v0.34.0` (`81f8aeaf`) agrees with TLC on the 3 entries.
- **tlx `97da948`** exits 255 on 3 selected entries, `65dce17f`, `2d1fcc99` and `1aa206be`, where TLC passes.
  They have the shape of `tlx-029`, an undefined subscript of `WF_v(A)`, and were not reduced.
- **The 3 rejected entries**, `0983cfa1` (everystate), `0a7e06d4` (ttla) and `05762e37` (tlx), were not
  examined.

## Follow-ups

- **Move the pin of Manyan** to `v0.32.0` or later, which fixes soasme/manyan#132 (§4).
- **Run a campaign with `97da948`**, to test the fixes at scale.
- **Report the new findings upstream.** `tlx-029` is a one-commit regression, and `tlx-028` a limit in code
  of the same week.
- **Cross-check.** Done on the same day: [`irontla-040`](../../findings/irontla/irontla-040.md) is new, and two
  findings have more rows ([report](cross-check-generic-checkers.md#7-fourth-pass-tlx-028-to-tlx-031)).

## Method

- **Campaign.** 2026-12-22, 08:57 to 14:44 (UTC), until `max_entries = 250000`; TLC took 55 h of worker time
  and tlx 17 h. `max_steps = 5`, `max_variables = 3`, `integer_literals = "boundary"`, `ignore = ["unbound",
  "exotic"]`, temporal operators and `enum_set` weighted ×16, `name` ×8, no custom operators, seed
  `4207391091287819999`; 16 concurrent runs with 300 s and 8,192 MB each. Command line `check -tlc -workers 1
  -deadlock -config {config} {module}`.
- **Rendering.** The deviations, the failures with different codes, the TLC crashes that are new or on which
  tlx gives a verdict (3,877 entries in all), the 52 of §1.3 and the samples, with FuzzTLA `f1a0d268`. TLC gives the stored verdict on all that were
  rerun. The corpus does not record FuzzTLA's commit; the generator did not change on the day of the
  campaign.
- **Reruns.** TLC with `-fp 40` and the campaign's seed, each run with a limit of 3 GB. tlx was built
  natively on aarch64 with `cargo build --release --locked`. A run of `v0.3.1` was limited to 60 s, one of
  `97da948` to 30 or 45 s.
- **Causes.** `tlx-028` was confirmed with a build of `97da948` with larger limits, and `tlx-029` with builds
  of `c6d9604` and its parent. Each fix in §2 was confirmed with builds of the commit and its parent.
- **Versions.** TLC `7c00e6c` (`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK
  25.0.5.1; tlx `v0.3.1` (`6a309fe339c2d1c160bd9d361a008181c413f438`) and `97da948`
  (`97da9481f956057e9e1d861ba12eda53ddcb2d4d`). Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
  `f1a0d268` (`f1a0d2684a60bc13a64df5a4479b7aab67c60370`).
