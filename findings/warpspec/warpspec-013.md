---
state: closed
labels: [warpspec]
---

# WarpSpec rejects `[]WF_v(A)` as a temporal formula of the wrong form

## Summary

TLC accepts a property `[]WF_v(A)`: a box around weak fairness is equivalent to the fairness
condition itself. It rejects `[]SF_v(A)` and `[](WF_v(A) /\ P)` with "Temporal formulas containing
actions must be of forms <>[]A or []<>A." WarpSpec rejects `[]WF_v(A)` too, exit 255, with
"Evaluating
a constant part of the temporal property P failed as TLC builds its tableau", where TLC passes or
reports a violation.

This is the defect of [`manyan-009`](../manyan/manyan-009.md), fixed in Manyan v0.18.0. It also
gives WarpSpec's result on the reproduction of [`tlx-017`](../tlx/tlx-017.md).

Observed with WarpSpec 0.5.0 (praveenperera/warpspec `22207ce566c6d890d528d105a4d1439d75a6cd39`,
2026-12-14, the head of `master`), run as `warpspec check --cpu`, built natively on aarch64 Linux by
`make warpspec-build`. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `b5e72e3a`. No praveenperera/warpspec issue covers
it on 2026-12-18.

## Reproduction

`BoxWf.tla`:

```tla
---- MODULE BoxWf ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == TRUE
Prop == []WF_x(FALSE)
====
```

`BoxWf.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
CHECK_DEADLOCK FALSE
```

```sh
warpspec check --cpu --threads 1 BoxWf.tla BoxWf.cfg
```

WarpSpec exits 255:

```text
Error: Evaluating a constant part of the temporal property Prop failed as TLC builds its tableau: Temporal formulas containing actions must be of forms <>[]A or []<>A.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config BoxWf.cfg BoxWf` exits 0:

```text
Model checking completed. No error has been found.
```

### Variants

Each row sets an added `INVARIANT Inv` and `Prop`; the reproduction is the first.

| `Inv`, `Prop` | TLC | WarpSpec |
| --- | --- | --- |
| `TRUE`, `[]WF_x(FALSE)` | 0 | 255 |
| `TRUE`, `[]WF_x(x' = x + 1)` | 13 | 255 |
| `x = 1`, `[](WF_x(CASE FALSE -> TRUE))` | 12 | 255 |
| `TRUE`, `[]SF_x(x' = x + 1)` | 255 | 255 |
| `TRUE`, `[](WF_x(x' = x + 1) /\ x >= 0)` | 255 | 255 |
| `TRUE`, `WF_x(x' = x + 1)` | 13 | 13 |

TLC's 255 in the fourth and fifth rows is its own rejection.

## Expected behavior

WarpSpec should accept `[]WF_v(A)` as TLC does.

## Impact

Found by running the reproductions of the other generic checkers' findings on WarpSpec ([cross-check
report](../../docs/reports/cross-check-generic-checkers.md)). The reproductions of `manyan-009` and
`tlx-017` fail on WarpSpec.

## Resolution

WarpSpec fixed this in
[`14802565`](https://github.com/praveenperera/warpspec/commit/1480256539dd3b3075f781117671b5ea2ca69707),
"Match TLC temporal property expansion, weak fairness, and level errors", judged by the commit
message. `checkers/warpspec` pins `fef03c7` (praveenperera/warpspec
`fef03c780c096c6319190effdb05e58911f00e65`).

Rechecked on 2026-12-23 with `fef03c7`, built by `make warpspec-build` on aarch64 Linux, against
TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16):
the reproduction and every variant row give TLC's exit status. So do six further formulas, such as
`[]SF_v(A)`, `<>WF_v(A)` and `[]WF_v(A)` under `\A` and `=>`. FuzzTLA `53997db1`.
