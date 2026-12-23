# Cross-check of the generic checkers' findings

Every finding of a TLC-compatible generic checker ([ADR 0033](../decisions/0033-generic-checker.md))
comes with a reproduction: a small module on which the checker and TLC disagree. This report runs
each reproduction on every other generic checker and on TLC, to find the defects that one checker
shares with another but that no campaign of its own has shown. It covers Manyan, tlx, ttla,
everystate, IronTLA, tla-rs and WarpSpec, run at the head of their main branches on 2026-12-18.

The cross-check filed 31 findings, all open, besides the three Manyan findings `manyan-027` to
`manyan-029` that [corpus114-manyan](corpus114-manyan-pbt.md) filed from the first, Manyan-only
pass. Every other difference is a finding of the checker itself, a known upstream issue, or TLC's own
exit status.

A second pass on 2026-12-21 ran the regression tests of the findings filed since,
`manyan-030` to `manyan-036`, on every checker's head and filed 8 more findings (§5).
A third pass on 2026-12-22 ran the variants of `irontla-025` to `irontla-035` and filed 7 more (§6). Tests
added on the same day for partly fixed IronTLA findings led to 4 more (§6.1), and those of `irontla-036` to `irontla-039` to another 4 (§6.2).
A fourth pass on the same day ran the tests of `tlx-028` to `tlx-031` and filed 1 more (§7).
A fifth pass on 2026-12-23 ran the whole suite on the newly pinned versions, closed 46 findings and filed 20 more (§8).
A sixth pass later that day ran the whole suite on the upstream heads that had moved since those pins and filed 3 more (§9).
Moving the ttla pin to that head then closed 9 findings (§9.1).
A seventh pass after rebasing on the Manyan `v0.35.0` pin ran the three heads that had moved again and filed no new findings (§10).

## Summary

| Checker | Version | Reproductions that differ from TLC | New findings |
| --- | --- | ---: | --- |
| Manyan | `5d72daf` (0.30.0) | 4 | none; [`manyan-022`](../../findings/manyan/manyan-022.md), [`manyan-027`](../../findings/manyan/manyan-027.md) to [`manyan-029`](../../findings/manyan/manyan-029.md) were filed with corpus114-manyan |
| tlx | `e290dd5` (0.3.2) | 12 | [`tlx-018`](../../findings/tlx/tlx-018.md) to [`tlx-024`](../../findings/tlx/tlx-024.md) |
| ttla | `9185c14` (0.14.0) | 5 | [`ttla-018`](../../findings/ttla/ttla-018.md), [`ttla-019`](../../findings/ttla/ttla-019.md) |
| everystate | `dd2f6fb` (0.4.13) | 10 | [`everystate-010`](../../findings/everystate/everystate-010.md) to [`everystate-013`](../../findings/everystate/everystate-013.md) |
| WarpSpec | `22207ce` (0.5.0) | 8 | [`warpspec-013`](../../findings/warpspec/warpspec-013.md) to [`warpspec-017`](../../findings/warpspec/warpspec-017.md) |
| IronTLA | `84fb49a` (1.0.6) | 50 | [`irontla-016`](../../findings/irontla/irontla-016.md) to [`irontla-022`](../../findings/irontla/irontla-022.md) |
| tla-rs | `ddadc76` | 47 | [`tla-rs-014`](../../findings/tla-rs/tla-rs-014.md) to [`tla-rs-019`](../../findings/tla-rs/tla-rs-019.md); [`tla-rs-005`](../../findings/tla-rs/tla-rs-005.md) amended |

Some shapes recur across checkers:
- **A labelled `[]P` property checked as an invariant**, where TLC's classification takes the label
  as a temporal formula ([`warpspec-007`](../../findings/warpspec/warpspec-007.md)): tlx,
  everystate, IronTLA and tla-rs.
- **A labelled constant `FALSE` property part rejected as trivially false**, where TLC checks it
  ([`tlc-028`](../../findings/TLC/tlc-028.md)): tlx and everystate, and Manyan until v0.29.2.
- **`SUBSET S` in an `\E` bound built as a whole set**, where TLC enumerates it lazily: tlx,
  IronTLA, tla-rs, Manyan and ttla ([`ttla-017`](../../findings/ttla/ttla-017.md)), each with its own size limit.
- **A variant written in the domain of an applied function**, which TLC keeps lazy under
  `KeepLazy` ([`manyan-022`](../../findings/manyan/manyan-022.md)): ttla, WarpSpec, tla-rs and
  IronTLA, each in different contexts.
- **`<<A>>_v` evaluating `A` on stuttering steps**
  ([`everystate-003`](../../findings/everystate/everystate-003.md)): tlx and ttla.

## 1. Method

- **Reproductions.** The `## Reproduction` section of each of the 112 findings of the seven
  checkers was extracted: every ```` ```tla ```` block, named by its `MODULE` header, and every
  configuration block, named by the nearest preceding `Name.cfg`. `manyan-001` has its
  configuration in a shell comment and `manyan-007` a generator script; both were written out by
  hand. `manyan-002` checks a module without a specification under `-lint` and was skipped. 112
  modules came from the 111 findings that remain, `ttla-012` with two.
- **Runs.** Each module ran on TLC `7c00e6c` (tlaplus/tlaplus
  `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`) with `-workers 1 -deadlock`, with FuzzTLA's
  `Variants.tla`, `Apalache.tla` and `RecursionTLC.tla` in the directory, and on every checker but
  its own, with the arguments of `generic/<checker>.toml`, a 120 s limit (300 s for WarpSpec) and no
  memory limit. WarpSpec's configuration got `CHECK_DEADLOCK FALSE`, as its preset adds. tla-rs ran
  with `--symbolic-integers` in this matrix; its findings ran with the preset's arguments.
- **Versions.** Manyan `5d72daf440032b6fea2c8f77c6d95f052051da62`, tlx
  `e290dd5d597ce384d099fb4fd672c4fcc625f460`, ttla `9185c1454ba6e29b47790460faca85bc01e139a1`
  (the aarch64 release binary of 0.14.0; `main` adds documentation only), everystate
  `dd2f6fb87f67991d9ce7bbaa52d88c33b7273b4e`, IronTLA `84fb49aaed28d91351c79fed0c5fe3c4c016cb4a`
  (the static x86-64 build; the pinned v0.17.1 `5b91dac` gives the same exit status on every
  reproduction of the other checkers), tla-rs `ddadc76ad31db8bb522819be0ab6a232f83c281a` and WarpSpec
  `22207ce566c6d890d528d105a4d1439d75a6cd39`, built with the `make <checker>-build` targets on
  aarch64 Linux. FuzzTLA `b5e72e3a`.
- **Comparison.** A reproduction differs when the checker's exit status differs from TLC's, with
  FuzzTLA's failure classes: 75 and 76 count as one evaluation error, 150 and 151 as one parse or
  semantic error.
- **Attribution.** Each difference was read and assigned to a finding of the checker, a known
  upstream issue (the trackers of all seven were searched on 2026-12-18), one of TLC's own
  defects, or a new finding. A new finding repeats the source finding's variant rows on the
  checker; every exit status in it comes from a run.

## 2. Differences by checker

#### Manyan

| Reproduction of | TLC | Manyan | Attribution |
| --- | --- | --- | --- |
| [`tla-rs-009`](../../findings/tla-rs/tla-rs-009.md) | 75 | 0 | [`manyan-027`](../../findings/manyan/manyan-027.md) |
| [`tlx-014`](../../findings/tlx/tlx-014.md) | 0 | 75 | [`manyan-022`](../../findings/manyan/manyan-022.md) |
| [`ttla-014`](../../findings/ttla/ttla-014.md) | 12 | 75 | [`manyan-028`](../../findings/manyan/manyan-028.md) |
| [`ttla-017`](../../findings/ttla/ttla-017.md) | 12 | 75 | [`manyan-029`](../../findings/manyan/manyan-029.md) |

#### tlx

| Reproduction of | TLC | tlx | Attribution |
| --- | --- | --- | --- |
| [`everystate-002`](../../findings/everystate/everystate-002.md) | 0 | 255 | [`tlx-018`](../../findings/tlx/tlx-018.md), new |
| [`everystate-003`](../../findings/everystate/everystate-003.md) | 0 | 255 | [`tlx-019`](../../findings/tlx/tlx-019.md), new |
| [`everystate-005`](../../findings/everystate/everystate-005.md) | 75 | 255 | [`tlc-026`](../../findings/TLC/tlc-026.md): TLC's replay; tlx exits 255 as TLC does without the replay |
| [`manyan-017`](../../findings/manyan/manyan-017.md) | 0 | 255 | [`tlx-018`](../../findings/tlx/tlx-018.md) |
| [`manyan-019`](../../findings/manyan/manyan-019.md) | 75 | 255 | [`tlx-020`](../../findings/tlx/tlx-020.md), new |
| [`manyan-025`](../../findings/manyan/manyan-025.md) | 13 | 151 | [`tlx-021`](../../findings/tlx/tlx-021.md), new |
| [`manyan-029`](../../findings/manyan/manyan-029.md) | 12 | 137 | [`tlx-022`](../../findings/tlx/tlx-022.md), new |
| [`tla-rs-011`](../../findings/tla-rs/tla-rs-011.md) | 0 | 255 | [`tlx-018`](../../findings/tlx/tlx-018.md) |
| [`ttla-005`](../../findings/ttla/ttla-005.md) | 75 | 255 | [`tlc-026`](../../findings/TLC/tlc-026.md) |
| [`ttla-012`](../../findings/ttla/ttla-012.md) | 75 | 255 | [`tlx-024`](../../findings/tlx/tlx-024.md), new |
| [`ttla-017`](../../findings/ttla/ttla-017.md) | 12 | 137 | [`tlx-022`](../../findings/tlx/tlx-022.md) |
| [`warpspec-007`](../../findings/warpspec/warpspec-007.md) | 75 | 12 | [`tlx-023`](../../findings/tlx/tlx-023.md), new |

#### ttla

| Reproduction of | TLC | ttla | Attribution |
| --- | --- | --- | --- |
| [`everystate-003`](../../findings/everystate/everystate-003.md) | 0 | 75 | [`ttla-019`](../../findings/ttla/ttla-019.md), new |
| [`irontla-013`](../../findings/irontla/irontla-013.md) | 255 | 75 | TLC's exit 255 ([`tlc-010`](../../findings/TLC/tlc-010.md)); ttla reports the same error with 75 |
| [`manyan-022`](../../findings/manyan/manyan-022.md) | 0 | 75 | [`ttla-018`](../../findings/ttla/ttla-018.md), new |
| [`manyan-029`](../../findings/manyan/manyan-029.md) | 12 | 137 | [`ttla-017`](../../findings/ttla/ttla-017.md), the same module |
| [`warpspec-008`](../../findings/warpspec/warpspec-008.md) | 255 | 75 | TLC's exit 255 ([`tlc-009`](../../findings/TLC/tlc-009.md)); ttla reports the same error with 75 |

#### everystate

| Reproduction of | TLC | everystate | Attribution |
| --- | --- | --- | --- |
| [`manyan-012`](../../findings/manyan/manyan-012.md) | 75 | 0 | [`everystate-007`](../../findings/everystate/everystate-007.md) |
| [`manyan-015`](../../findings/manyan/manyan-015.md) | 0 | 255 | [`everystate-012`](../../findings/everystate/everystate-012.md), new |
| [`manyan-025`](../../findings/manyan/manyan-025.md) | 13 | 151 | [`everystate-013`](../../findings/everystate/everystate-013.md), new |
| [`tla-rs-010`](../../findings/tla-rs/tla-rs-010.md) | 0 | 75 | [`everystate-007`](../../findings/everystate/everystate-007.md) |
| [`ttla-005`](../../findings/ttla/ttla-005.md) | 75 | 12 | [`everystate-005`](../../findings/everystate/everystate-005.md) |
| [`ttla-006`](../../findings/ttla/ttla-006.md) | 0 | 75 | [`everystate-007`](../../findings/everystate/everystate-007.md) |
| [`ttla-015`](../../findings/ttla/ttla-015.md) | 0 | 75 | [`everystate-007`](../../findings/everystate/everystate-007.md), its `ENABLED` case |
| [`warpspec-003`](../../findings/warpspec/warpspec-003.md) | 0 | 75 | [`everystate-007`](../../findings/everystate/everystate-007.md) |
| [`warpspec-007`](../../findings/warpspec/warpspec-007.md) | 75 | 12 | [`everystate-010`](../../findings/everystate/everystate-010.md), new |
| [`warpspec-008`](../../findings/warpspec/warpspec-008.md) | 255 | 0 | [`everystate-011`](../../findings/everystate/everystate-011.md), new |

#### WarpSpec

| Reproduction of | TLC | WarpSpec | Attribution |
| --- | --- | --- | --- |
| [`manyan-009`](../../findings/manyan/manyan-009.md) | 0 | 255 | [`warpspec-013`](../../findings/warpspec/warpspec-013.md), new |
| [`manyan-015`](../../findings/manyan/manyan-015.md) | 0 | 255 | [`warpspec-014`](../../findings/warpspec/warpspec-014.md), new |
| [`manyan-016`](../../findings/manyan/manyan-016.md) | 12 | 255 | [`warpspec-015`](../../findings/warpspec/warpspec-015.md), new |
| [`manyan-022`](../../findings/manyan/manyan-022.md) | 0 | 75 | [`warpspec-016`](../../findings/warpspec/warpspec-016.md), new |
| [`tla-rs-008`](../../findings/tla-rs/tla-rs-008.md) | 0 | 255 | [`warpspec-015`](../../findings/warpspec/warpspec-015.md) |
| [`tlx-011`](../../findings/tlx/tlx-011.md) | 151 | 13 | [`warpspec-017`](../../findings/warpspec/warpspec-017.md), new |
| [`tlx-017`](../../findings/tlx/tlx-017.md) | 12 | 255 | [`warpspec-013`](../../findings/warpspec/warpspec-013.md) |
| [`ttla-012`](../../findings/ttla/ttla-012.md) | 75 | 255 | TLC's error with exit 255 instead of 75; not filed (§3) |

#### IronTLA

| Reproduction of | TLC | IronTLA | Attribution |
| --- | --- | --- | --- |
| [`everystate-001`](../../findings/everystate/everystate-001.md) | 0 | 75 | [`irontla-021`](../../findings/irontla/irontla-021.md), new |
| [`everystate-002`](../../findings/everystate/everystate-002.md) | 0 | 75 | [`irontla-005`](../../findings/irontla/irontla-005.md) |
| [`everystate-003`](../../findings/everystate/everystate-003.md) | 0 | 75 | [`irontla-005`](../../findings/irontla/irontla-005.md) |
| [`everystate-009`](../../findings/everystate/everystate-009.md) | 0 | 76 | [`irontla-008`](../../findings/irontla/irontla-008.md) |
| [`manyan-009`](../../findings/manyan/manyan-009.md) | 0 | 75 | [`irontla-005`](../../findings/irontla/irontla-005.md) |
| [`manyan-010`](../../findings/manyan/manyan-010.md) | 13 | 75 | [`irontla-005`](../../findings/irontla/irontla-005.md) |
| [`manyan-011`](../../findings/manyan/manyan-011.md) | 0 | 75 | [`irontla-022`](../../findings/irontla/irontla-022.md), new |
| [`manyan-014`](../../findings/manyan/manyan-014.md) | 13 | 75 | [`irontla-005`](../../findings/irontla/irontla-005.md) |
| [`manyan-015`](../../findings/manyan/manyan-015.md) | 0 | 75 | [`irontla-005`](../../findings/irontla/irontla-005.md) |
| [`manyan-017`](../../findings/manyan/manyan-017.md) | 0 | 75 | [`irontla-005`](../../findings/irontla/irontla-005.md) |
| [`manyan-020`](../../findings/manyan/manyan-020.md) | 0 | 75 | [`irontla-008`](../../findings/irontla/irontla-008.md) |
| [`manyan-025`](../../findings/manyan/manyan-025.md) | 13 | 0 | [`irontla-002`](../../findings/irontla/irontla-002.md) |
| [`manyan-027`](../../findings/manyan/manyan-027.md) | 75 | 0 | [`irontla-016`](../../findings/irontla/irontla-016.md), new |
| [`manyan-028`](../../findings/manyan/manyan-028.md) | 12 | 75 | [`irontla-013`](../../findings/irontla/irontla-013.md) |
| [`manyan-029`](../../findings/manyan/manyan-029.md) | 12 | 75 | [`irontla-020`](../../findings/irontla/irontla-020.md), new |
| [`tla-rs-002`](../../findings/tla-rs/tla-rs-002.md) | 0 | 75 | [`irontla-003`](../../findings/irontla/irontla-003.md) |
| [`tla-rs-004`](../../findings/tla-rs/tla-rs-004.md) | 75 | 0 | [`irontla-007`](../../findings/irontla/irontla-007.md) |
| [`tla-rs-005`](../../findings/tla-rs/tla-rs-005.md) | 75 | 0 | [`irontla-012`](../../findings/irontla/irontla-012.md) |
| [`tla-rs-006`](../../findings/tla-rs/tla-rs-006.md) | 0 | 75 | [`irontla-017`](../../findings/irontla/irontla-017.md), new |
| [`tla-rs-009`](../../findings/tla-rs/tla-rs-009.md) | 75 | 0 | [`irontla-016`](../../findings/irontla/irontla-016.md) |
| [`tla-rs-010`](../../findings/tla-rs/tla-rs-010.md) | 0 | 76 | [`irontla-018`](../../findings/irontla/irontla-018.md), new |
| [`tla-rs-011`](../../findings/tla-rs/tla-rs-011.md) | 0 | 75 | [`irontla-005`](../../findings/irontla/irontla-005.md) |
| [`tla-rs-012`](../../findings/tla-rs/tla-rs-012.md) | 0 | 76 | [`irontla-003`](../../findings/irontla/irontla-003.md) |
| [`tla-rs-013`](../../findings/tla-rs/tla-rs-013.md) | 0 | 75 | [`irontla-008`](../../findings/irontla/irontla-008.md) |
| [`tlx-003`](../../findings/tlx/tlx-003.md) | 0 | 150 | extends `Apalache`, which `generic/irontla.toml` leaves out |
| [`tlx-004`](../../findings/tlx/tlx-004.md) | 75 | 150 | extends `Apalache`, which `generic/irontla.toml` leaves out |
| [`tlx-005`](../../findings/tlx/tlx-005.md) | 151 | 0 | [`irontla-002`](../../findings/irontla/irontla-002.md) |
| [`tlx-006`](../../findings/tlx/tlx-006.md) | 0 | 75 | [`irontla-017`](../../findings/irontla/irontla-017.md) |
| [`tlx-008`](../../findings/tlx/tlx-008.md) | 12 | 75 | [`irontla-003`](../../findings/irontla/irontla-003.md) |
| [`tlx-009`](../../findings/tlx/tlx-009.md) | 0 | 75 | [`irontla-008`](../../findings/irontla/irontla-008.md) |
| [`tlx-011`](../../findings/tlx/tlx-011.md) | 151 | 0 | [`irontla-002`](../../findings/irontla/irontla-002.md) |
| [`tlx-014`](../../findings/tlx/tlx-014.md) | 0 | 75 | [`irontla-018`](../../findings/irontla/irontla-018.md) |
| [`tlx-015`](../../findings/tlx/tlx-015.md) | 12 | 150 | extends `Apalache`, which `generic/irontla.toml` leaves out |
| [`ttla-002`](../../findings/ttla/ttla-002.md) | 13 | 0 | [`irontla-002`](../../findings/irontla/irontla-002.md) |
| [`ttla-003`](../../findings/ttla/ttla-003.md) | 0 | 150 | extends `Apalache`, which `generic/irontla.toml` leaves out |
| [`ttla-005`](../../findings/ttla/ttla-005.md) | 75 | 12 | [`irontla-013`](../../findings/irontla/irontla-013.md) |
| [`ttla-006`](../../findings/ttla/ttla-006.md) | 0 | 76 | [`irontla-018`](../../findings/irontla/irontla-018.md) |
| [`ttla-007`](../../findings/ttla/ttla-007.md) | 0 | 76 | [`irontla-008`](../../findings/irontla/irontla-008.md) |
| [`ttla-008`](../../findings/ttla/ttla-008.md) | 77 | 0 | [`irontla-006`](../../findings/irontla/irontla-006.md) |
| [`ttla-011`](../../findings/ttla/ttla-011.md) | 0 | 75 | [`irontla-005`](../../findings/irontla/irontla-005.md) |
| [`ttla-013`](../../findings/ttla/ttla-013.md) | 75 | 0 | [`irontla-012`](../../findings/irontla/irontla-012.md) |
| [`ttla-014`](../../findings/ttla/ttla-014.md) | 12 | 75 | [`irontla-013`](../../findings/irontla/irontla-013.md) |
| [`ttla-015`](../../findings/ttla/ttla-015.md) | 0 | 76 | [`irontla-003`](../../findings/irontla/irontla-003.md) |
| [`ttla-016`](../../findings/ttla/ttla-016.md) | 77 | 0 | [`irontla-006`](../../findings/irontla/irontla-006.md) |
| [`ttla-017`](../../findings/ttla/ttla-017.md) | 12 | 75 | [`irontla-020`](../../findings/irontla/irontla-020.md) |
| [`warpspec-003`](../../findings/warpspec/warpspec-003.md) | 0 | 75 | [`irontla-018`](../../findings/irontla/irontla-018.md) |
| [`warpspec-007`](../../findings/warpspec/warpspec-007.md) | 75 | 12 | [`irontla-019`](../../findings/irontla/irontla-019.md), new |
| [`warpspec-008`](../../findings/warpspec/warpspec-008.md) | 255 | 75 | [`irontla-005`](../../findings/irontla/irontla-005.md) |
| [`warpspec-010`](../../findings/warpspec/warpspec-010.md) | 151 | 12 | [`irontla-006`](../../findings/irontla/irontla-006.md) |
| [`warpspec-011`](../../findings/warpspec/warpspec-011.md) | 0 | 75 | [`irontla-018`](../../findings/irontla/irontla-018.md) |

#### tla-rs

| Reproduction of | TLC | tla-rs | Attribution |
| --- | --- | --- | --- |
| [`everystate-002`](../../findings/everystate/everystate-002.md) | 0 | 255 | [`tla-rs-011`](../../findings/tla-rs/tla-rs-011.md) |
| [`everystate-005`](../../findings/everystate/everystate-005.md) | 75 | 255 | [`tlc-026`](../../findings/TLC/tlc-026.md): TLC's replay |
| [`everystate-007`](../../findings/everystate/everystate-007.md) | 75 | 0 | [`tla-rs-010`](../../findings/tla-rs/tla-rs-010.md) |
| [`everystate-009`](../../findings/everystate/everystate-009.md) | 0 | 75 | only with `--symbolic-integers`; the preset agrees with TLC (§3) |
| [`irontla-006`](../../findings/irontla/irontla-006.md) | 151 | 12 | fabracht/tla-rs#438 |
| [`irontla-007`](../../findings/irontla/irontla-007.md) | 75 | 0 | [`tla-rs-004`](../../findings/tla-rs/tla-rs-004.md) |
| [`irontla-008`](../../findings/irontla/irontla-008.md) | 0 | 75 | only with `--symbolic-integers`; the preset agrees with TLC (§3) |
| [`irontla-012`](../../findings/irontla/irontla-012.md) | 75 | 0 | [`tla-rs-005`](../../findings/tla-rs/tla-rs-005.md) |
| [`irontla-013`](../../findings/irontla/irontla-013.md) | 255 | 12 | fabracht/tla-rs#435 |
| [`manyan-004`](../../findings/manyan/manyan-004.md) | 0 | 75 | [`tla-rs-001`](../../findings/tla-rs/tla-rs-001.md) |
| [`manyan-012`](../../findings/manyan/manyan-012.md) | 75 | 0 | [`tla-rs-010`](../../findings/tla-rs/tla-rs-010.md) |
| [`manyan-017`](../../findings/manyan/manyan-017.md) | 0 | 255 | [`tla-rs-011`](../../findings/tla-rs/tla-rs-011.md) |
| [`manyan-020`](../../findings/manyan/manyan-020.md) | 0 | 75 | [`tla-rs-014`](../../findings/tla-rs/tla-rs-014.md), new |
| [`manyan-021`](../../findings/manyan/manyan-021.md) | 0 | 255 | [`tla-rs-005`](../../findings/tla-rs/tla-rs-005.md), the subscript (amended) |
| [`manyan-022`](../../findings/manyan/manyan-022.md) | 0 | 75 | [`tla-rs-015`](../../findings/tla-rs/tla-rs-015.md), new |
| [`manyan-023`](../../findings/manyan/manyan-023.md) | 75 | 0 | fabracht/tla-rs#342 |
| [`manyan-027`](../../findings/manyan/manyan-027.md) | 75 | 0 | [`tla-rs-009`](../../findings/tla-rs/tla-rs-009.md) |
| [`manyan-028`](../../findings/manyan/manyan-028.md) | 12 | 75 | fabracht/tla-rs#435 |
| [`manyan-029`](../../findings/manyan/manyan-029.md) | 12 | 75 | [`tla-rs-017`](../../findings/tla-rs/tla-rs-017.md), new |
| [`tlx-001`](../../findings/tlx/tlx-001.md) | 0 | 255 | fabracht/tla-rs#429 |
| [`tlx-002`](../../findings/tlx/tlx-002.md) | 0 | 75 | [`tla-rs-002`](../../findings/tla-rs/tla-rs-002.md) |
| [`tlx-005`](../../findings/tlx/tlx-005.md) | 151 | 13 | [`tla-rs-019`](../../findings/tla-rs/tla-rs-019.md), new |
| [`tlx-006`](../../findings/tlx/tlx-006.md) | 0 | 255 | [`tla-rs-006`](../../findings/tla-rs/tla-rs-006.md) |
| [`tlx-008`](../../findings/tlx/tlx-008.md) | 12 | 75 | [`tla-rs-016`](../../findings/tla-rs/tla-rs-016.md), new |
| [`tlx-009`](../../findings/tlx/tlx-009.md) | 0 | 75 | only with `--symbolic-integers`; the preset agrees with TLC (§3) |
| [`tlx-011`](../../findings/tlx/tlx-011.md) | 151 | 13 | [`tla-rs-019`](../../findings/tla-rs/tla-rs-019.md) |
| [`tlx-012`](../../findings/tlx/tlx-012.md) | 0 | 255 | fabracht/tla-rs#424 |
| [`tlx-014`](../../findings/tlx/tlx-014.md) | 0 | 75 | [`tla-rs-015`](../../findings/tla-rs/tla-rs-015.md) |
| [`tlx-016`](../../findings/tlx/tlx-016.md) | 0 | 255 | fabracht/tla-rs#424 |
| [`ttla-004`](../../findings/ttla/ttla-004.md) | 75 | 0 | fabracht/tla-rs#342 |
| [`ttla-005`](../../findings/ttla/ttla-005.md) | 75 | 12 | fabracht/tla-rs#435 |
| [`ttla-006`](../../findings/ttla/ttla-006.md) | 0 | 75 | [`tla-rs-010`](../../findings/tla-rs/tla-rs-010.md) |
| [`ttla-008`](../../findings/ttla/ttla-008.md) | 77 | 0 | fabracht/tla-rs#439 |
| [`ttla-010`](../../findings/ttla/ttla-010.md) | 12 | 75 | fabracht/tla-rs#566 |
| [`ttla-011`](../../findings/ttla/ttla-011.md) | 0 | 12 | the `Inv`/`TypeOK` naming convention (§3) |
| [`ttla-012`](../../findings/ttla/ttla-012.md) | 75 | 150 | fabracht/tla-rs#401 |
| [`ttla-013`](../../findings/ttla/ttla-013.md) | 75 | 0 | [`tla-rs-005`](../../findings/tla-rs/tla-rs-005.md) |
| [`ttla-014`](../../findings/ttla/ttla-014.md) | 12 | 75 | fabracht/tla-rs#435 |
| [`ttla-015`](../../findings/ttla/ttla-015.md) | 0 | 75 | [`tla-rs-010`](../../findings/tla-rs/tla-rs-010.md) |
| [`ttla-016`](../../findings/ttla/ttla-016.md) | 77 | 0 | fabracht/tla-rs#439 |
| [`ttla-017`](../../findings/ttla/ttla-017.md) | 12 | 75 | [`tla-rs-017`](../../findings/tla-rs/tla-rs-017.md) |
| [`warpspec-003`](../../findings/warpspec/warpspec-003.md) | 0 | 75 | [`tla-rs-010`](../../findings/tla-rs/tla-rs-010.md) |
| [`warpspec-004`](../../findings/warpspec/warpspec-004.md) | 75 | 0 | [`tla-rs-003`](../../findings/tla-rs/tla-rs-003.md) |
| [`warpspec-007`](../../findings/warpspec/warpspec-007.md) | 75 | 12 | [`tla-rs-018`](../../findings/tla-rs/tla-rs-018.md), new |
| [`warpspec-009`](../../findings/warpspec/warpspec-009.md) | 0 | 255 | fabracht/tla-rs#424 |
| [`warpspec-010`](../../findings/warpspec/warpspec-010.md) | 151 | 12 | fabracht/tla-rs#438 |
| [`warpspec-012`](../../findings/warpspec/warpspec-012.md) | 75 | 0 | fabracht/tla-rs#342 |

## 3. Differences not filed

- **TLC's exit status.** Where TLC exits 255 on an evaluation error, the defects
  [`tlc-009`](../../findings/TLC/tlc-009.md), [`tlc-010`](../../findings/TLC/tlc-010.md) and
  [`tlc-002`](../../findings/TLC/tlc-002.md), a checker that reports the same error with exit 75
  is not filed. Where TLC's exit status depends on what its call-stack replay meets
  ([`tlc-026`](../../findings/TLC/tlc-026.md)), a checker that gives TLC's other status is not
  filed either.
- **WarpSpec on `ttla-012`'s `UnionPanic`.** WarpSpec reports TLC's error, the comparison of `{1}`
  with `Nat`, but exits 255 where TLC exits 75. A minor difference in exit status, not filed.
- **tla-rs's naming convention.** With no `INVARIANT` in the configuration, tla-rs checks every
  definition named like `Inv`, `TypeOK` or `NotSolved` as an invariant, and warns that TLC would
  check none of them. On `ttla-011` this reports a violation where TLC passes. The behaviour is
  intended and documented (`src/config.rs`), not filed; it matters to configurations that list
  only a `PROPERTY`.
- **tla-rs's `--symbolic-integers`.** Three reproductions fail only with the flag, which this
  matrix passed: `Int` in a tuple element that is never selected, `Int \cap {x}`, and
  `IsFiniteSet` of a set of functions over `Int`. With the preset's bounded integers tla-rs agrees
  with TLC; [`tla-rs-013`](../../findings/tla-rs/tla-rs-013.md) records the symbolic mode's
  enumeration of `Int`.
- **IronTLA and the Apalache modules.** Four reproductions extend `Apalache`, which
  `generic/irontla.toml` (`apalache = false`) never gives IronTLA.

## 4. Caveats

- **Only reproductions.** The matrix ran each finding's reproduction; the variant rows ran only for
  the shapes that differ. A variant row of another finding may still separate a checker from TLC.
- **Memory limits.** Run under an 8 GB address-space limit (`prlimit --as`), Manyan crashed on nine
  liveness reproductions with a segmentation fault; without the limit all nine give TLC's exit
  status. The matrix therefore ran without a limit, and `tlx-022` used a cgroup limit
  (`systemd-run -p MemoryMax=8G`) instead.

## 5. Second pass: manyan-030 to manyan-036

On 2026-12-21 the 58 regression tests of the findings filed after the first pass, `manyan-030` to
`manyan-036` (reproductions and variant rows,
[regression tests](../manual/regression-tests.md)), ran on every checker at the head of its main
branch, with `script/regression.py` and the presets' arguments: Manyan `8ce615e` (after
`v0.32.3`), tlx `052be1f` (after `v0.3.3`), ttla `b0292c2` (after `v0.16.0`), everystate `76d8caa`
(after `v0.4.13`), IronTLA `0f5c53f` (after `v1.0.8`), tla-rs `07c9ed2` and WarpSpec `c10fd51`,
built with the `make <checker>-build` targets on aarch64 Linux (IronTLA as the static x86-64
build). Each class that differed was then probed with small modules on every checker. The pass
filed 8 findings:

| Finding | Class | Found on |
| --- | --- | --- |
| [`ttla-020`](../../findings/ttla/ttla-020.md) | A property that an initial state violates through the tableau, checked only after the search: exit 13 for TLC's 12, and an error in `Next` hides the violation | `manyan-030` |
| [`ttla-021`](../../findings/ttla/ttla-021.md) | `{1} \in {Nat, {1}}` without TLC's comparison error | `manyan-033-v11` |
| [`ttla-022`](../../findings/ttla/ttla-022.md) | `{[Int -> {3}]}` kept in a state | `manyan-031-v3` |
| [`irontla-023`](../../findings/irontla/irontla-023.md) | Comparisons of values of different kinds, `Nat` with a finite set, an integer with a record | `manyan-032-v9`, `manyan-033-v11`, `manyan-034-v4` |
| [`irontla-024`](../../findings/irontla/irontla-024.md) | `[Int -> {3}]` kept in a state | `manyan-031` |
| [`tla-rs-020`](../../findings/tla-rs/tla-rs-020.md) | A set of values of different kinds, such as `{1, "a"}`, built | `manyan-032-v9` |
| [`everystate-014`](../../findings/everystate/everystate-014.md) | A function applied to `SUBSET Int` | `manyan-033-v4` |
| [`tlx-025`](../../findings/tlx/tlx-025.md) | A tuple compared with a record as unequal | a probe of `irontla-023` |

Not filed:
- **`manyan-035`.** TLC overflows its stack and exits 255 on every row with a large `\A`; the
  other checkers report the `CHOOSE` error or pass, which is the right result, and WarpSpec stops
  with "evaluation recursed deeper than the interpreter allows", exit 1.
- **TLC's 255 on `manyan-032`.** The error under `<>` exits 255 in TLC by
  [`tlc-010`](../../findings/TLC/tlc-010.md); checkers that report it with exit 75 or 76 are not
  filed (§3).
- **`manyan-030` in the other checkers.** IronTLA's results follow
  [`irontla-002`](../../findings/irontla/irontla-002.md) (it does not evaluate the state-level
  `IF` condition, and passes) and [`irontla-005`](../../findings/irontla/irontla-005.md)
  ("unsupported node"). WarpSpec refuses the third row, "a liveness step that meets a
  safety-temporal violation and another error, both of which TLC reports", exit 1. everystate and
  tlx report the error in the property, exit 255, on the third row only; everystate by
  [`everystate-005`](../../findings/everystate/everystate-005.md). tlx's case was not reduced: tlx
  gives TLC's result on the other rows with an error in the property.
- **tla-rs's bounded integers.** On `manyan-031` and the `SUBSET Int` row of `manyan-033`, tla-rs
  follows its default bounds of `Int`, recorded in
  [`tla-rs-003`](../../findings/tla-rs/tla-rs-003.md) and
  [`tla-rs-017`](../../findings/tla-rs/tla-rs-017.md). Its failures on the property rows of
  `manyan-033` came from the tests' naming the property `Inv` (§3); the tests now name it `Prop`.

Two fixes upstream show in the same runs: IronTLA's head evaluates `Nat` and `Int` as values, so
[`irontla-008`](../../findings/irontla/irontla-008.md) gives TLC's result on all its rows but
v4, and WarpSpec's head gives TLC's exit status on the five tests of `manyan-034`, where `67b6b00`
exited 1.

## 6. Third pass: irontla-025 to irontla-035

On 2026-12-22 the variant rows of the findings from [corpus117-irontla](corpus117-irontla-pbt.md),
`irontla-025` to `irontla-035`, ran on every other checker at the head of its main branch: Manyan `1350e66`
(after `v0.33.1`), tlx `c02c98c` (after `v0.3.3`), ttla `b0292c2` (after `v0.16.0`), everystate `06b376b`
(after `v0.4.13`), tla-rs `c225326` and WarpSpec `d7af49c`, built with the `make <checker>-build` targets
on aarch64 Linux. The reference is TLC `7c00e6c`; FuzzTLA is `e7a6da78`. Each class that differed was
probed with small modules on every checker. The pass filed 7 findings:

| Finding | Class | Found on |
| --- | --- | --- |
| [`everystate-015`](../../findings/everystate/everystate-015.md) | A property that folds to `FALSE`, checked only after the search: exit 13 for TLC's 12, and an error in `Next` hides the violation | `irontla-026` |
| [`warpspec-018`](../../findings/warpspec/warpspec-018.md) | The same; a regression after `67b6b00` | `irontla-026`, `irontla-028` |
| [`tla-rs-021`](../../findings/tla-rs/tla-rs-021.md) | Any safety property checked with the tableau: exit 13 for 12 | `irontla-026` |
| [`ttla-023`](../../findings/ttla/ttla-023.md) | A tautology that a constant `IF` condition selects is checked | `irontla-027` |
| [`everystate-016`](../../findings/everystate/everystate-016.md) | A verdict despite an evaluation error in a fairness condition | `irontla-034` |
| [`ttla-024`](../../findings/ttla/ttla-024.md) | A verdict despite an evaluation error in a part of the property | `irontla-034` |
| [`tla-rs-022`](../../findings/tla-rs/tla-rs-022.md) | The violation of a conjunct reported before an error in a later one | a probe of `irontla-034` |

Manyan gives TLC's result on every row, and tlx on all but one, where it exits 75 for TLC's 255. No other
checker has the defects of `irontla-025`, `irontla-032` or `irontla-033`.

Not filed:
- **Known findings.** everystate passes on the `DOMAIN` rows of `irontla-030`
  ([`everystate-007`](../../findings/everystate/everystate-007.md)) and rejects the labelled constant of
  `irontla-028` ([`everystate-013`](../../findings/everystate/everystate-013.md)). ttla exits 13 for 12 on
  `IF FALSE THEN <>FALSE ELSE FALSE` ([`ttla-020`](../../findings/ttla/ttla-020.md)). tla-rs checks constant
  `FALSE` properties ([`tla-rs-019`](../../findings/tla-rs/tla-rs-019.md)) and bounds `Int` and `Nat`
  ([`tla-rs-003`](../../findings/tla-rs/tla-rs-003.md)), which explains its results on `irontla-035`.
- **Known upstream.** tla-rs fails on a constant invariant without an initial state (fabracht/tla-rs#424),
  checks tautologies (fabracht/tla-rs#439) and stops at the first true disjunct of a guard
  (fabracht/tla-rs#342).
- **WarpSpec on tautologies.** It refuses `FALSE => [](x < 1)` with "unsupported" and exit 1, naming TLC's
  possible rejection.
- **Exit 75 for TLC's 255** on an evaluation error in a liveness property (§3), as ttla gives on
  `irontla-034`.

### 6.1. The tests of the partly fixed IronTLA findings

22 rows cover what IronTLA `v1.0.11` leaves of the findings up to `irontla-024`. Those on which another
checker differed from TLC were probed on the same heads, and filed 4 findings:

| Finding | Class | Found on |
| --- | --- | --- |
| [`ttla-025`](../../findings/ttla/ttla-025.md) | An infinite later bound passes when an earlier bound is empty | `irontla-016` |
| [`ttla-026`](../../findings/ttla/ttla-026.md) | Panic on `[Int -> {1}]` as a bound | a probe of `irontla-016` |
| [`ttla-027`](../../findings/ttla/ttla-027.md) | An invariant violation reported before an earlier error in a liveness property | `irontla-013` |
| [`tlx-026`](../../findings/tlx/tlx-026.md) | `[Int -> {1}]` beside an empty bound passes | a probe of `irontla-016` |

[`ttla-021`](../../findings/ttla/ttla-021.md) and [`ttla-022`](../../findings/ttla/ttla-022.md) have new
rows, from `irontla-023` and `irontla-024`.

Not filed:
- **everystate** reports an invariant violated by an initial state before the error in the property,
  [`everystate-005`](../../findings/everystate/everystate-005.md).
- **WarpSpec** accepts integers beyond 32 bits unless it runs with `--tlc-ints`, a
  [documented difference](../../conformance/integer-outside-tlc-range.md#warpspec).
- **tla-rs** differs as in [`tla-rs-003`](../../findings/tla-rs/tla-rs-003.md),
  [`tla-rs-004`](../../findings/tla-rs/tla-rs-004.md) and
  [`tla-rs-009`](../../findings/tla-rs/tla-rs-009.md), and reports an invariant violation before the error
  in the property (fabracht/tla-rs#435).
- **A limit of TLC.** TLC cannot compare `[a \in {}, b \in Int |-> 1]` with another function, although its
  domain is empty. Manyan, ttla, tlx, tla-rs and IronTLA evaluate the comparison, everystate and WarpSpec
  stop as TLC does; see
  [function-over-empty-product](../../conformance/function-over-empty-product.md).

### 6.2. The tests of irontla-036 to irontla-039

| Finding | Class | Found on |
| --- | --- | --- |
| [`ttla-028`](../../findings/ttla/ttla-028.md) | A membership test evaluates a filter only for the tested element | `irontla-037` |
| [`tlx-027`](../../findings/tlx/tlx-027.md) | The same | `irontla-037` |
| [`tla-rs-023`](../../findings/tla-rs/tla-rs-023.md) | A failed membership test skips the remaining parts of a record or function set | `irontla-037` |
| [`tla-rs-024`](../../findings/tla-rs/tla-rs-024.md) | A labelled temporal `LET` operator cannot be checked | a probe of `irontla-039` |

Not filed: tla-rs does not parse operator parameters in `LET` (fabracht/tla-rs#423) and takes `FALSE` in
`WF_FALSE(A)` for a variable (fabracht/tla-rs#429). No other checker has the defects of `irontla-036`,
`irontla-038` or `irontla-039`.

## 7. Fourth pass: tlx-028 to tlx-031

On 2026-12-22 the 28 tests of the findings from [corpus118-tlx](corpus118-tlx-pbt.md), `tlx-028` to
`tlx-031`, and the three new rows of `tlx-014` ran on every other checker at the head of its main branch: Manyan
`a73046b` (0.33.2), ttla `b0292c2` (0.16.0), everystate `06b376b` (0.4.13), tla-rs `ae43c25`, WarpSpec
`fb30fd0` and IronTLA `7895464` (`v1.0.11`), on aarch64 Linux. WarpSpec ran with `--cpu`, also with
`--tlc-ints` and with `--cpu-backend jit`. The reference is TLC `7c00e6c`; FuzzTLA is `f5dff289`. Classes that
differed were probed with about 80 more modules. The pass filed one finding and extended two:

| Finding | Class | Found on |
| --- | --- | --- |
| [`irontla-040`](../../findings/irontla/irontla-040.md), new | State predicates of a nested temporal property that TLC never needs are evaluated | `tlx-028` |
| [`everystate-008`](../../findings/everystate/everystate-008.md), rows 13 to 15 | `P` of `(P ~> FALSE) ~> Q` is evaluated, but not with another false formula for `FALSE` | `tlx-028` |
| [`tla-rs-011`](../../findings/tla-rs/tla-rs-011.md), rows 11 and 12 | The antecedent is evaluated although the consequent always holds | `tlx-028` |

Manyan gives TLC's result on every row. No other checker has the defect of `tlx-031`.

Not filed:
- **Fixed upstream.** WarpSpec's head gives TLC's result on `tlx-029`, which fixes
  [`warpspec-015`](../../findings/warpspec/warpspec-015.md); the pinned `67b6b00` has the defect.
- **Known findings.** On `tlx-029`, tla-rs fails by [`tla-rs-008`](../../findings/tla-rs/tla-rs-008.md), and
  IronTLA by [`irontla-005`](../../findings/irontla/irontla-005.md),
  [`irontla-025`](../../findings/irontla/irontla-025.md) and
  [`irontla-034`](../../findings/irontla/irontla-034.md). `irontla-005` also covers `<>P ~> Q` of `tlx-028`.
  everystate passes the three rows of `tlx-014` by
  [`everystate-007`](../../findings/everystate/everystate-007.md). In a probe, ttla passes `Q \/ <>P` without
  the error in `P`, [`ttla-024`](../../findings/ttla/ttla-024.md).
- **Integers beyond 32 bits.** On `tlx-030`, IronTLA and tla-rs accept the literal
  ([`irontla-007`](../../findings/irontla/irontla-007.md), [`tla-rs-004`](../../findings/tla-rs/tla-rs-004.md)).
  WarpSpec follows TLC with `--tlc-ints`, the
  [documented difference](../../conformance/integer-outside-tlc-range.md#warpspec).
- **Exit 75 for TLC's 255** on an evaluation error in a liveness property (§3), as ttla gives on three rows.
- **WarpSpec's compiled pipeline** refuses temporal properties, the constant bounds of `tlx-031` (already
  with 4,000 values) and some variants with "unsupported", exit 1. Its only wrong verdicts are on integers
  beyond 32 bits, as above.
- **ttla on large constant bounds.** It takes 22 s for `\E p \in 1..1000000` in `Next`, where TLC takes 0.6 s.
  The time grows linearly, unlike that of `tlx-031`.

## 8. Fifth pass: the versions pinned on 2026-12-23

On 2026-12-23 the submodules `checkers/*` moved to the latest upstream versions, and the whole regression
suite ran on them: Manyan `v0.34.0` (`81f8aea`), everystate `v0.4.14` (`2ac4793`), IronTLA `v1.1.1`
(`0716ce1`), tla-rs `527d764`, tlx `a435a84` (after `v0.3.3`) and WarpSpec `fef03c7`. ttla stayed at `v0.15.0`
(`0af9205`), and its later versions were not run: `43fae51`, part of `v0.16.0`, replaces the MIT license with
the MITNC-1.0 license, which excludes Claude. The earlier passes ran `b0292c2`, which is under the new license. The
reference is TLC `7c00e6c`; FuzzTLA is `53997db1`.

The new versions fix 46 findings: 11 of everystate, 13 of IronTLA, 4 of Manyan, 2 of tla-rs, 6 of tlx and 10 of
WarpSpec, which has none open. A finding was closed only if its tests pass, and for all but four also variants that
it does not list; the pass ran about 700 small modules. They kept 13 IronTLA findings, `everystate-012` and
`manyan-033` open that pass all their earlier tests, and each of those has new rows. IronTLA's `v1.1.1` names this suite as
its test corpus, so its results on the recorded rows say little about other inputs.

The inputs were all 1,244 tests, run on every checker, and the same variants, run on most of them. The pass filed 20 findings:

| Finding | Class | Found on |
| --- | --- | --- |
| [`everystate-017`](../../findings/everystate/everystate-017.md), [`irontla-041`](../../findings/irontla/irontla-041.md), [`ttla-029`](../../findings/ttla/ttla-029.md) | An `ASSUME` that is not constant-level is evaluated instead of rejected | a probe of `irontla-029` |
| [`everystate-018`](../../findings/everystate/everystate-018.md) | The value of a variant is not evaluated when a function constructor reads it through a parameter | a probe of `tlx-014` |
| [`everystate-019`](../../findings/everystate/everystate-019.md), [`manyan-044`](../../findings/manyan/manyan-044.md), [`tlx-033`](../../findings/tlx/tlx-033.md) | `Q` of `(\E q \in {} : P) ~> Q` is evaluated | a probe of `irontla-017` |
| [`irontla-042`](../../findings/irontla/irontla-042.md), [`manyan-042`](../../findings/manyan/manyan-042.md), [`tla-rs-025`](../../findings/tla-rs/tla-rs-025.md) | A fairness condition whose subscript reads an unassigned variable gets a verdict | a probe of `irontla-038` |
| [`irontla-043`](../../findings/irontla/irontla-043.md) | Parts of a fairness condition that TLC never needs are evaluated; a regression | `tla-rs-007`, `tla-rs-008`, `tlx-029`, `warpspec-015` |
| [`irontla-044`](../../findings/irontla/irontla-044.md) | Incomparable elements of an unneeded set are compared; a regression | `everystate-009`, `manyan-033` |
| [`irontla-045`](../../findings/irontla/irontla-045.md) | `EXCEPT` on a function constructor is rejected; a regression | `manyan-004`, `manyan-033` |
| [`irontla-046`](../../findings/irontla/irontla-046.md) | `Y' = e` with `Y == x` does not assign `x'` | a probe of `irontla-021` |
| [`manyan-043`](../../findings/manyan/manyan-043.md) | A filter over `[Nat -> {}]` cannot be evaluated | a probe of `tla-rs-014` |
| [`tlx-032`](../../findings/tlx/tlx-032.md), [`ttla-033`](../../findings/ttla/ttla-033.md) | An error in an argument of a recursive operator is missed when its result is applied at once | `manyan-039` |
| [`ttla-030`](../../findings/ttla/ttla-030.md) | `I(x)' = e` with `I(a) == a` assigns `x'` | a probe of `irontla-022` |
| [`ttla-031`](../../findings/ttla/ttla-031.md) | A tuple compared with a record as unequal | `tlx-025` |
| [`ttla-032`](../../findings/ttla/ttla-032.md) | A function constructor in an unselected record field is not evaluated | a probe of `irontla-018` |

New rows also extend [`tla-rs-006`](../../findings/tla-rs/tla-rs-006.md) (the class of `everystate-019`), [`manyan-033`](../../findings/manyan/manyan-033.md) (`SUBSET Int` in the
domain of a function), [`manyan-038`](../../findings/manyan/manyan-038.md) (a label) and [`irontla-002`](../../findings/irontla/irontla-002.md) (a state-level `\A` is not checked, a
regression).

tla-rs now exits with TLC's statuses, so `generic/tla-rs.toml` no longer sets `errors = "nonzero"`. The suite
compares its statuses exactly, which makes 205 differences visible that were hidden before. Common ones are 13 for 12
([`tla-rs-021`](../../findings/tla-rs/tla-rs-021.md)), 13 or 12 for 151 ([`tla-rs-019`](../../findings/tla-rs/tla-rs-019.md)) and 75 for 255 (§3).

Not filed:
- **Temporal formulas that TLC cannot check.** tlx and tla-rs check `<>WF_v(A)`, `[]SF_v(A)`, `<><<A>>_v`,
  `P ~> []<><<A>>_v` and similar forms, and everystate `<>WF_v(A)` and `[]<>[][A]_v`, for which TLC exits 255 with
  "must be of forms". This is a [limit of TLC](../../conformance/tlc-temporal-formula-limits.md).
- **Ill-typed sets.** TLC evaluates `{} \subseteq 5` and `{} \in SUBSET 5` to `TRUE`; Manyan follows it on the
  first; IronTLA, ttla, tla-rs and everystate report that 5 is not a set. FuzzTLA generates typed modules only.
- **`[Int -> {1}] \in DOMAIN [e \in {[Int -> {1}]} |-> TRUE]`.** TLC and WarpSpec exit 75 and the others but IronTLA
  and Manyan evaluate it to `TRUE`, which is right.
- **Known upstream.** tla-rs does not assign `x'` from `(LET y == x IN y)'` (fabracht/tla-rs#554), accepts
  `UNCHANGED I(x)` (fabracht/tla-rs#556), evaluates a non-constant `ASSUME` (fabracht/tla-rs#328), stops at the
  first true disjunct of a guard (fabracht/tla-rs#342), fails without initial states (fabracht/tla-rs#424) and
  evaluates constant invariants (fabracht/tla-rs#438).
- **Known findings.** ttla differs by [`ttla-020`](../../findings/ttla/ttla-020.md) to [`ttla-028`](../../findings/ttla/ttla-028.md) on many of the new variants. tla-rs differs by
  [`tla-rs-003`](../../findings/tla-rs/tla-rs-003.md), [`tla-rs-008`](../../findings/tla-rs/tla-rs-008.md), [`tla-rs-009`](../../findings/tla-rs/tla-rs-009.md), [`tla-rs-010`](../../findings/tla-rs/tla-rs-010.md) and [`tla-rs-020`](../../findings/tla-rs/tla-rs-020.md), and tlx by
  [`tlx-029`](../../findings/tlx/tlx-029.md).
- **WarpSpec's refusals.** It exits 1 with "unsupported" for properties that fold to `TRUE`, for fairness with an
  unassigned variable, and for a liveness step after a violation of a safety part, which now
  includes the reproduction of the closed [`warpspec-007`](../../findings/warpspec/warpspec-007.md). Its compiled pipeline refuses all
  temporal properties and most evaluation errors. Neither gave a wrong verdict on the variants.
- **Exit 75 for TLC's 255** on the same error (§3), as ttla and IronTLA give in liveness properties.
- **Memory.** Manyan needs more than 2.5 GB for a recursive function applied to its own result in `[]<>P` and for
  the subsets of a set of 24 elements in an invariant; TLC runs within that limit. With 8 GB, Manyan gives TLC's
  result.

## 9. Sixth pass: the upstream heads after the fifth pass

Later on 2026-12-23, the heads of four checkers had moved since the pins of §8. The full set of 1,404 tests ran on
Manyan `b59595d63b810e1b8d863405500f68fb08923f5e` (`v0.35.0`), tlx
`8fc69a6ea15edfbcd20c46d628e9528b24255f8c`, ttla
`a88c51798672a8cd686c47cfecefb45d43195422` (`v0.17.0`) and WarpSpec
`10f31f9012bd5f652ec8a48195c59ccf6cdc75aa`, built with the `make <checker>-build` targets on aarch64 Linux. The
runs used `script/regression.py --binary`, two test workers and an 8 GB memory limit per invocation, without
`--record`. The other heads were unchanged from §8: everystate `2ac4793`, IronTLA `0716ce1` and tla-rs `527d764`.
The reference is TLC `7c00e6c`; FuzzTLA is `6c35221ec24cb6b6d1355b8535e6be4e82087d0c`.

There were 22 changed results on Manyan and 136 on ttla, and none on tlx or WarpSpec. Every changed ttla result was
probed to read its message, including where the new status agreed with TLC. The pass filed 3 findings:

| Finding | Class | Found on |
| --- | --- | --- |
| [`ttla-034`](../../findings/ttla/ttla-034.md) | A temporal predicate that TLC prunes is evaluated; a regression that also affects the shapes of `ttla-011` and `tlx-028` | `everystate-019` |
| [`ttla-035`](../../findings/ttla/ttla-035.md) | `UNION` is built where TLC defers it and deferred where TLC builds it; binary union also skips a comparison | `everystate-009`, `irontla-044`, `tla-rs-020` |
| [`ttla-036`](../../findings/ttla/ttla-036.md) | An expensive constant bound in `Next` is evaluated although `Init` is empty, in all three storage tiers | `tlx-016` |

[`ttla-025`](../../findings/ttla/ttla-025.md) gained five rows: `v0.17.0` skips later bounds whose evaluation fails,
including a set map, an action disjunct and `[Int -> {1}]`, when an earlier bound is empty. This widens the existing
finding rather than making a new one. The new findings and rows link to the existing tests through `also`; the
recorded exits remain those of the pinned `v0.15.0`, as required for a run with `--binary`.

Not filed:
- **Fixed in Manyan `v0.35.0`.** All 22 changes agree with TLC. They include the remaining rows of `manyan-037`,
  `manyan-038` and `manyan-039`, the shared rows of `tlx-032`, and two exit statuses of `tlc-029`. The pin and the
  finding states are unchanged.
- **Fixed in ttla `v0.17.0`.** Sixty-three changes agree with TLC. They include the constant-`IF` tautologies of
  `ttla-023`, all recorded panics of `ttla-026`, the recursive-application rows of `ttla-033`, and rows of
  `ttla-020`, `ttla-021`, `ttla-025` and `ttla-028`. At the cross-check stage, partly fixed findings stayed open
  against the then pinned version; the subsequent pin update is §9.1.
- **Known findings and TLC's statuses.** The remaining changed violations belong to `ttla-024`, `ttla-025`,
  `ttla-027` or the three new findings. Exit 75 for TLC's 255 on the same evaluation error is not filed separately
  (§3).
- **No new tlx or WarpSpec difference.** Their heads gave the recorded result on every test. The unchanged heads of
  everystate, IronTLA and tla-rs retain the fifth-pass results.

### 9.1. Recording the ttla `v0.17.0` pin

The submodule `checkers/ttla` moved from `0af9205e88dd87715ff86aa307853bd237204952` to
`a88c51798672a8cd686c47cfecefb45d43195422` (`v0.17.0`). After `make ttla-build`, all 1,404 tests ran
with `--checker ttla --record`, two workers and an 8 GB limit per invocation. The 136 changes above
were recorded; the 47 new violations are the regressions filed as `ttla-034` to `ttla-036` or the
added rows of `ttla-025`. The physical test count stays 1,404 because the new rows use `also` links.

The pass closed 9 findings after rerunning their variants and 17 additional related probes:

| Findings | Fixing commit | Remaining difference |
| --- | --- | --- |
| `ttla-020`, `ttla-021`, `ttla-022`, `ttla-023`, `ttla-024`, `ttla-027`, `ttla-028` | `7f8ce2546de512361d8ea470790918fdf609d9f5` | `ttla-020`, `ttla-024` and `ttla-027` report the required error with exit 75 where TLC exits 255 (`tlc-010`); the others agree exactly |
| `ttla-026`, `ttla-033` | `b69dbff30f46affd58efabab06f59cda05942783`, isolated by reverse bisection | none |

`ttla-025` stays open: three earlier rows and five new rows still skip a later bound. `ttla-029` to
`ttla-032` are unchanged, and `ttla-034` to `ttla-036` record the new regressions. No command-line
options or generic preset settings changed.

## 10. Seventh pass: after the Manyan `v0.35.0` rebase

The branch was rebased onto `6197d213a7aa954aa4053ee5e942b171c77ade7c`, whose Manyan pin is
`64f3b834288e3c04a8230fe976a78216c0642b0e` (`v0.35.0`) and which closes `manyan-027`, `manyan-033`
and `manyan-036` to `manyan-040`. The pin commit leaves the recorded Manyan results at their earlier
revision; this branch's records use `81f8aea` from §8, so the fixes remain visible as changes in a
head run.

All 1,404 tests ran on the three heads that had moved since §9: Manyan
`774ad930d543a1784b93ddb615484304006c0acd`, tlx
`07961859f0e8ffa5874ae519af69f55e92f55472` and WarpSpec
`d138fce19714b6b0952a2b59e4e818d6f5a6eab5`, built with the `make <checker>-build` targets on
aarch64 Linux. The runs used two test workers, an 8 GB limit per invocation and `--binary` without
`--record`. ttla's head remained `a88c517`, whose full suite §9.1 recorded. everystate `2ac4793`,
IronTLA `0716ce1` and tla-rs `527d764` were unchanged too. The reference is TLC `7c00e6c`; FuzzTLA
is `9badb7e398e76c7d961e9a8684af4b5d85313594`.

There were 40 changed results, all toward TLC, and no new findings:

| Checker | Changed results | Attribution |
| --- | ---: | --- |
| Manyan | 22 | The fixes already released in the `v0.35.0` pin: the remaining rows of `manyan-037` to `manyan-039`, shared `tlx-032` rows and two `tlc-029` statuses. The commits after the pin add documentation and a merge. |
| tlx | 17 | `0796185`, "fix(live,runtime,eval,compile): short-circuit PEM check trees", fixes `tlx-029` and its shared rows in `irontla-043`, `manyan-016`, `tla-rs-008` and `warpspec-015`. |
| WarpSpec | 1 | `tlc-027-repro` now reports the same initial-state invariant violation as TLC, exit 12, instead of rejecting a constant invariant. |

Every changed tlx and WarpSpec result was probed; the messages as well as the statuses agree where
both tools report a violation. No difference remains to attribute to a new defect. `tlx-029` stays
open against the pinned `a435a84` until the pin moves; the Manyan resolutions were already made on
main, and `tlc-027` is a TLC finding rather than an open WarpSpec finding.
