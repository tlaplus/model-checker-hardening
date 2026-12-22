# corpus117-irontla: a pbt campaign of TLC against IronTLA v1.0.1

This report covers corpus117-irontla, a `pbt` campaign of `module` entries with 256,634 entry files.
It ran IronTLA `v1.0.1` (`99ab989`), the version that `checkers/irontla` pins, against TLC `7c00e6c`
with `errors = "exact"`. All deviations were rerun on TLC, on `v1.0.1` and on `v1.0.11` (`7895464`), the
head of IronTLA's `main` on 2026-12-21. "Known" means recorded in [`findings/`](../../findings/) or
[`conformance/`](../../conformance/) at FuzzTLA `e7a6da78`.

## Summary

The campaign and the probes of its deviations led to 11 new findings of IronTLA. "Entries" counts the
deviations on `v1.0.11`, unless stated otherwise.

| Finding | Versions | Entries | Defect |
| --- | --- | ---: | --- |
| [`irontla-025`](../../findings/irontla/irontla-025.md) | both | 0 | `<>P`, `[]<>P`, `WF` and `SF` pass although a behavior may stutter forever |
| [`irontla-026`](../../findings/irontla/irontla-026.md) | both | 195 | `[]P` and `[][A]_v` are not checked when they are a part of a property |
| [`irontla-027`](../../findings/irontla/irontla-027.md) | `v1.0.11` | 109 | A constant `TRUE` property is rejected as a tautology |
| [`irontla-028`](../../findings/irontla/irontla-028.md) | both | 113 | Disagreement on which properties are a constant `FALSE` |
| [`irontla-029`](../../findings/irontla/irontla-029.md) | `v1.0.11` | > 20 | Constant invariants and properties are evaluated before the search, and their errors stop it |
| [`irontla-030`](../../findings/irontla/irontla-030.md) | `v1.0.11` | 0 | Errors in unselected tuple elements and under `DOMAIN` are omitted |
| [`irontla-031`](../../findings/irontla/irontla-031.md) | `v1.0.11` | 0 | A guard in `Next` stops at the first true disjunct |
| [`irontla-032`](../../findings/irontla/irontla-032.md) | both | 3 | A function or filter over `Int` or `Nat` cannot be used as a value |
| [`irontla-033`](../../findings/irontla/irontla-033.md) | both | 4 | Action properties are checked before the invariants of the new state |
| [`irontla-034`](../../findings/irontla/irontla-034.md) | both | 296 | Errors in fairness conditions and actions of a property are ignored, exit 0 or 13 |
| [`irontla-035`](../../findings/irontla/irontla-035.md) | both | 3 | `x \in Nat` in `Init` or `Next` is read as `FALSE`, so nothing is checked |

- **The most serious** are `irontla-025`, `irontla-026` and `irontla-035`: IronTLA reports success for
  models with a violation or an error, without a warning.
- **`v1.0.11` fixes most deviations of the campaign**: 26,607 of 29,968. It also has four defects
  that `v1.0.1` does not have, and `irontla-026` and `irontla-035` have new cases there.
- **Zero entries** means that the generated modules cannot show the defect or that none did. The first
  holds for `irontla-025`: the generated `Next` always has a disjunct that leaves all variables unchanged.
  `irontla-030` and `irontla-031` came from running the regression suite on `v1.0.11`.
- **No new defect of TLC and no new conformance issue** was found.
- The cross-check of the new tests on the other generic checkers filed 7 more findings, see
  [the cross-check report](cross-check-generic-checkers.md).

## 1. Outcomes

| TLC | IronTLA `v1.0.1` | Entries |
| --- | --- | ---: |
| error (75) | error (75) | 68,446 |
| pass | pass | 57,604 |
| counterexample | counterexample | 49,214 |
| error (75) | rejected (150) | 30,651 |
| rejected (150, 151) | error (75) | 5,905 |
| rejected (150, 151) | rejected (150) | 2,549 |
| crash | any | 5,587 |
| any | other verdict or state count (`aggregator-fail`) | 29,969 |
| IronTLA out of memory | | 1 |

1,046 entries are quarantined as known defects. 74 entries fail in SANY, all because a label lacks a
formal parameter, a known limit of the generated code. `8dcfaf94` runs out of memory in IronTLA on a
`CHOOSE` over an interval of 2^31 integers, which TLC cannot represent.

### 1.1. Verdict deviations (29,969 aggregator entries)

| TLC | IronTLA | `v1.0.1` | `v1.0.11` |
| --- | --- | ---: | ---: |
| rejected (150, 151) | counterexample | 16,418 | 114 |
| pass | error (75) | 2,576 | 1,650 |
| counterexample | error (75) | 2,437 | 1,117 |
| counterexample | rejected (150) | 2,160 | 1 |
| pass | rejected (150) | 1,849 | 0 |
| rejected (150, 151) | pass | 1,605 | 11 |
| error (75) | pass | 1,304 | 113 |
| error (75) | counterexample | 781 | 126 |
| counterexample | pass | 757 | 195 |
| pass | counterexample | 80 | 0 |
| rejected (150, 151) | error (75) | 0 | 13 |
| error (75) | rejected (150) | 0 | 20 |

One entry runs out of memory in IronTLA, and `e1127a3e` and `26a24240` pass with fewer states, by
[`irontla-001`](../../findings/irontla/irontla-001.md); both agree on `v1.0.11`.

**Fixed on `v1.0.11` (26,607 deviations).** The first upstream commit that gives TLC's verdict was found
by bisection for the 8,722 of them that TLC does not reject and for a sample of 300 of the other 17,885.
In all cases it is a commit that fixes a filed finding: `b836b25` (3,840; mostly labels,
[`irontla-004`](../../findings/irontla/irontla-004.md)), `d7998f6` (3,349;
[`irontla-002`](../../findings/irontla/irontla-002.md) and
[`irontla-003`](../../findings/irontla/irontla-003.md)), `0758860` (552) and `41ee022` (469;
[`irontla-005`](../../findings/irontla/irontla-005.md) to
[`irontla-007`](../../findings/irontla/irontla-007.md)), `4d4e59f` (466) and five others (46). In the
sample, `41ee022` fixes 224 and `0758860` 76, constant formulas of
[`irontla-006`](../../findings/irontla/irontla-006.md).

**Left on `v1.0.11` (3,361 deviations).**

| Entries | Cause |
| ---: | --- |
| 2,039 | [`irontla-005`](../../findings/irontla/irontla-005.md), partly fixed: "unsupported node" for forms such as `~([]P)`, `<>P ~> Q` and `P ~> []Q` |
| about 590 | [`irontla-009`](../../findings/irontla/irontla-009.md), partly fixed: unused arguments of an operator used as an action are evaluated |
| 195 | `irontla-026` |
| 142 | [`irontla-007`](../../findings/irontla/irontla-007.md), partly fixed: integer literals beyond 32 bits are accepted |
| 113 | `irontla-028` |
| 109 | `irontla-027` |
| about 170 | `irontla-029`, `irontla-032`, `irontla-033`; [`irontla-013`](../../findings/irontla/irontla-013.md), [`irontla-014`](../../findings/irontla/irontla-014.md) and [`irontla-017`](../../findings/irontla/irontla-017.md), partly fixed; [`tlc-012`](../../findings/TLC/tlc-012.md) and [`tlc-015`](../../findings/TLC/tlc-015.md) |

The first two rows were classified by the error message, and `irontla-009` by replacing the unused
arguments and rerunning. The last row was not matched entry by entry; about 50 of its entries were reduced.

### 1.2. Crashes of TLC (5,587 entries)

TLC exits 255 on 5,585 entries and times out on 2, known performance limits. `script/triager.py` files
2,632 under [`tlc-010`](../../findings/TLC/tlc-010.md), 1,786 under
[`tlc-009`](../../findings/TLC/tlc-009.md), 863 under [`tlc-002`](../../findings/TLC/tlc-002.md) and 8
under others. The 298 `NEW` ones are temporal formulas outside the forms that TLC supports, but for
`6b0e894f`, which fails in a Java override.

All were rerun without the property. TLC then exits 75 on 1,828, passes on 1,486, finds a counterexample
on 1,439 and still exits 255 on 834, most of them `tlc-002`.

IronTLA `v1.0.11` reports an error on 3,782, a counterexample on 1,390 and passes on 413:

- An error with exit 75 where TLC exits 255 is not filed, as in earlier reports.
- The counterexamples are mostly violated invariants, where TLC first evaluates the property on the same
  state (`irontla-013`).
- On 296 of the 413 passes IronTLA prints an evaluation error and exits 0, `irontla-034`. The other
  117 were only sampled: errors in a fairness condition that IronTLA does not print, constant formulas in a
  model without initial states, and temporal formulas that only TLC rejects.

## Status of the older findings on v1.0.11

With all their regression tests on `v1.0.11`, [`irontla-001`](../../findings/irontla/irontla-001.md) to
`irontla-004`, `irontla-006`, [`irontla-008`](../../findings/irontla/irontla-008.md),
[`irontla-011`](../../findings/irontla/irontla-011.md),
[`irontla-012`](../../findings/irontla/irontla-012.md),
[`irontla-015`](../../findings/irontla/irontla-015.md) and
[`irontla-020`](../../findings/irontla/irontla-020.md) to
[`irontla-024`](../../findings/irontla/irontla-024.md) agree with TLC. So do the listed rows of
`irontla-005`, but not other nested forms. `irontla-007`, `irontla-009`,
[`irontla-010`](../../findings/irontla/irontla-010.md) (in `Init`), `irontla-013`, `irontla-014` and
[`irontla-018`](../../findings/irontla/irontla-018.md) still fail on some rows. `irontla-002` still
reproduces if the state-level part is under an operator name, `\A` or `IF`. The findings stay open, since
`checkers/irontla` pins `v1.0.1`.

## Follow-ups

- **Upgrade the pin** to `v1.0.11` or later, close the fixed findings, and record the regression suite with
  it. The recorded results of IronTLA are those of `5b91dac`, older than the pin, and do not show the defects
  that only `v1.0.11` has.
- **Generate `Next` without the stuttering disjunct** in some modules. No campaign can find
  `irontla-025` now.
- **Generate infinite sets in `Init`** more often; `irontla-035` came from 3 entries.

## Method

- **Reruns.** 35,558 entries were rendered with FuzzTLA `2fed2430` (the generator is the same at `e7a6da78`)
  and rerun with the campaign's options, each in a memory limit. TLC reproduced every stored verdict.
- **Fix commits.** IronTLA was built at each of the 29 commits from `v1.0.1` to `v1.0.11`.
- **Versions.** TLC `7c00e6c` (`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on
  OpenJDK 25.0.5.1; IronTLA `v1.0.1` (`99ab9899513f99fb6b4868e0c9e349e5951b3c3d`) and `v1.0.11`
  (`7895464e6f9dfe5fe926a0d4d2037859cd41e2f2`), static x86-64 builds with LLVM 18.1.3 on aarch64 Linux.
  Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `e7a6da78`.
