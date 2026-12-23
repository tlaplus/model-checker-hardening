---
state: open
labels: [everystate]
---

# everystate evaluates an `ASSUME` that is not constant-level instead of rejecting it

## Summary

TLA+ requires the formula of an `ASSUME` to be constant-level. SANY rejects one that mentions a
variable, a primed variable or a temporal operator, and TLC exits 150 before it checks anything.
everystate evaluates the assumption instead. If the evaluation needs no variable, as in `TRUE \/ x
= 0`, the model is checked and passes, exit 0. Otherwise everystate reports that the assumption
fails or cannot be evaluated, exit 10.

The same defect in tla-rs is a known upstream issue, fabracht/tla-rs#328. Manyan, tlx and WarpSpec
reject the module as TLC does. everystate rejects an assumption that contains `ENABLED`.
[`irontla-041`](../irontla/irontla-041.md) and [`ttla-029`](../ttla/ttla-029.md) are the same
defect.

Observed with everystate `2ac4793` (mattzcarey/everystate
`2ac4793c49a5c90adf77b3951b0ef61733040488`, `v0.4.14`, the head of `main` on 2026-12-23), the
version that `checkers/everystate` pins, built with `make everystate-build` on aarch64 Linux. No
mattzcarey/everystate issue found on 2026-12-23 covers it. The reference is TLC `7c00e6c`
(tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `53997db1`.

## Reproduction

`NonconstantAssume.tla`:

```tla
---- MODULE NonconstantAssume ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
ASSUME TRUE \/ x = 0
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
====
```

`NonconstantAssume.cfg`:

```text
SPECIFICATION Spec
```

```sh
everystate -workers 1 -deadlock -config NonconstantAssume.cfg NonconstantAssume.tla
```

everystate exits 0.

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config NonconstantAssume.cfg NonconstantAssume` exits 150:

```text
Semantic errors: *** Errors: 1
```

### Variants

Each row gives the definitions that replace those of the reproduction. A definition that a row does
not give is `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` or `Spec == Init /\ [][Next]_x`. The
rows are the regression tests `everystate-017-*`.

| Definitions | TLC | everystate |
| --- | --- | --- |
| `ASSUME TRUE \/ x = 0` | 150 | 0 |
| `ASSUME x = 0 \/ TRUE` | 150 | 10 |
| `ASSUME x = 0` | 150 | 10 |
| `ASSUME x' = x' \/ TRUE` | 150 | 10 |
| `ASSUME []TRUE` | 150 | 10 |
| `Q == x >= 0`, `ASSUME TRUE \/ Q` | 150 | 0 |
| `ASSUME \A q \in {} : x = q` | 150 | 0 |
| `ASSUME ENABLED Next` | 150 | 150 |
| `A(v) == TRUE`, `ASSUME A(x)` | 0 | 0 |

## Expected behavior

everystate should check the level of each assumption and reject a module whose assumption is not
constant-level, exit 150.

## Impact

everystate accepts a specification that SANY rejects. An assumption about a variable is a mistake
of the author, which stays hidden when the evaluation happens to need no variable.
