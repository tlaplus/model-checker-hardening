---
state: closed
labels: [irontla]
---

# IronTLA checks a labelled `[]P` property as an invariant, where TLC checks it as a temporal property

## Summary

TLC checks a `PROPERTY` of the form `[]P`, with `P` a state predicate, as an invariant on every
state of the search. A label on it, `L :: [](x = 1)`, makes TLC leave it to its liveness checker
instead. IronTLA looks through the label and checks the property as an invariant. When the search
also
meets an evaluation error, in a successor of a state that violates `P`, TLC stops on the error with
exit 75, and IronTLA reports the violation of the initial state with exit 12, "Invariant Prop is
violated".

This is the first form of [`warpspec-007`](../warpspec/warpspec-007.md), and of
[`tlx-023`](../tlx/tlx-023.md).

Observed with IronTLA 1.0.6 (miolini/irontla `84fb49aaed28d91351c79fed0c5fe3c4c016cb4a`, 2026-12-18,
the head of `main`), run with `--no-aot --no-gpu` as the static x86-64 build of `make
irontla-build`; the pinned v0.17.1 (`5b91dac`) gives the same exit status on the reproduction. The
reference is TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools
2026-12-16) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`b5e72e3a`. No miolini/irontla issue covers it on 2026-12-18.

Partly fixed in [`v1.0.11`](https://github.com/miolini/irontla/releases/tag/v1.0.11) (`7895464e`),
checked against TLC `7c00e6c` on 2026-12-22. The property is no longer checked as an invariant,
but it is not checked at all: `L :: [](x = 0)` passes where TLC reports the violation, exit 12
([`irontla-026`](irontla-026.md)).

## Reproduction

`LabeledBox.tla`:

```tla
---- MODULE LabeledBox ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' = CASE x = 1 -> 1
Spec == Init /\ [][Next]_x
Inv == TRUE
Prop == L :: [](x = 1)
====
```

`LabeledBox.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config LabeledBox.cfg LabeledBox.tla
```

IronTLA exits 12:

```text
Error: Invariant Prop is violated.
Error: The behavior up to this point is:
State 1: <Initial predicate>
x = 0
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config LabeledBox.cfg LabeledBox` exits 75:

```text
: Attempted to evaluate a CASE with no conditions true.
line 5, col 14 to line 5, col 28 of module LabeledBox
Error: The behavior up to this point is:
State 1: <Initial predicate>
x = 0

Error: Temporal property Prop was violated.
```

### Variants

The rows of `warpspec-007` for a labelled `[]P`; each replaces `Next`, an added `INVARIANT Inv` and
`Prop`. The reproduction is the first.

| `Next`, `Inv`, `Prop` | TLC | IronTLA |
| --- | --- | --- |
| `x' = CASE x = 1 -> 1`, `TRUE`, `L :: [](x = 1)` | 75 | 12 |
| `x' = CASE x = 1 -> 1`, `TRUE`, `[](x = 1)` | 12 | 12 |
| `x < 3 /\ x' = x + 1`, `TRUE`, `L :: [](x = 0)` | 12 | 12 |
| `x < 3 /\ x' = x + 1`, `IF x = 1 THEN <<1>>[2] = 1 ELSE TRUE`, `L :: [](x = 0)` | 76 | 76 |

Without the label both tools check `[]P` as an invariant; where the violation is the only failure,
both report it.

## Expected behavior

IronTLA should classify a labelled `[]P` as TLC does and check it as a temporal property.

## Impact

Found by running the reproductions of the other generic checkers' findings on IronTLA ([cross-check
report](../../docs/reports/cross-check-generic-checkers.md)).

## Resolution

IronTLA fixed this in
[`0716ce1e`](https://github.com/miolini/irontla/commit/0716ce1ec873aeba45a3f3e9fe0b286ecebd6146),
released as `v1.1.1`. `v1.1.0` still fails tests of this finding and `v1.1.1` passes them.
`checkers/irontla` pins `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`).

Rechecked on 2026-12-23 with `v1.1.1`, the static x86-64 build of `make irontla-build` run on
aarch64 Linux, against TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`,
tla2tools 2026-12-16): the reproduction and every variant row give TLC's exit status. So do five
further labels, such as one with a parameter and one behind a definition. FuzzTLA `53997db1`.
