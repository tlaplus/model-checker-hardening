---
state: open
labels: [tla-rs]
---

# tla-rs does not report that a guarded fairness condition of the specification leaves a part of its subscript unassigned

## Summary

In `WF_<<x, y>>(A)` and `SF_<<x, y>>(A)`, `<<A>>_<<x, y>>` compares `<<x, y>>` with its next value.
If `A` does not say what the next value of `y` is, TLC cannot evaluate the comparison and exits
255, or 75 for `ENABLED <<A>>_<<x, y>>` in an invariant. tla-rs reports the error if the condition
is a property (row 7), or if `A` has no guard (row 5). For a condition of the specification whose
`A` is disabled by a guard in the last state, tla-rs passes, exit 0 (rows 1 to 4). It reports the
error again if the subscript is only `y` (row 6).

fabracht/tla-rs#436 reported that such conditions pass, and is closed as fixed; these rows remain
at the head of `main`. [`irontla-042`](../irontla/irontla-042.md) and
[`manyan-042`](../manyan/manyan-042.md) are similar. WarpSpec refuses such conditions as
unsupported, exit 1; ttla reports the error with exit 75.

Observed with tla-rs `527d764` (fabracht/tla-rs `527d764478527f3fd1d6e083331b664e86a2f49a`, the
head of `main` on 2026-12-23), the version that `checkers/tla-rs` pins, built with `make
tla-rs-build` on aarch64 Linux. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `53997db1`.

## Reproduction

`UnassignedSubscript.tla`:

```tla
---- MODULE UnassignedSubscript ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLES x, y
Init == x = 0 /\ y = 0
Next == x < 2 /\ x' = x + 1 /\ UNCHANGED y
Spec == Init /\ [][Next]_<<x, y>> /\ WF_<<x, y>>(x < 2 /\ x' = x + 1)
Prop == <>(x = 2)
====
```

`UnassignedSubscript.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
tla-rs --allow-deadlock --config UnassignedSubscript.cfg UnassignedSubscript.tla
```

tla-rs exits 0.

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config UnassignedSubscript.cfg UnassignedSubscript` exits 255:

```text
Error: The error occurred when TLC was evaluating the nested
```

### Variants

Each row gives the definitions that replace those of the reproduction. `Init` and `Next` are the
same in all rows, and `Spec` is the one of the reproduction unless a row gives it. The rows are the
regression tests `tla-rs-025-*`.

| Definitions | TLC | tla-rs |
| --- | --- | --- |
| `Spec == Init /\ [][Next]_<<x, y>> /\ WF_<<x, y>>(x < 2 /\ x' = x + 1)`, `Prop == <>(x = 2)` | 255 | 0 |
| `Spec == Init /\ [][Next]_<<x, y>> /\ SF_<<x, y>>(x < 2 /\ x' = x + 1)`, `Prop == <>(x = 2)` | 255 | 0 |
| `Spec == Init /\ [][Next]_<<x, y>> /\ WF_<<y, x>>(x < 2 /\ x' = x + 1)`, `Prop == <>(x = 2)` | 255 | 0 |
| `Spec == Init /\ [][Next]_<<x, y>> /\ WF_<<x, y>>(x < 1 /\ x' = x + 1)`, `Prop == <>(x = 1)` | 255 | 0 |
| `Spec == Init /\ [][Next]_<<x, y>> /\ WF_<<x, y>>(x' = x + 1)`, `Prop == <>(x = 2)` | 255 | 255 |
| `Spec == Init /\ [][Next]_<<x, y>> /\ WF_y(x < 2 /\ x' = x + 1)`, `Prop == <>(x = 2)` | 255 | 255 |
| `Prop == WF_<<x, y>>(x < 2 /\ x' = x + 1)` | 255 | 255 |

## Expected behavior

tla-rs should report that the action does not assign `y`, as it does in the other rows.

## Impact

tla-rs takes a fairness condition into account that TLC rejects, so a liveness property passes.
Forgetting `UNCHANGED y` in an action is a common mistake, and TLC's error shows it.
