---
state: closed
labels: [irontla]
---

# IronTLA omits evaluation errors in the unselected parts of a tuple and under `DOMAIN`

## Summary

TLC evaluates all elements of a tuple before it selects one, and evaluates the body of a function
constructor whose `DOMAIN` it takes. An error there stops it with exit 75. IronTLA `v1.0.11`
evaluates only the selected element, and only the set of the constructor, and passes. In `Init` and
`Next` it keeps or generates states that TLC never reaches.

The lazy evaluation is new in `efcd945`, the fix of [`irontla-018`](irontla-018.md), which is about
the converse, bodies that TLC does not evaluate; `v1.0.1` reports the error on every row. Records,
comparisons and `LET` definitions still report it. [`manyan-012`](../manyan/manyan-012.md) and
[`everystate-007`](../everystate/everystate-007.md) are the same defect in other checkers.

Observed with IronTLA `v1.0.11` (miolini/irontla `7895464e6f9dfe5fe926a0d4d2037859cd41e2f2`, the
head of `main` on 2026-12-21) and `v1.0.1` (`99ab9899513f99fb6b4868e0c9e349e5951b3c3d`, the version
that corpus117-irontla runs and `checkers/irontla` pinned then), as static x86-64 builds of `make
irontla-build` (LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1 -deadlock`. No
miolini/irontla issue covers it on 2026-12-22. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `e7a6da78`.

## Reproduction

`SelectedElement.tla`:

```tla
---- MODULE SelectedElement ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == <<<<1>>[2], 1>>[2] = 1
====
```

`SelectedElement.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config SelectedElement.cfg SelectedElement.tla
```

IronTLA exits 0:

```text
Model checking completed. No error has been found.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config SelectedElement.cfg SelectedElement`
exits 75:

```text
Error: Attempted to access index 2 of tuple
```

### Variants

Each row gives the definitions that differ from the module above. The rows are the regression tests
`irontla-030-*`.

| Definitions | TLC | IronTLA `v1.0.1` | IronTLA `v1.0.11` |
| --- | --- | --- | --- |
| `Inv == <<<<1>>[2], 1>>[2] = 1` | 75, error | 76, error | 0 |
| `Inv == <<1, <<1>>[2]>>[1] = 1` | 75, error | 76, error | 0 |
| `Inv == DOMAIN [y \in {1} \|-> <<1>>[2]] = {1}` | 75, error | 76, error | 0 |
| `Inv == 1 \in DOMAIN [y \in {1} \|-> <<1>>[2]]` | 75, error | 76, error | 0 |
| `Inv == DOMAIN [y \in {1} \|-> <<1>>[x]] = {1}` | 75, error | 76, error | 0 |
| `Inv == DOMAIN <<<<1>>[2]>> = {1}` | 75, error | 76, error | 0 |
| `Init == x = <<<<1>>[2], 1>>[2]`, `Next == UNCHANGED x` | 75, error | 75, error | 0 |
| `Next == x < 2 /\ x' = x + 1 /\ DOMAIN [y \in {1} \|-> <<1>>[2]] = {1}` | 75, error | 75, error | 0 |
| `Inv == [A \|-> <<1>>[2], B \|-> 1].B = 1` | 75, error | 76, error | 75, error |
| `Inv == <<<<1>>[2]>> # <<>>` | 75, error | 76, error | 75, error |
| `Inv == [y \in {1, 2} \|-> <<1>>[y]] # <<>>` | 75, error | 76, error | 75, error |
| `Inv == LET f == [y \in {1} \|-> <<1>>[2]] IN DOMAIN f = {1}` | 75, error | 76, error | 75, error |

### Rows at `v1.1.1`

Checked on 2026-12-23 with `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`),
the static x86-64 build of `make irontla-build` run on aarch64 Linux, against TLC `7c00e6c`;
FuzzTLA `53997db1`. `v1.1.0` gives TLC's result on the rows above. A function constructor in an
unselected field of a record, and one in a set of sets, are not evaluated. Rows 1, 3 and 4 below
are regressions:

| Definitions | TLC | IronTLA `v1.0.11` | IronTLA `v1.1.1` |
| --- | --- | --- | --- |
| `Inv == [a \|-> [i \in {1} \|-> <<1>>[2]], b \|-> 5].b = 5` | 75 | 75 | 0 |
| `Inv == [a \|-> DOMAIN [i \in {1} \|-> <<1>>[2]], b \|-> 5].b = 5` | 75 | 0 | 0 |
| `Inv == [a \|-> {[i \in {1} \|-> <<1>>[2]]}, b \|-> 5].b = 5` | 75 | 75 | 0 |
| `F == [i \in {1} \|-> <<1>>[2]]`, `Inv == Cardinality({{<<F>>}}) = 1` | 75 | 75 | 0 |

The rows are the regression tests `irontla-030-v13` to `irontla-030-v16`. They use `EXTENDS
Integers, Sequences, FiniteSets`, and `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` and `Spec ==
Init /\ [][Next]_x` where a row does not define them.

## Expected behavior

IronTLA should evaluate every element of a tuple constructor, and the body of a constructor under
`DOMAIN`, where TLC does.

## Impact

IronTLA reports success for a specification that TLC rejects as undefined. The regression tests of
`manyan-012` and `everystate-007`, run on `v1.0.11`, showed it. In corpus117-irontla, 108 entries on
which TLC stops and `v1.0.11` gives a verdict have the error inside such an expression, as `d8c1d35a`.

## Resolution

IronTLA fixed this in
[`d40b1de8`](https://github.com/miolini/irontla/commit/d40b1de87aa0e52a0635c88d6cf5744df8da72de),
released as `v1.1.3`. `v1.1.2` still fails tests of this finding and `v1.1.3` passes them.
`checkers/irontla` pins `v1.3.1` (miolini/irontla `53fe8412fc72f93b763bebebd84693fbb347cb7e`).

Rechecked on 2026-12-25 with `v1.3.1`, the static x86-64 build of `make irontla-build` run on
x86_64 Linux, against TLC `cc8aa01` (tlaplus/tlaplus `cc8aa015febd8504d74f19b475da489848af9de9`,
tla2tools 2026-12-24): the reproduction and every variant row give TLC's exit status.
FuzzTLA `b7b4710c`.
