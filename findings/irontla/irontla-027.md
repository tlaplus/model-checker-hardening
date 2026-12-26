---
state: closed
labels: [irontla]
---

# IronTLA rejects a constant `TRUE` property as a tautology, where TLC checks the model

## Summary

TLC exits 77, "Temporal formula is a tautology", only for a property with a temporal operator whose
negation its tableau finds unsatisfiable. A property that is a constant `TRUE` is a state-level
conjunct, which TLC evaluates on the initial states; the check of the model goes on. IronTLA
evaluates constant properties before the search and exits 77 on `TRUE`, so it checks nothing: with
a violated invariant, TLC exits 12 and IronTLA 77.

The check is new in `0758860`, for the literal `TRUE`, and covers all constant expressions since
`41ee022`; both address [`irontla-006`](irontla-006.md). `v1.0.1` agrees with TLC. Conversely, the
properties that TLC does reject as tautologies, such as `FALSE => [](x < 1)`, still pass on
`v1.0.11`.

Observed with IronTLA `v1.0.11` (miolini/irontla `7895464e6f9dfe5fe926a0d4d2037859cd41e2f2`, the
head of `main` on 2026-12-21) and `v1.0.1` (`99ab9899513f99fb6b4868e0c9e349e5951b3c3d`, the version
that corpus117-irontla runs and `checkers/irontla` pinned then), as static x86-64 builds of `make
irontla-build` (LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1 -deadlock`. No
miolini/irontla issue covers it on 2026-12-22. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `e7a6da78`.

## Reproduction

`ConstantTrueProperty.tla`:

```tla
---- MODULE ConstantTrueProperty ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == TRUE
====
```

`ConstantTrueProperty.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config ConstantTrueProperty.cfg ConstantTrueProperty.tla
```

IronTLA exits 77:

```text
Error: Temporal property Prop is a tautology
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config ConstantTrueProperty.cfg
ConstantTrueProperty` exits 0:

```text
Model checking completed. No error has been found.
```

### Variants

Each row gives the definitions that differ from the module above. The rows are the regression tests
`irontla-027-*`.

| Definitions | TLC | IronTLA `v1.0.1` | IronTLA `v1.0.11` |
| --- | --- | --- | --- |
| `Prop == TRUE` | 0 | 0 | 77, tautology |
| `Prop == 1 = 1` | 0 | 0 | 77, tautology |
| `Prop == TRUE /\ TRUE` | 0 | 0 | 77, tautology |
| `Prop == \A q \in {1} : TRUE` | 0 | 0 | 77, tautology |
| `Prop == L :: TRUE` | 0 | 0 | 77, tautology |
| `Inv == x < 9`, `Prop == TRUE` | 0 | 0 | 77, tautology |
| `Inv == x < 1`, `Prop == TRUE` | 12, violated | 12, violated | 77, tautology |
| `Prop == []TRUE` | 0 | 0 | 0 |
| `Prop == FALSE => x = 0` | 0 | 0 | 0 |
| `Prop == LET z == x IN TRUE` | 0 | 0 | 0 |
| `Prop == FALSE => [](x < 1)` | 77, tautology | 0 | 0 |
| `Prop == IF FALSE THEN [](x < 1) ELSE TRUE` | 77, tautology | 0 | 0 |

### Rows at `v1.1.1`

Checked on 2026-12-23 with `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`),
the static x86-64 build of `make irontla-build` run on aarch64 Linux, against TLC `7c00e6c`;
FuzzTLA `53997db1`. `v1.1.1` gives TLC's result on the rows above, but now rejects `<>TRUE` as a
tautology, exit 77, a regression of `v1.1.0`:

| Definitions | TLC | IronTLA `v1.0.11` | IronTLA `v1.1.1` |
| --- | --- | --- | --- |
| `Prop == <>TRUE` | 0 | 0 | 77 |
| `Prop == <>(1 = 1)` | 0 | 0 | 77 |

The rows are the regression tests `irontla-027-v13` to `irontla-027-v14`. They use `EXTENDS
Integers, Sequences, FiniteSets`, and `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` and `Spec ==
Init /\ [][Next]_x` where a row does not define them.

## Expected behavior

IronTLA should accept a property without temporal operators that evaluates to `TRUE`, and exit 77
only where TLC does.

## Impact

5,391 entries of corpus117-irontla stop with exit 77 on `v1.0.11`: TLC passes on 2,626, reports a
counterexample on 1,380, which IronTLA hides, and stops on an error on 1,385. A constant property is rare in hand-written
specifications, but occurs when a property is switched off by a constant.

## Resolution

IronTLA fixed this in
[`7dd13197`](https://github.com/miolini/irontla/commit/7dd13197c69c60901fd8911d5651b8e6de664d24),
released as `v1.1.2`. `v1.1.1` still fails tests of this finding and `v1.1.2` passes them.
`checkers/irontla` pins `v1.3.1` (miolini/irontla `53fe8412fc72f93b763bebebd84693fbb347cb7e`).

Rechecked on 2026-12-25 with `v1.3.1`, the static x86-64 build of `make irontla-build` run on
x86_64 Linux, against TLC `cc8aa01` (tlaplus/tlaplus `cc8aa015febd8504d74f19b475da489848af9de9`,
tla2tools 2026-12-24): the reproduction and every variant row give TLC's exit status.
FuzzTLA `b7b4710c`.
