---
state: open
labels: [irontla]
---

# IronTLA gives a verdict for a fairness condition whose subscript reads a variable that the action leaves unassigned

## Summary

In `WF_<<x, y>>(A)` and `SF_<<x, y>>(A)`, `<<A>>_<<x, y>>` compares `<<x, y>>` with its next value.
If `A` does not say what the next value of `y` is, TLC cannot evaluate the comparison and exits
255, or 75 for `ENABLED <<A>>_<<x, y>>` in an invariant. IronTLA does not report the error. With a
guard in `A`, it reports a violated property, exit 13; in the specification it ignores the
condition or takes it as satisfied, exit 0. Without the guard it reports the error of a property,
exit 75.

[`irontla-038`](irontla-038.md), where the subscript does not read the unassigned variable, is
fixed in `v1.1.0`. `v1.0.11` passes on all rows. [`manyan-042`](../manyan/manyan-042.md) and
[`tla-rs-025`](../tla-rs/tla-rs-025.md) are similar. WarpSpec refuses such conditions as
unsupported, exit 1; ttla reports the error with exit 75.

Observed with IronTLA `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`, the
head of `main` on 2026-12-23), the version that `checkers/irontla` pins, as a static x86-64 build
of `make irontla-build` (LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1
-deadlock`, and compared with `v1.0.11` (`7895464e6f9dfe5fe926a0d4d2037859cd41e2f2`). No
miolini/irontla issue found on 2026-12-23 covers it. The reference is TLC `7c00e6c`
(tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `53997db1`.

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
irontla --no-aot --no-gpu -workers 1 -deadlock -config UnassignedSubscript.cfg UnassignedSubscript.tla
```

IronTLA exits 13:

```text
Error: Temporal properties Prop were violated.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config UnassignedSubscript.cfg UnassignedSubscript` exits 255:

```text
Error: The error occurred when TLC was evaluating the nested
```

### Variants

Each row gives the definitions that replace those of the reproduction. `Init` and `Next` are the
same in all rows, and `Spec` is the one of the reproduction unless a row gives it. The rows are the
regression tests `irontla-042-*`.

| Definitions | TLC | IronTLA `v1.0.11` | IronTLA `v1.1.1` |
| --- | --- | --- | --- |
| `Prop == SF_<<x, y>>(x < 2 /\ x' = x + 1)` | 255 | 0 | 13 |
| `Prop == WF_<<x, y>>(x < 2 /\ x' = x + 1)` | 255 | 0 | 13 |
| `Prop == SF_<<y, x>>(x < 2 /\ x' = x + 1)` | 255 | 0 | 13 |
| `Spec == Init /\ [][Next]_<<x, y>> /\ WF_<<x, y>>(x < 2 /\ x' = x + 1)`, `Prop == <>(x = 2)` | 255 | 0 | 0 |
| `Spec == Init /\ [][Next]_<<x, y>> /\ WF_<<x, y>>(x' = x + 1)`, `Prop == <>(x = 2)` | 255 | 0 | 0 |
| `Prop == WF_<<x, y>>(x' = x + 1)` | 255 | 0 | 75 |
| `Spec == Init /\ [][Next]_<<x, y>> /\ WF_<<x, y>>(x < 2 /\ x' = x + 1 /\ UNCHANGED y)`, `Prop == <>(x = 2)` | 0 | 0 | 0 |

## Expected behavior

IronTLA should report that the action does not assign `y`, and exit with an error status.

## Impact

IronTLA reports a counterexample or a pass for a fairness condition that has no meaning in TLC.
Forgetting `UNCHANGED y` in an action is a common mistake, and TLC's error shows it.
