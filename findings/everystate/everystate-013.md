---
state: closed
labels: [everystate]
---

# everystate rejects a labelled constant `FALSE` property part that TLC checks

## Summary

Before computing any state, TLC splits each `PROPERTY` into parts, looking through `LET`, operator
applications and conjunctions, and rejects a part that is the constant `FALSE` with "The spec is
trivially false because FALSE is false.", exit 151. Its split stops at a label: the labelled
formula is one part, which TLC checks, reporting a violation ([`tlc-028`](../TLC/tlc-028.md)).
everystate
looks through the label and rejects the property, exit 151, where TLC exits 13 or 12.

Manyan did the same until v0.29.2 ([`manyan-025`](../manyan/manyan-025.md)); tlx still does
([`tlx-021`](../tlx/tlx-021.md)).

Observed with everystate 0.4.13 (mattzcarey/everystate `dd2f6fb87f67991d9ce7bbaa52d88c33b7273b4e`,
2026-12-17, the head of `main`), built natively on aarch64 Linux by `make everystate-build`. The
reference is TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools
2026-12-16) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`b5e72e3a`. No mattzcarey/everystate issue covers it on 2026-12-18.

## Reproduction

`LabelledFalse.tla`:

```tla
---- MODULE LabelledFalse ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Never(v) == FALSE
Pick(a, b) == b
Prop == [](x >= 0) /\ lbl :: FALSE
====
```

`LabelledFalse.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
everystate -workers 1 -deadlock -config LabelledFalse.cfg LabelledFalse.tla
```

everystate exits 151:

```text
Error: The spec is trivially false because FALSE is false.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config LabelledFalse.cfg LabelledFalse` exits
13:

```text
Error: Property line 9, col 23 to line 9, col 34 of module LabelledFalse is violated by the initial state:
x = 0
```

### Variants

The rows of `tlc-028`; each replaces `Prop`, the reproduction is the first.

| `Prop` | TLC | everystate |
| --- | --- | --- |
| `[](x >= 0) /\ lbl :: FALSE` | 13 | 151 |
| `lbl :: ([](x >= 0) /\ FALSE)` | 12 | 151 |
| `lbl :: (LET y == x IN FALSE)` | 13 | 151 |
| `lbl :: Never(x)` | 13 | 151 |
| `LET y == x IN FALSE` | 151 | 151 |
| `[](x >= 0) /\ FALSE` | 151 | 151 |
| `lbl :: FALSE` | 151 | 151 |

## Expected behavior

everystate should split a property as TLC does, taking a labelled part whole, and check it.

## Impact

Found by running the reproductions of the other generic checkers' findings on everystate
([cross-check report](../../docs/reports/cross-check-generic-checkers.md)). The reproduction of
`manyan-025` fails on everystate.

## Resolution

everystate fixed this in
[`b0a4442c`](https://github.com/mattzcarey/everystate/commit/b0a4442c2a1cfc7f985b10fb4ee913abb42f393e),
"Evaluate temporal properties, function constructors and UNION as TLC does", released in `v0.4.14`.
Its parent `06b376b` fails tests of this finding. `checkers/everystate` pins `v0.4.14`
(mattzcarey/everystate `2ac4793c49a5c90adf77b3951b0ef61733040488`).

Rechecked on 2026-12-23 with `v0.4.14`, built by `make everystate-build` on aarch64 Linux, against
TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16):
the reproduction and every variant row give TLC's exit status. So do 12 further labels, such as
nested and quantified ones. FuzzTLA `53997db1`.
