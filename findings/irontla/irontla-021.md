---
state: closed
labels: [irontla]
---

# IronTLA cannot evaluate `UNCHANGED` of an expression that contains a `LET`

## Summary

`UNCHANGED e` is `e' = e` for any state expression `e`, also one with a `LET`. TLC evaluates
`UNCHANGED (LET y == x IN y)` as `UNCHANGED x`. IronTLA stops with "Failed to evaluate next
states.", exit 75, where TLC passes.

This is the defect of [`everystate-001`](../everystate/everystate-001.md), fixed in everystate.

Observed with IronTLA 1.0.6 (miolini/irontla `84fb49aaed28d91351c79fed0c5fe3c4c016cb4a`, 2026-12-18,
the head of `main`), run with `--no-aot --no-gpu` as the static x86-64 build of `make
irontla-build`; the pinned v0.17.1 (`5b91dac`) gives the same exit status on the reproduction. The
reference is TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools
2026-12-16) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`b5e72e3a`. No miolini/irontla issue covers it on 2026-12-18.

Partly fixed in [`v1.0.11`](https://github.com/miolini/irontla/releases/tag/v1.0.11) (`7895464e`),
checked against TLC `7c00e6c` on 2026-12-22. `UNCHANGED` of a `LET` is evaluated, but `(LET y == x
IN y)' = x` still stops with exit 75.

## Reproduction

`UnchangedLet.tla`:

```tla
---- MODULE UnchangedLet ----
VARIABLE x
Init == x = 0
Next == UNCHANGED (LET y == x IN y)
Inv == TRUE
====
```

`UnchangedLet.cfg`:

```text
INIT Init
NEXT Next
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config UnchangedLet.cfg UnchangedLet.tla
```

IronTLA exits 75:

```text
Error: Failed to evaluate next states.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config UnchangedLet.cfg UnchangedLet` exits
0:

```text
Model checking completed. No error has been found.
```

### Variants

The rows of `everystate-001`; each replaces `Next` and an added `INVARIANT Inv`. The reproduction is
the first.

| `Next`, `Inv` | TLC | IronTLA |
| --- | --- | --- |
| `UNCHANGED (LET y == x IN y)`, `TRUE` | 0 | 75 |
| `UNCHANGED (LET y == 1 IN x)`, `TRUE` | 0 | 75 |
| `UNCHANGED <<LET y == x IN y>>`, `TRUE` | 0 | 75 |
| `(LET y == x IN y)' = x`, `TRUE` | 0 | 75 |
| `UNCHANGED x`, `LET y == x IN ENABLED UNCHANGED y` | 0 | 76 |

### Rows at `v1.1.1`

Checked on 2026-12-23 with `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`),
the static x86-64 build of `make irontla-build` run on aarch64 Linux, against TLC `7c00e6c`;
FuzzTLA `53997db1`. `v1.1.0` gives TLC's result on the rows above. Its fix accepts more than TLC:
here TLC cannot evaluate the tuple that the `LET` returns, exit 75, and IronTLA passes:

| Definitions | TLC | IronTLA `v1.0.11` | IronTLA `v1.1.1` |
| --- | --- | --- | --- |
| `V(a) == LET b == a IN <<b>>`, `Next == UNCHANGED V(x) /\ x' = x` | 75 | 0 | 0 |

The rows are the regression tests `irontla-021-v6`. They use `EXTENDS Integers, Sequences,
FiniteSets`, and `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` and `Spec == Init /\ [][Next]_x`
where a row does not define them.

## Expected behavior

IronTLA should evaluate `UNCHANGED e` for any state expression `e`, as TLC does.

## Impact

Found by running the reproductions of the other generic checkers' findings on IronTLA ([cross-check
report](../../docs/reports/cross-check-generic-checkers.md)). The reproduction of `everystate-001`
fails on IronTLA.

## Resolution

IronTLA fixed this in
[`d40b1de8`](https://github.com/miolini/irontla/commit/d40b1de87aa0e52a0635c88d6cf5744df8da72de),
released as `v1.1.3`. `v1.1.2` still fails tests of this finding and `v1.1.3` passes them.
`checkers/irontla` pins `v1.3.1` (miolini/irontla `53fe8412fc72f93b763bebebd84693fbb347cb7e`).

Rechecked on 2026-12-25 with `v1.3.1`, the static x86-64 build of `make irontla-build` run on
x86_64 Linux, against TLC `cc8aa01` (tlaplus/tlaplus `cc8aa015febd8504d74f19b475da489848af9de9`,
tla2tools 2026-12-24): the reproduction and every variant row give TLC's exit status.
FuzzTLA `b7b4710c`.
