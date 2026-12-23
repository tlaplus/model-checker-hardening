---
state: open
labels: [everystate]
---

# everystate does not evaluate the value of a variant that a function constructor reads through a parameter

## Summary

TLC evaluates the value of the variant `Variant("B", e)` when it is bound to a parameter or a `LET`
name that a function constructor reads, so an error in `e` stops it, exit 75. everystate keeps `e`
unevaluated there: `[t \in {1} |-> VariantTag(v)][1]` returns the tag, and the invariant passes,
exit 0.

everystate reports the error if the variant stands in the function constructor directly, or if the
parameter is read by a set constructor or without a constructor.
[`everystate-007`](everystate-007.md) was about function constructors that are evaluated too early
or too late, fixed in `v0.4.14`; [`tlx-014`](../tlx/tlx-014.md) was the similar defect of tlx.

Observed with everystate `2ac4793` (mattzcarey/everystate
`2ac4793c49a5c90adf77b3951b0ef61733040488`, `v0.4.14`, the head of `main` on 2026-12-23), the
version that `checkers/everystate` pins, built with `make everystate-build` on aarch64 Linux. No
mattzcarey/everystate issue found on 2026-12-23 covers it. The reference is TLC `7c00e6c`
(tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `53997db1`.

## Reproduction

`VariantParameter.tla`:

```tla
---- MODULE VariantParameter ----
EXTENDS Integers, Sequences, Variants
VARIABLE x
F(v) == [t \in {1} |-> VariantTag(v)][1]
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == F(Variant("B", <<1>>[2])) = "B"
====
```

`VariantParameter.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
everystate -workers 1 -deadlock -config VariantParameter.cfg VariantParameter.tla
```

everystate exits 0.

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config VariantParameter.cfg VariantParameter` exits 75:

```text
Error: Attempted to access index 2 of tuple
```

### Variants

Each row gives the definitions that replace those of the reproduction. A definition that a row does
not give is `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` or `Spec == Init /\ [][Next]_x`. The
rows are the regression tests `everystate-018-*`.

| Definitions | TLC | everystate |
| --- | --- | --- |
| `F(v) == [t \in {1} \|-> VariantTag(v)][1]`, `Inv == F(Variant("B", <<1>>[2])) = "B"` | 75 | 0 |
| `F(v) == LET r[t \in {1}] == VariantTag(v) IN r[1]`, `Inv == F(Variant("B", <<1>>[2])) = "B"` | 75 | 0 |
| `F(v) == [t \in {1} \|-> VariantGetOrElse("A", v, 5)][1]`, `Inv == F(Variant("B", <<1>>[2])) = 5` | 75 | 0 |
| `Inv == LET v == Variant("B", <<1>>[2]) IN [t \in {1} \|-> VariantTag(v)][1] = "B"` | 75 | 0 |
| `Inv == [t \in {1} \|-> VariantTag(Variant("B", <<1>>[2]))][1] = "B"` | 75 | 75 |
| `F(v) == VariantTag(v)`, `Inv == F(Variant("B", <<1>>[2])) = "B"` | 75 | 75 |
| `F(v) == {VariantTag(v) : t \in {1}}`, `Inv == F(Variant("B", <<1>>[2])) = {"B"}` | 75 | 75 |

## Expected behavior

everystate should evaluate the value of the variant when the function constructor reads it, and
exit 75.

## Impact

everystate passes an invariant that TLC cannot evaluate. It needs a variant whose value fails to
evaluate.
