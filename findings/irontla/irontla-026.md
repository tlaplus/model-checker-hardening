---
state: closed
labels: [irontla]
---

# IronTLA does not check `[]P` and `[][A]_v` when they are only a part of a property

## Summary

TLC splits a property into its conjuncts and checks `[]P` as an invariant and `[][A]_v` on every
step. IronTLA does so only if `[]P` is the whole body of the property. In `x = 0 /\ [](x < 1)`, in
a conjunction of two `[]P`, and in a property that names an operator defined as `[]P`, the formula
is never checked, and IronTLA exits 0. The liveness pass skips `[]P` there (`chk_box_safe_skip2` in
`src/checker.ll`) on the assumption that the safety pass has checked it.

Two more shapes lost their check after `v1.0.1`: a labelled `L :: []P`, since `2dbd4b6`, the fix of
[`irontla-019`](irontla-019.md), and `[]([]P)`, since `0758860`, which flattens nested operators
for [`irontla-005`](irontla-005.md). `v1.0.1` rejects the latter as unsupported. `IF FALSE THEN F
ELSE FALSE`, a property that no state satisfies, passes as well; there IronTLA loses the
state-level branch, as in [`irontla-002`](irontla-002.md).

Observed with IronTLA `v1.0.11` (miolini/irontla `7895464e6f9dfe5fe926a0d4d2037859cd41e2f2`, the
head of `main` on 2026-12-21) and `v1.0.1` (`99ab9899513f99fb6b4868e0c9e349e5951b3c3d`, the version
that corpus117-irontla runs and `checkers/irontla` pinned then), as static x86-64 builds of `make
irontla-build` (LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1 -deadlock`. No
miolini/irontla issue covers it on 2026-12-22. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `e7a6da78`.

## Reproduction

`SafetyConjunct.tla`:

```tla
---- MODULE SafetyConjunct ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == x = 0 /\ [](x < 1)
====
```

`SafetyConjunct.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config SafetyConjunct.cfg SafetyConjunct.tla
```

IronTLA exits 0:

```text
Model checking completed. No error has been found.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config SafetyConjunct.cfg SafetyConjunct`
exits 12:

```text
Error: Invariant line 7, col 18 to line 7, col 26 of module SafetyConjunct is violated.
```

### Variants

Each row gives the definitions that differ from the module above. The rows are the regression tests
`irontla-026-*`.

| Definitions | TLC | IronTLA `v1.0.1` | IronTLA `v1.0.11` |
| --- | --- | --- | --- |
| `Prop == x = 0 /\ [](x < 1)` | 12, violated | 0 | 0 |
| `Prop == [](x < 1) /\ [](x < 9)` | 12, violated | 0 | 0 |
| `Prop == [](x < 9) /\ [](x < 1)` | 12, violated | 0 | 0 |
| `Prop == [](x = 0) /\ <>(x = 0)` | 12, violated | 0 | 0 |
| `Prop == Q`, `Q == [](x < 1)` | 12, violated | 0 | 0 |
| `Prop == Q /\ TRUE`, `Q == [](x < 1)` | 12, violated | 0 | 0 |
| `Prop == \A q \in {1} : [](x < q)` | 12, violated | 0 | 0 |
| `Prop == \A q \in {1} : []FALSE` | 12, violated | 0 | 0 |
| `Prop == IF FALSE THEN <>FALSE ELSE FALSE` | 12, violated | 0 | 0 |
| `Prop == IF FALSE THEN [](x < 9) ELSE [](x < 1)` | 12, violated | 13, violated | 13, violated |
| `Prop == [](x < 9) /\ [][x' = x + 2]_x` | 13, violated | 0 | 0 |
| `Prop == L :: [](x = 0)` | 12, violated | 12, violated | 0 |
| `Prop == []([](x < 1))` | 12, violated | 75, error | 0 |
| `Prop == L :: ([]([]FALSE))` | 12, violated | 75, error | 0 |
| `Prop == [](x < 1)` | 12, violated | 12, violated | 12, violated |
| `Prop == x = 0 /\ [][x' = x + 2]_x` | 13, violated | 13, violated | 13, violated |
| `Prop == [](x < 1) /\ <>(x = 9)` | 12, violated | 13, violated | 13, violated |

### Rows at `v1.1.1`

Checked on 2026-12-23 with `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`),
the static x86-64 build of `make irontla-build` run on aarch64 Linux, against TLC `7c00e6c`;
FuzzTLA `53997db1`. `v1.1.1` gives TLC's result on the rows above. `[]P` under `=>`, `IF` and `LET`
is still checked only after the search, or not at all:

| Definitions | TLC | IronTLA `v1.0.11` | IronTLA `v1.1.1` |
| --- | --- | --- | --- |
| `Prop == (x = 0) => [](x < 2)` | 12 | 13 | 13 |
| `Prop == IF x = 0 THEN [](x < 2) ELSE TRUE` | 12 | 13 | 13 |
| `Prop == LET P == [](x < 2) IN P /\ <>(x = 0)` | 12 | 75 | 75 |

The rows are the regression tests `irontla-026-v18` to `irontla-026-v20`. They use `EXTENDS
Integers, Sequences, FiniteSets`, and `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` and `Spec ==
Init /\ [][Next]_x` where a row does not define them.

## Expected behavior

IronTLA should check every safety conjunct of a property, after expanding operators, labels, `IF`
and constant quantifiers, or reject the property.

## Impact

IronTLA reports success for violated safety properties. In corpus117-irontla, 195 entries pass on
`v1.0.11` where TLC reports a violation: 179 have `[]([]P)` as the property, 3 a label with it, 9
an `IF FALSE` and 4 a conjunction or quantifier, such as `c0e6e0c1`, `[]var0 /\ var0`. 180 of the
195 stopped as unsupported on `v1.0.1`. A property written as a conjunction of named invariants is
common in hand-written specifications.

## Resolution

IronTLA fixed this in
[`7dd13197`](https://github.com/miolini/irontla/commit/7dd13197c69c60901fd8911d5651b8e6de664d24),
released as `v1.1.2`. `v1.1.1` still fails tests of this finding and `v1.1.2` passes them.
`checkers/irontla` pins `v1.3.1` (miolini/irontla `53fe8412fc72f93b763bebebd84693fbb347cb7e`).

Rechecked on 2026-12-25 with `v1.3.1`, the static x86-64 build of `make irontla-build` run on
x86_64 Linux, against TLC `cc8aa01` (tlaplus/tlaplus `cc8aa015febd8504d74f19b475da489848af9de9`,
tla2tools 2026-12-24): the reproduction and every variant row give TLC's exit status.
FuzzTLA `b7b4710c`.
