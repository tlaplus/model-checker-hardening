---
state: open
labels: [manyan]
---

# Manyan evaluates `Q` of `(\E q \in {} : P) ~> Q`, which TLC never evaluates

## Summary

TLC replaces `\E q \in S : P` in a temporal formula by the disjunction over the elements of a
constant `S`. For an empty `S` this is `FALSE`, so `(\E q \in {} : P) ~> Q` holds and TLC never
evaluates `Q`. Manyan evaluates `Q` when it is a state predicate and stops on its error, exit 255.
With `=>` for `~>`, TLC rejects the property as a tautology, exit 77, and Manyan evaluates `Q` too.

Manyan evaluates `Q` only if `P` depends on the state: with `TRUE` for `P` it agrees with TLC.
Unlike everystate and tlx, Manyan drops `Q` for an `IF` with a constant condition that selects
`FALSE`. [`everystate-019`](../everystate/everystate-019.md) and [`tlx-033`](../tlx/tlx-033.md) are
the same defect. [`manyan-017`](manyan-017.md) was the case of `[]P ~> Q`.

Observed with Manyan `v0.34.0` (soasme/manyan `81f8aeaf296bb0081879da60eaa384fcaee1913e`,
2026-12-23), the version that `checkers/manyan` pins, built with `make manyan-build` on aarch64
Linux. No soasme/manyan issue found on 2026-12-23 covers it. The reference is TLC `7c00e6c`
(tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `53997db1`.

## Reproduction

`EmptyExists.tla`:

```tla
---- MODULE EmptyExists ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == (\E q \in {} : x = q) ~> (Head(<<>>) = x)
====
```

`EmptyExists.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
manyan -workers 1 -deadlock -config EmptyExists.cfg EmptyExists.tla
```

Manyan exits 255:

```text
Error: Attempted to apply Head to the empty sequence.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config EmptyExists.cfg EmptyExists` exits 0.

### Variants

Each row gives the definitions that replace those of the reproduction. A definition that a row does
not give is `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` or `Spec == Init /\ [][Next]_x`. The
rows are the regression tests `manyan-044-*`.

| Definitions | TLC | Manyan |
| --- | --- | --- |
| `Prop == (\E q \in {} : x = q) ~> (Head(<<>>) = x)` | 0 | 255 |
| `E == {}`, `Prop == (\E q \in E : x = q) ~> (Head(<<>>) = x)` | 0 | 255 |
| `Prop == (\E q \in {1} \ {1} : x = q) ~> (Head(<<>>) = x)` | 0 | 255 |
| `Prop == (\E q \in {} : x = q) ~> (x = 1 /\ Head(<<>>) = x)` | 0 | 255 |
| `Prop == (\E q \in {} : <>(x = q)) ~> (Head(<<>>) = x)` | 0 | 0 |
| `Prop == (IF 1 = 2 THEN x = 1 ELSE FALSE) ~> (Head(<<>>) = x)` | 0 | 0 |
| `Prop == (\E q \in {} : x = q) => <>(Head(<<>>) = x)` | 77 | 255 |
| `Prop == (\E q \in {} : TRUE) ~> (Head(<<>>) = x)` | 0 | 0 |
| `Prop == (\E q \in {} : x = q) ~> (x = 5)` | 0 | 0 |

## Expected behavior

Manyan should treat the quantifier over an empty constant set as `FALSE`, as it does for `FALSE ~>
Q`, and not evaluate `Q`.

## Impact

Manyan reports an evaluation error for a property that TLC checks without one. The shape is rare in
specifications by hand, but occurs when a constant set of a model is empty.
