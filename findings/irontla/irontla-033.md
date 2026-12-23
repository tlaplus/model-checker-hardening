---
state: closed
labels: [irontla]
---

# IronTLA checks action properties on a step before the invariants of its new state

## Summary

On a new state, TLC checks the invariants first and the action properties `[][A]_v` of the step
after them. IronTLA checks the action properties first. If the step violates both, TLC reports the
invariant, exit 12, and IronTLA the property, exit 13. If the evaluation of `A` fails, IronTLA
stops with exit 75 and does not report the violated invariant; if the invariant fails to evaluate,
TLC reports that, exit 76, and IronTLA the violated property.

If the property also has a state-level or `[]P` conjunct that fails, or the initial state violates
the invariant, both tools agree.

Observed with IronTLA `v1.0.11` (miolini/irontla `7895464e6f9dfe5fe926a0d4d2037859cd41e2f2`, the
head of `main` on 2026-12-21) and `v1.0.1` (`99ab9899513f99fb6b4868e0c9e349e5951b3c3d`, the version
that corpus117-irontla runs and `checkers/irontla` pinned then), as static x86-64 builds of `make
irontla-build` (LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1 -deadlock`. No
miolini/irontla issue covers it on 2026-12-22. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `e7a6da78`.

## Reproduction

`ActionPropertyFirst.tla`:

```tla
---- MODULE ActionPropertyFirst ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == x < 1
Prop == [][x' = x + 2]_x
====
```

`ActionPropertyFirst.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
PROPERTY Prop
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config ActionPropertyFirst.cfg ActionPropertyFirst.tla
```

IronTLA exits 13:

```text
Error: Action property Prop is violated.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config ActionPropertyFirst.cfg
ActionPropertyFirst` exits 12:

```text
Error: Invariant Inv is violated.
```

### Variants

Each row gives the definitions that differ from the module above. The rows are the regression tests
`irontla-033-*`.

| Definitions | TLC | IronTLA `v1.0.1` | IronTLA `v1.0.11` |
| --- | --- | --- | --- |
| `Inv == x < 1`, `Prop == [][x' = x + 2]_x` | 12, violated | 13, violated | 13, violated |
| `Inv == <<1>>[x + 1] = 1`, `Prop == [][x' = x]_x` | 76, error | 13, violated | 13, violated |
| `Inv == x < 1`, `Prop == [][<<1>>[2] = 1]_x` | 12, violated | 75, error | 75, error |
| `Inv == x < 1`, `Prop == [][<<1>>[x + 2] = 1]_x` | 12, violated | 75, error | 75, error |
| `Inv == x < 1`, `Prop == [][CHOOSE y \in {} : TRUE]_x` | 12, violated | 75, error | 75, error |
| `Inv == x < 1`, `Prop == [](x < 1) /\ [][x' = x]_x` | 12, violated | 12, violated | 12, violated |
| `Init == x = 1`, `Inv == x < 1`, `Prop == [][x' = x]_x` | 12, violated | 12, violated | 12, violated |
| `Inv == x < 2`, `Prop == [][x' < 1]_x` | 13, violated | 13, violated | 13, violated |

## Expected behavior

IronTLA should check the invariants of a new state before the action properties of the step that
reaches it.

## Impact

Both tools report an error, but a different one, and the exit status is that of another kind of
error. In corpus117-irontla, 4 entries exit 75 where TLC reports the invariant, `1eb813cf`,
`6643289a`, `a4a2aa87` and `e2ab46f6`. The entries with 13 for 12 do not count as deviations,
because the campaign compares both as a counterexample.

## Resolution

IronTLA fixed this in
[`bc0a9d4a`](https://github.com/miolini/irontla/commit/bc0a9d4a1ca0e1f5fc7af59b77eddff3ec4ba4f3),
released as `v1.1.0`. `v1.0.11` fails the tests of this finding and `v1.1.0` passes them.
`checkers/irontla` pins `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`).

Rechecked on 2026-12-23 with `v1.1.1`, the static x86-64 build of `make irontla-build` run on
aarch64 Linux, against TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`,
tla2tools 2026-12-16): the reproduction and every variant row give TLC's exit status. So do three
further properties that are violated or undefined on the step to a state that violates the
invariant. FuzzTLA `53997db1`.
