---
state: closed
labels: [manyan]
---

# Manyan exits 75 instead of 255 for a standard-module error in `Next` after a successor of the same state when a liveness property is checked

## Summary

In `x' = 1 \/ x' = 2 ^ (x - 1)` over `x = 0`, the first disjunct gives a successor and the second fails
with a standard-module error. TLC exits 255, as for every such error
([`tlc-002`](../TLC/tlc-002.md)). Manyan exits 75 when the model has a liveness property, here
`<>(x = 1)`. Without a property, with `[](x >= 0)`, or when the failing disjunct comes first, it exits
255. The error message is the same.

33 entries of corpus116-irontla exit 75 in Manyan and 255 in TLC with and without their property,
and Manyan's head agrees with TLC on them, for example `10c02f75` and `2ae50896`. Four of them were
bisected, all to the commit below.

Observed with Manyan `v0.30.1` (soasme/manyan `2b31769dbc86ae6edd67c404c53195c6cbb8441a`), the
version that corpus116-irontla runs as an x86-64 build, and rerun on aarch64 builds.
It reproduces on `v0.31.0` (`0d4916a`). The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `2fed2430`.

Fixed in [Manyan v0.32.0](https://github.com/soasme/manyan/releases/tag/v0.32.0), by
[`ad3eeb74`](https://github.com/soasme/manyan/commit/ad3eeb74a383cc0e83ad3b6a28d0171e21c8a1ee),
which keeps the evaluation state across a liveness check in the middle of the search. Its message
names another symptom, a trace whose last state is lost. Its parent `dd84a090` exits 75 on the
reproduction; `ad3eeb74`, `v0.32.0` and `8f16d2d` (0.33.0) exit 255.

## Reproduction

`ErrorAfterSuccessor.tla`:

```tla
---- MODULE ErrorAfterSuccessor ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x' = 1 \/ x' = 2 ^ (x - 1)
Spec == Init /\ [][Next]_x
Prop == <>(x = 1)
====
```

`ErrorAfterSuccessor.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config ErrorAfterSuccessor.cfg ErrorAfterSuccessor` exits 255:

```text
Error: The second argument of ^ should be a natural number, but instead it is:
-1
Error: The behavior up to this point is:
State 1: <Initial predicate>
x = 0

Error: The error occurred when TLC was evaluating the nested
expressions at the following positions:
0. Line 5, column 19 to line 5, column 34 in ErrorAfterSuccessor
1. Line 5, column 24 to line 5, column 34 in ErrorAfterSuccessor


2 states generated, 2 distinct states found, 1 states left on queue.
The depth of the complete state graph search is 2.
```

`manyan -workers 1 -deadlock -config ErrorAfterSuccessor.cfg ErrorAfterSuccessor.tla` exits 75 in `v0.30.1`:

```text
Error: The second argument of ^ should be a natural number, but instead it is:
-1
Error: The behavior up to this point is:
State 1: <Initial predicate>
x = 0


2 states generated, 2 distinct states found, 1 states left on queue.
The depth of the complete state graph search is 2.
```

### Variants

| `Next` and `Prop` | TLC | Manyan |
| --- | ---: | ---: |
| `x' = 1 \/ x' = 2 ^ (x - 1)`, `<>(x = 1)` | 255 | 75 |
| `x' = 1 \/ x' = x % x`, `<>(x = 1)` | 255 | 75 |
| `x' = 1 \/ x' = 2 ^ (x - 1)`, no `PROPERTY` | 255 | 255 |
| `x' = 1 \/ x' = 2 ^ (x - 1)`, `[](x >= 0)` | 255 | 255 |
| `x' = 2 ^ (x - 1) \/ x' = 1`, `<>(x = 1)` | 255 | 255 |
| `x' = 2 ^ (x - 1)`, `<>(x = 1)` | 255 | 255 |
| `x' = 1 \/ x' = Head(<<>>)`, `<>(x = 1)` | 255 | 255 |
| `x' \in {1, 2 ^ (x - 1)}`, `<>(x = 1)` | 255 | 255 |
| `x' = 1 \/ x' = <<1, 2>>[x]`, `<>(x = 1)` | 75 | 75 |

The rows are the regression tests `manyan-041-*`; the Manyan column is `v0.31.0`,
`v0.30.1` gives the same.

## Expected behavior

Manyan exits 255, as without the property.

## Impact

Only the exit status differs. A comparison of exit statuses reports a deviation although both
checkers print the same error.
