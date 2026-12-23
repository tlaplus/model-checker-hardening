---
state: closed
labels: [irontla]
---

# IronTLA evaluates constant invariants and properties before the search and stops on their errors

## Summary

TLC evaluates an invariant on a state. A constant invariant that fails to evaluate, such as
`<<1>>[2] = 1`, stops TLC only if there is an initial state, and only after the invariants before
it. IronTLA `v1.0.11` evaluates constant invariants and properties once before the search and stops
there, exit 75: when no initial state exists, where TLC exits 0; when an invariant is violated in
the initial state and the property fails, where TLC exits 12; and when another property is a
constant `FALSE`, where TLC exits 151.

The check is new in `41ee022`; `v1.0.1` agrees with TLC on all rows but the seventh. WarpSpec has
the same defect in the first form, [`warpspec-009`](../warpspec/warpspec-009.md).

Observed with IronTLA `v1.0.11` (miolini/irontla `7895464e6f9dfe5fe926a0d4d2037859cd41e2f2`, the
head of `main` on 2026-12-21) and `v1.0.1` (`99ab9899513f99fb6b4868e0c9e349e5951b3c3d`, the version
that corpus117-irontla runs and `checkers/irontla` pinned then), as static x86-64 builds of `make
irontla-build` (LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1 -deadlock`. No
miolini/irontla issue covers it on 2026-12-22. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `e7a6da78`.

## Reproduction

`ConstantBeforeSearch.tla`:

```tla
---- MODULE ConstantBeforeSearch ----
EXTENDS Integers
VARIABLE x
Init == x \in {}
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == <<1>>[2] = 1
====
```

`ConstantBeforeSearch.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config ConstantBeforeSearch.cfg ConstantBeforeSearch.tla
```

IronTLA exits 75:

```text
Error: Function applied off-dom (line 7)
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config ConstantBeforeSearch.cfg
ConstantBeforeSearch` exits 0:

```text
Model checking completed. No error has been found.
```

### Variants

Each row gives the definitions that differ from the module above. The rows are the regression tests
`irontla-029-*`.

| Definitions | TLC | IronTLA `v1.0.1` | IronTLA `v1.0.11` |
| --- | --- | --- | --- |
| `Init == x \in {}`, `Inv == <<1>>[2] = 1` | 0 | 0 | 75, error |
| `Init == x \in {}`, `Inv == (CHOOSE y \in {} : TRUE) = 1` | 0 | 0 | 75, error |
| `Init == x \in {}`, `Inv == CASE FALSE -> TRUE` | 0 | 0 | 75, error |
| `Init == x \in {}`, `Prop == <<1>>[2] = 1` | 0 | 0 | 75, error |
| `Inv == x = 1`, `Prop == <<1>>[2] = 1` | 12, violated | 12, violated | 75, error |
| `Inv == x = 1`, `Prop == <<1>>[2] = 1 /\ <>(x = 1)` | 12, violated | 12, violated | 75, error |
| `Inv == <<1>>[2] = 1`, `Prop == FALSE` | 151, trivially false | 76, error | 75, error |
| `Init == x = <<1>>[2]`, `Inv == CASE FALSE -> TRUE` | 75, error | 75, error | 75, error |
| `Inv == <<1>>[2] = 1` | 75, error | 76, error | 75, error |

## Expected behavior

An error in the check for constant formulas should be ignored there, and reported when the formula
is evaluated on a state.

## Impact

Among the entries of corpus117-irontla on which `v1.0.1` agrees with TLC, 437 stop with exit 75 on
`v1.0.11`: TLC passes on 247, such as `4c602c91`, and reports a counterexample on 190, such as
`4c7ade2f`. Among the deviations of `v1.0.1`, 13 entries that TLC rejects with exit 150 or 151 stop with exit 75 on
`v1.0.11`. At least 10 entries with an empty set of initial states and an invariant such as
`Head(<<>>)` stop as well, for example `c8730621`, and invariant violations are hidden in
`382fcbde` and `971cc9d5`.

## Resolution

IronTLA fixed this in
[`bc0a9d4a`](https://github.com/miolini/irontla/commit/bc0a9d4a1ca0e1f5fc7af59b77eddff3ec4ba4f3),
released as `v1.1.0`. `v1.0.11` fails the tests of this finding and `v1.1.0` passes them.
`checkers/irontla` pins `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`).

Rechecked on 2026-12-23 with `v1.1.1`, the static x86-64 build of `make irontla-build` run on
aarch64 Linux, against TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`,
tla2tools 2026-12-16): the reproduction and every variant row give TLC's exit status. So do four
further models without an initial state or with an error in `Next`. FuzzTLA `53997db1`.
