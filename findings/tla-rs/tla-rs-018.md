---
state: open
labels: [tla-rs]
---

# tla-rs checks a labelled `[]P` property as an invariant, where TLC checks it as a temporal property

## Summary

TLC checks a `PROPERTY` of the form `[]P`, with `P` a state predicate, as an invariant on every
state of the search. A label on it, `L :: [](x = 1)`, makes TLC leave it to its liveness checker
instead. tla-rs looks through the label and checks the property as an invariant. When the search
also
meets an evaluation error, in a successor of a state that violates `P`, TLC stops on the error with
exit 75, and tla-rs reports the violation of the initial state with exit 12, "Invariant 0 (Prop)
violated!".

This is the first form of [`warpspec-007`](../warpspec/warpspec-007.md), and of
[`tlx-023`](../tlx/tlx-023.md).

Observed with tla-rs `ddadc76` (fabracht/tla-rs `ddadc76ad31db8bb522819be0ab6a232f83c281a`,
2026-12-17, the head of `main`), built natively on aarch64 Linux by `make tla-rs-build`, with the
arguments of `generic/tla-rs.toml`. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `b5e72e3a`. No fabracht/tla-rs issue covers it on
2026-12-18.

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
tla --allow-deadlock --config LabeledBox.cfg LabeledBox.tla
```

tla-rs exits 12:

```text
Invariant 1 (Prop) violated!

Counterexample trace (1 states):
  (* marks changed variables)

State 0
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

| `Next`, `Inv`, `Prop` | TLC | tla-rs |
| --- | --- | --- |
| `x' = CASE x = 1 -> 1`, `TRUE`, `L :: [](x = 1)` | 75 | 12 |
| `x' = CASE x = 1 -> 1`, `TRUE`, `[](x = 1)` | 12 | 12 |
| `x < 3 /\ x' = x + 1`, `TRUE`, `L :: [](x = 0)` | 12 | 12 |
| `x < 3 /\ x' = x + 1`, `IF x = 1 THEN <<1>>[2] = 1 ELSE TRUE`, `L :: [](x = 0)` | 76 | 76 |

Without the label both tools check `[]P` as an invariant; where the violation is the only failure,
both report it.

## Expected behavior

tla-rs should classify a labelled `[]P` as TLC does and check it as a temporal property.

## Impact

Found by running the reproductions of the other generic checkers' findings on tla-rs ([cross-check
report](../../docs/reports/cross-check-generic-checkers.md)).
