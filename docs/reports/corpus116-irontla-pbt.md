# corpus116-irontla: a pbt campaign of TLC against Manyan v0.30.1

This report covers corpus116-irontla, a `pbt` campaign of `module` entries with 258,051 entry files.
**Despite its name, the campaign did not run IronTLA.** Its `config.toml` has
`name = "Manyan"` and `executable = "tools/manyan"` under `[generic]`, `tools/VERSION` says
`v0.30.1`, commit `2b31769`, and the binary is Manyan's. The corpus says nothing about IronTLA, and
an IronTLA campaign still has to be run.

The reference is TLC `7c00e6c`, with `errors = "exact"`. "Known" means recorded in
[`findings/`](../../findings/) or [`conformance/`](../../conformance/) at FuzzTLA `2fed2430`. Manyan
results were rerun on `v0.30.1` (`2b31769`), `v0.31.0` (`0d4916a`, the version FuzzTLA pins) and
`8f16d2d` (0.33.0, the head of `main` on 2026-12-21).

## Summary

| Finding | State | Entries | Defect |
| --- | --- | ---: | --- |
| [`tlc-029`](../../findings/TLC/tlc-029.md) | open | 1,179 | TLC exits 255 instead of 75 for an error in `Next` when the liveness check fails on the same state |
| [`tlc-030`](../../findings/TLC/tlc-030.md) | open | 4 | A standard-module error in the domain of a property `\A q \in S : P` escapes before the search, exit 255 |
| [`manyan-037`](../../findings/manyan/manyan-037.md) | open | 3 | Exit 75 or 255 where TLC exits the other, after an error in `Next` with a fairness condition as the property |
| [`manyan-038`](../../findings/manyan/manyan-038.md) | open | 1 | A property conjunct that an operator defines as a constant `FALSE` is reported as violated; TLC rejects it |
| [`manyan-039`](../../findings/manyan/manyan-039.md) | open | 5 | An evaluation error is missed when a fold's result is applied at once, and the model can pass |
| [`manyan-040`](../../findings/manyan/manyan-040.md) | open | 1 | Exit 255 instead of 75 for a standard-module error in the argument of a chained application |
| [`manyan-041`](../../findings/manyan/manyan-041.md) | closed | 33 | Exit 75 instead of 255 for a standard-module error after a successor, with a liveness property; fixed in `v0.32.0` |

- `manyan-039` is the most serious: Manyan reports success where TLC reports an error.
- `tlc-029` settles the question that the reports on
  [corpus114-manyan](corpus114-manyan-pbt.md) and [corpus115-manyan](corpus115-manyan-mt.md) left
  open about TLC's exit status after an error in `Next`.
- No new conformance issue was found.

## 1. Outcomes

| TLC | Manyan | Entries |
| --- | --- | ---: |
| error (75) | error (75) | 98,771 |
| pass | pass | 60,287 |
| counterexample | counterexample | 55,183 |
| rejected (150, 151) | rejected (150, 151) | 28,661 |
| 150, 151 | 75 | 13 |
| 75 | 150, 151 | 5 |
| crash | crash | 5,716 |
| crash | other | 1,294 |
| error (75) | crash | 10 |
| any | other verdict (`aggregator-fail`) | 30 |

A crash is any exit status outside the ones listed, in most cases 255 after a reported error. 30
entries failed in SANY: 27 on label parameters and 3 on the level of an operator argument, both
known limits of the generated code.

### 1.1. Verdict deviations (30 aggregator entries)

All 30 reproduce on `v0.30.1`.

- 27 give TLC's status on `v0.31.0`. All of them change with `93b42f5b`, which makes TLC's answers
  the default and moves TLA+'s behind `-strict`. They were not matched one by one with findings.
- `bda8aae4` and `eb27e475`, a property that is a constant `FALSE` under a quantifier
  ([`constant-property-tlc-rejects`](../../conformance/constant-property-tlc-rejects.md)), agree
  from `e4283e46` on, released in `v0.32.0`.
- `edd6add9` still deviates: TLC stops with "the identifier step is either undefined or not an
  operator", [`tlc-015`](../../findings/TLC/tlc-015.md), and Manyan checks the property.

### 1.2. Crashes of Manyan alone (10 entries)

| Entries | Cause |
| --- | --- |
| `2adec9c8`, `7ef37921`, `b209897c` | `manyan-037` |
| `69da9aad` | Probably `manyan-037`; not fully reduced |
| `06129ad3` | `manyan-040` |
| `40a5db00`, `d819c020` | Segmentation faults, fixed by `cc0a3a00`, the fix of [`manyan-032`](../../findings/manyan/manyan-032.md) and [`manyan-034`](../../findings/manyan/manyan-034.md) |
| `fa47a2e6`, `6576e1c4` | Exit 255 for 75; agree since `93b42f5b` |
| `694f5e87` | Exit 255 for 75, with the shape of [`tlc-026`](../../findings/TLC/tlc-026.md); agrees since `e4283e46` |

### 1.3. Other deviations in the exit status (1,312 entries)

These are the 1,294 crashes of TLC alone and the 18 entries where one tool exits 75 and the other
150 or 151. 1,292 of them have TLC exit 255; each of those was also rerun without its property.

- **1,179** are `tlc-029`: without the property, TLC exits 75 with the same first error.
- **4** are `tlc-030`: `1822c5e1`, `814216b6`, `9c8d1dc8` and `e5f805da`.
- **3**, `74b0e2de`, `b71a5506` and `fa0e4a24`, are not reduced. Their property is a formula `P ~> FALSE`
  over folds. TLC fails before the search, exit 255, as in [`tlc-009`](../../findings/TLC/tlc-009.md);
  Manyan reaches the search and exits 75. Simple forms of `P` agree.
- **33** are `manyan-041`.
- **5** are `manyan-039`, and **1**, `dc2586b3`, is `manyan-038`.
- **56** fail in the property before TLC reaches the error in `Next`. They agree on `8f16d2d`.
- `a35195f0` and `b2eb8cab` time out in TLC only, known TLC performance limits. `485309d8` has a
  temporal formula of a form TLC does not support, and `21fe8259` runs out of memory in TLC.
  `644fb098` was noted, and not filed, in the
  corpus115 report.
- All others agree on `8f16d2d`; they were not matched one by one with findings.

### 1.4. Crashes of both tools (5,716 entries)

Both tools print the same first error on 5,332 entries. Of the 384 others, 114 were sampled and rerun:
TLC, `v0.30.1` and `8f16d2d` all exit 255 on them.

Over all 7,010 crashes of TLC, `script/triager.py` finds 3,699 `tlc-010`, 2,124 `tlc-009`, 923
`tlc-002`, 2 `tlc-012` and 2 `tlc-performance-002`, and leaves 260 `NEW`. The 1,179 entries of
`tlc-029` are counted there under the finding whose first error they share. Of the `NEW` entries, 258
are temporal formulas outside the forms TLC supports, `21fe8259` runs out of memory, and `f94f4465`
fails in a Java override.

## 2. Cross-check

The 61 regression tests of the seven findings were recorded on every pinned generic checker, at the
revisions of `regression-tests/checkers.yaml`. Leads that were not filed, since the pins are older
than the latest releases:

- **`manyan-037`, `manyan-040`.** tlx 0.3.0 and WarpSpec also exit 255 where TLC exits 75, or exit 1.
- **`manyan-038`.** IronTLA passes or reports a counterexample; its handling of constant properties is
  [`irontla-006`](../../findings/irontla/irontla-006.md).
- **`manyan-039`.** ttla passes on five rows and tlx on one where TLC reports the error.

## Follow-ups

- **Run IronTLA.** Rename this corpus or its successor, and check `config.toml` before the start.
- **Reduce** `69da9aad` and the three `P ~> FALSE` entries of §1.3.
- **Rerun the leads of §2** on the latest releases of tlx, ttla and WarpSpec.
- **Triager.** `script/triager.py` has no rule for `tlc-029`: an error in `Next` with exit 255 is
  filed by its first error.
- **Upgrade the pin.** FuzzTLA pins Manyan `v0.31.0`; `v0.32.0` and later fix `manyan-041`.

## Method

- **Counts.** From the stages of every envelope, through `fuzztla export-db`.
- **Reruns.** All 40 aggregator deviations and Manyan-only crashes, all 1,312 deviations of §1.3 and
  the sample of §1.4 were rendered with FuzzTLA `2fed2430` and rerun with the campaign's options, each
  run in a 3 GB memory limit. Manyan was built on aarch64 Linux; the campaign ran the x86-64 build.
- **Fix commits.** Found by building Manyan at commits between `v0.30.1` and `8f16d2d`.
- **Versions.** TLC `7c00e6c` (`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on
  OpenJDK 25.0.5.1; Manyan `v0.30.1` (`2b31769dbc86ae6edd67c404c53195c6cbb8441a`). Apalache (`0.63.0`,
  `67b8ec69`) is not involved. FuzzTLA `2fed2430`.
