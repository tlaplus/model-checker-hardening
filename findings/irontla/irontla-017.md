---
state: open
labels: [irontla]
---

# IronTLA evaluates `Q` of `FALSE ~> Q`, which TLC never evaluates

## Summary

`FALSE ~> Q` holds in every behavior, and TLC's tableau never needs `Q`. IronTLA evaluates `Q`
and stops when `Q` fails, as `<<TRUE>>[x] = TRUE` does with `x = 0`: "Function applied off-dom",
exit 75, where TLC passes.

This is the defect of [`tla-rs-006`](../tla-rs/tla-rs-006.md) and of [`tlx-006`](../tlx/tlx-006.md),
fixed in tlx.

Observed with IronTLA 1.0.6 (miolini/irontla `84fb49aaed28d91351c79fed0c5fe3c4c016cb4a`, 2026-12-18,
the head of `main`), run with `--no-aot --no-gpu` as the static x86-64 build of `make
irontla-build`; the pinned v0.17.1 (`5b91dac`) gives the same exit status on the reproduction. The
reference is TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools
2026-12-16) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`b5e72e3a`. No miolini/irontla issue covers it on 2026-12-18.

Partly fixed in [`v1.0.11`](https://github.com/miolini/irontla/releases/tag/v1.0.11) (`7895464e`),
checked against TLC `7c00e6c` on 2026-12-22. Only the literal `FALSE` is recognized: `(1 = 2) ~>
(<<TRUE>>[x] = TRUE)` still stops with exit 75, where TLC passes.

## Reproduction

`FalseLeadsTo.tla`:

```tla
---- MODULE FalseLeadsTo ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == FALSE ~> (<<TRUE>>[x] = TRUE)
====
```

`FalseLeadsTo.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config FalseLeadsTo.cfg FalseLeadsTo.tla
```

IronTLA exits 75:

```text
Error: Function applied off-dom (line 7)
Error: Temporal property not checked: unsupported node (line 7)
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config FalseLeadsTo.cfg FalseLeadsTo` exits
0:

```text
Model checking completed. No error has been found.
```

### Variants

The rows of `tla-rs-006`; each replaces `Prop`, the reproduction is the first.

| `Prop` | TLC | IronTLA |
| --- | --- | --- |
| `FALSE ~> (<<TRUE>>[x] = TRUE)` | 0 | 75 |
| `[](FALSE => <>(<<TRUE>>[x] = TRUE))` | 0 | 75 |
| `FALSE ~> (x = 7)` | 0 | 0 |
| `(x = 5) ~> (<<TRUE>>[x] = TRUE)` | 255 | 75 |
| `(IF FALSE THEN (<<TRUE>>[x] = TRUE) ~> FALSE ELSE FALSE) ~> FALSE` | 0 | 75 |

TLC's 255 in the fourth row is its evaluation of `Q`, which `x = 5` would need; the last row folds
to `FALSE ~> FALSE`.

### Left on v1.0.11

These variants still differ on `7895464e`; both columns give the exit status.

| Definitions | TLC | IronTLA |
| --- | --- | --- |
| `Prop == (1 = 2) ~> (<<TRUE>>[x] = TRUE)` | 0 | 75 |
| `Prop == [a \|-> FALSE].a ~> (<<TRUE>>[x] = TRUE)` | 0 | 75 |

### Rows at `v1.1.1`

Checked on 2026-12-23 with `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`),
the static x86-64 build of `make irontla-build` run on aarch64 Linux, against TLC `7c00e6c`;
FuzzTLA `53997db1`. `v1.1.0` gives TLC's result on `FALSE ~> Q`. Rows 2 and 5 above still exit 75,
and so do formulas that TLC reduces to `FALSE`:

| Definitions | TLC | IronTLA `v1.0.11` | IronTLA `v1.1.1` |
| --- | --- | --- | --- |
| `Prop == (\E q \in {} : x = q) ~> (Head(<<>>) = x)` | 0 | 75 | 75 |
| `Prop == (\E q \in {} : <>(x = q)) ~> (Head(<<>>) = x)` | 0 | 75 | 75 |
| `Prop == (IF 1 = 2 THEN x = 1 ELSE FALSE) ~> (Head(<<>>) = x)` | 0 | 75 | 75 |

The rows are the regression tests `irontla-017-v8` to `irontla-017-v10`. They use `EXTENDS
Integers, Sequences, FiniteSets`, and `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` and `Spec ==
Init /\ [][Next]_x` where a row does not define them.

## Expected behavior

IronTLA should not evaluate the consequent of `FALSE ~> Q`, as TLC does not.

## Impact

Found by running the reproductions of the other generic checkers' findings on IronTLA ([cross-check
report](../../docs/reports/cross-check-generic-checkers.md)). The reproductions of `tla-rs-006` and
`tlx-006` fail on IronTLA.
