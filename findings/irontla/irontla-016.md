---
state: closed
labels: [irontla]
---

# IronTLA skips the later bounds of a quantifier or set map when an earlier bound is empty

## Summary

TLC evaluates every bound of `\A x \in S, y \in T : P`, `\E x \in S, y \in T : P` and
`{e : x \in S, y \in T}` before it enumerates them, so an error in `T` stops TLC even when `S` is
empty. IronTLA evaluates `T` only for an element of `S`. When `S` is empty, it never evaluates `T`
and passes, where TLC stops with an evaluation error, exit 75.

This is the defect of [`tla-rs-009`](../tla-rs/tla-rs-009.md) and
[`manyan-027`](../manyan/manyan-027.md); IronTLA gives their result on every row.

Observed with IronTLA 1.0.6 (miolini/irontla `84fb49aaed28d91351c79fed0c5fe3c4c016cb4a`, 2026-12-18,
the head of `main`), run with `--no-aot --no-gpu` as the static x86-64 build of `make
irontla-build`; the pinned v0.17.1 (`5b91dac`) gives the same exit status on the reproduction. The
reference is TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools
2026-12-16) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`b5e72e3a`. No miolini/irontla issue covers it on 2026-12-18.

Partly fixed in [`v1.0.11`](https://github.com/miolini/irontla/releases/tag/v1.0.11) (`7895464e`),
checked against TLC `7c00e6c` on 2026-12-22. The later bound is now evaluated, but not checked to
be an enumerable set: `\A a \in {}, b \in Int : TRUE` and `\A a \in {}, b \in 5 : TRUE` pass,
where TLC exits 75.

## Reproduction

`EmptyBound.tla`:

```tla
---- MODULE EmptyBound ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == { a + b : a \in {}, b \in <<1, 2>>[x + 3] } = {}
====
```

`EmptyBound.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config EmptyBound.cfg EmptyBound.tla
```

IronTLA exits 0:

```text
Model checking completed. No error has been found.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config EmptyBound.cfg EmptyBound` exits 75:

```text
Error: Attempted to access index 3 of tuple
<<1, 2>>
which is out of bounds.
While working on the initial state:
x = 0

Error: TLC was unable to fingerprint.
```

### Variants

The rows of `tla-rs-009`; each replaces `Inv`, the reproduction is the first.

| `Inv` | TLC | IronTLA |
| --- | --- | --- |
| `{ a + b : a \in {}, b \in <<1, 2>>[x + 3] } = {}` | 75 | 0 |
| `{ a + b : a \in {}, b \in (CASE x > 5 -> {1}) } = {}` | 75 | 0 |
| `\A a \in {}, b \in <<1, 2>>[x + 3] : FALSE` | 75 | 0 |
| `~\E a \in {}, b \in <<1, 2>>[x + 3] : TRUE` | 75 | 0 |
| `{ a + b : b \in <<1, 2>>[x + 3], a \in {} } = {}` | 75 | 76 |
| `{ a + b : a \in {1}, b \in <<1, 2>>[x + 3] } = {}` | 75 | 76 |
| `\A a \in {} : \A b \in <<1, 2>>[x + 3] : FALSE` | 0 | 0 |

The last row writes the nesting explicitly, and there TLC does not evaluate `T` either.

### Left on v1.0.11

These variants still differ on `7895464e`; both columns give the exit status.

| Definitions | TLC | IronTLA |
| --- | --- | --- |
| `Inv == \A a \in {}, b \in Int : TRUE` | 75 | 0 |
| `Inv == \A a \in {}, b \in 5 : TRUE` | 75 | 0 |
| `Inv == { a + b : a \in {}, b \in Int } = {}` | 75 | 0 |

### Rows at `v1.1.1`

Checked on 2026-12-23 with `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`),
the static x86-64 build of `make irontla-build` run on aarch64 Linux, against TLC `7c00e6c`;
FuzzTLA `53997db1`. `v1.1.0` gives TLC's result on the rows above. A disjunct of `Next` whose first
bound is empty is still skipped:

| Definitions | TLC | IronTLA `v1.0.11` | IronTLA `v1.1.1` |
| --- | --- | --- | --- |
| `Next == (x < 2 /\ x' = x + 1) \/ (\E a \in {}, b \in <<1>>[2] : x' = a)` | 75 | 0 | 0 |

The rows are the regression tests `irontla-016-v11`. They use `EXTENDS Integers, Sequences,
FiniteSets`, and `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` and `Spec == Init /\ [][Next]_x`
where a row does not define them.

## Expected behavior

IronTLA should evaluate every bound before it enumerates any, as TLC does.

## Impact

Found by running the reproductions of the other generic checkers' findings on IronTLA ([cross-check
report](../../docs/reports/cross-check-generic-checkers.md)). The reproductions of `tla-rs-009` and
`manyan-027` pass on IronTLA.

## Resolution

IronTLA fixed this in
[`d40b1de8`](https://github.com/miolini/irontla/commit/d40b1de87aa0e52a0635c88d6cf5744df8da72de),
released as `v1.1.3`. `v1.1.2` still fails tests of this finding and `v1.1.3` passes them.
`checkers/irontla` pins `v1.3.1` (miolini/irontla `53fe8412fc72f93b763bebebd84693fbb347cb7e`).

Rechecked on 2026-12-25 with `v1.3.1`, the static x86-64 build of `make irontla-build` run on
x86_64 Linux, against TLC `cc8aa01` (tlaplus/tlaplus `cc8aa015febd8504d74f19b475da489848af9de9`,
tla2tools 2026-12-24): the reproduction and every variant row give TLC's exit status.
FuzzTLA `b7b4710c`.
