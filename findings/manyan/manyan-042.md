---
state: closed
labels: [manyan]
---

# Manyan does not report that an action leaves a part of a fairness condition's subscript unassigned

## Summary

In `WF_<<x, y>>(A)` and `SF_<<x, y>>(A)`, `<<A>>_<<x, y>>` compares `<<x, y>>` with its next value.
If `A` does not say what the next value of `y` is, TLC cannot evaluate the comparison and exits
255, or 75 for `ENABLED <<A>>_<<x, y>>` in an invariant. Manyan compares the components of the
subscript from left to right and stops at the first one that changes. With `A` changing `x` and
`<<x, y>>` as the subscript, it never reads `y'`: it reports a violated property, exit 13, or
passes, exit 0. With `<<y, x>>` it reports the error (rows 3 and 10).

soasme/manyan#205 is about the message of the error in the cases in which Manyan reports it.
[`irontla-042`](../irontla/irontla-042.md) and [`tla-rs-025`](../tla-rs/tla-rs-025.md) are similar.
WarpSpec refuses such conditions as unsupported, exit 1; ttla reports the error with exit 75.

Observed with Manyan `v0.34.0` (soasme/manyan `81f8aeaf296bb0081879da60eaa384fcaee1913e`,
2026-12-23), the version that `checkers/manyan` pins, built with `make manyan-build` on aarch64
Linux. The reference is TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`,
tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`53997db1`.

## Reproduction

`UnassignedSubscript.tla`:

```tla
---- MODULE UnassignedSubscript ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLES x, y
Init == x = 0 /\ y = 0
Next == x < 2 /\ x' = x + 1 /\ UNCHANGED y
Spec == Init /\ [][Next]_<<x, y>>
Prop == SF_<<x, y>>(x < 2 /\ x' = x + 1)
====
```

`UnassignedSubscript.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
manyan -workers 1 -deadlock -config UnassignedSubscript.cfg UnassignedSubscript.tla
```

Manyan exits 13:

```text
Error: Temporal property Prop was violated.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config UnassignedSubscript.cfg UnassignedSubscript` exits 255:

```text
Error: The error occurred when TLC was evaluating the nested
```

### Variants

Each row gives the definitions that replace those of the reproduction. `Init` and `Next` are the
same in all rows, and `Spec` is the one of the reproduction unless a row gives it. The rows are the
regression tests `manyan-042-*`.

| Definitions | TLC | Manyan |
| --- | --- | --- |
| `Prop == SF_<<x, y>>(x < 2 /\ x' = x + 1)` | 255 | 13 |
| `Prop == WF_<<x, y>>(x < 2 /\ x' = x + 1)` | 255 | 13 |
| `Prop == SF_<<y, x>>(x < 2 /\ x' = x + 1)` | 255 | 255 |
| `Spec == Init /\ [][Next]_<<x, y>> /\ WF_<<x, y>>(x < 2 /\ x' = x + 1)`, `Prop == <>(x = 2)` | 255 | 0 |
| `Spec == Init /\ [][Next]_<<x, y>> /\ WF_<<x, y>>(x' = x + 1)`, `Prop == <>(x = 2)` | 255 | 0 |
| `Prop == WF_<<x, y>>(x' = x + 1)` | 255 | 13 |
| `Spec == Init /\ [][Next]_<<x, y>> /\ WF_<<x, y>>(x < 2 /\ x' = x + 1 /\ UNCHANGED y)`, `Prop == <>(x = 2)` | 0 | 0 |
| `Inv == ENABLED <<x' = x + 1>>_<<x, y>>` | 75 | 0 |
| `Inv == ENABLED <<x' = x + 1>>_<<x, <<y>>>>` | 75 | 0 |
| `Inv == ENABLED <<x' = x + 1>>_<<y, x>>` | 75 | 75 |

## Expected behavior

Manyan should evaluate all components of the subscript in the next state, and report that `y'` has
no value.

## Impact

Manyan gives a verdict on a fairness condition that TLC rejects. Forgetting `UNCHANGED y` in an
action is a common mistake, and TLC's error shows it.

## Resolution

Fixed in [Manyan v0.35.1](https://github.com/soasme/manyan/releases/tag/v0.35.1), by
[`0a74e4d2`](https://github.com/soasme/manyan/commit/0a74e4d259abfcc1e95e459fbab71a5e9f27914e):
`ENABLED <<A>>_v` takes the whole subscript tuple, and an unprimed part of it is TLC's error (soasme/manyan#253, soasme/manyan#205).
`v0.35.0` still fails tests of this finding and `v0.35.1` passes them.
`checkers/manyan` pins `v0.35.2` (soasme/manyan `333a64d45f3a2c372e86f14f5a98c895a7263df7`).

Rechecked on 2026-12-25 with `v0.35.2`, built by `make manyan-build` on x86_64 Linux,
against TLC `cc8aa01` (tlaplus/tlaplus `cc8aa015febd8504d74f19b475da489848af9de9`,
tla2tools 2026-12-24): the reproduction and every variant row give TLC's exit status.
FuzzTLA `b7b4710c`.
