---
state: closed
labels: [irontla]
---

# IronTLA enumerates `S \X T`, `[a : S]` and `[S -> T]` with an infinite part, which TLC keeps unevaluated

## Summary

TLC represents a Cartesian product, a set of records and a set of functions by their parts. It
finds that `{} \X Int` is empty, that `[{} -> Int]` is `{<<>>}`, and that `{1} \X Int` equals
itself without enumerating `Int`. IronTLA enumerates such a set wherever it is a value, and stops
with "Cannot enumerate infinite set", exit 75. `v1.0.1` stops too, with "Undefined identifier"
([`irontla-008`](irontla-008.md)).

A membership test directly in the set works, but not if the set is bound by `LET` first. The six
other generic checkers give TLC's result on every row. [`irontla-032`](irontla-032.md) is the same
limit for function constructors and filters.

Observed with IronTLA `v1.0.11` (miolini/irontla `7895464e6f9dfe5fe926a0d4d2037859cd41e2f2`, the
head of `main` on 2026-12-21 and the version that `checkers/irontla` pins) and `v1.0.1`
(`99ab9899513f99fb6b4868e0c9e349e5951b3c3d`, the version of corpus117-irontla), as static x86-64
builds of `make irontla-build` (LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers
1 -deadlock`. No miolini/irontla issue covers it on 2026-12-22. The reference is TLC `7c00e6c`
(tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `cfccf7a4`.

## Reproduction

`InfiniteProduct.tla`:

```tla
---- MODULE InfiniteProduct ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == {} \X Int = {}
====
```

`InfiniteProduct.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config InfiniteProduct.cfg InfiniteProduct.tla
```

IronTLA exits 75:

```text
Error: Cannot enumerate infinite set
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config InfiniteProduct.cfg InfiniteProduct`
exits 0:

```text
Model checking completed. No error has been found.
```

### Variants

Each row gives the definitions that differ from the module above. The rows are the regression tests
`irontla-036-*`.

| Definitions | TLC | IronTLA `v1.0.1` | IronTLA `v1.0.11` |
| --- | --- | --- | --- |
| `Inv == {} \X Int = {}` | 0 | 76, error | 75, error |
| `Inv == {1} \X Int = {1} \X Int` | 0 | 76, error | 75, error |
| `Inv == \A p \in {} \X Int : FALSE` | 0 | 76, error | 75, error |
| `Inv == IsFiniteSet({} \X Int)` | 0 | 76, error | 75, error |
| `Inv == {} \X Int \subseteq {<<1, 1>>}` | 0 | 76, error | 75, error |
| `Inv == [a : {}, b : Int] = {}` | 0 | 76, error | 75, error |
| `Inv == [a : Int] = [a : Int]` | 0 | 76, error | 75, error |
| `Inv == [{} -> Int] = {<<>>}` | 0 | 76, error | 75, error |
| `Inv == [Int -> {}] = {}` | 0 | 76, error | 75, error |
| `Inv == [Int -> {3}] = [Int -> {3}]` | 0 | 76, error | 75, error |
| `Inv == LET S == {1} \X Int IN <<1, 2>> \in S` | 0 | 76, error | 75, error |
| `Inv == <<1, 2>> \in {1} \X Int` | 0 | 0 | 0 |
| `Inv == [a \|-> 1] \in [a : Int]` | 0 | 0 | 0 |
| `Inv == <<1>> \in [{1} -> Int]` | 0 | 0 | 0 |
| `Next == x < 2 /\ ((\E p \in {} \X Int : x' = 5) \/ x' = x + 1)` | 0 | 75, error | 75, error |
| `Init == x = {} \X Int`, `Next == UNCHANGED x` | 0 | 75, error | 75, error |

### Rows at `v1.1.1`

Checked on 2026-12-23 with `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`),
the static x86-64 build of `make irontla-build` run on aarch64 Linux, against TLC `7c00e6c`;
FuzzTLA `53997db1`. `v1.1.0` gives TLC's result on the rows above, except that it accepts `{} \X
Int \subseteq ...` where SANY rejects the precedence. As elements of a set or as the argument of a
function, such sets are still enumerated:

| Definitions | TLC | IronTLA `v1.0.11` | IronTLA `v1.1.1` |
| --- | --- | --- | --- |
| `Inv == [e \in {SUBSET Int} \|-> TRUE][SUBSET Int]` | 0 | 75 | 75 |
| `Inv == [e \in {Seq({1})} \|-> TRUE][Seq({1})]` | 0 | 75 | 75 |
| `Inv == [e \in {{Nat}} \|-> TRUE][{Nat}]` | 0 | 0 | 75 |
| `Inv == SUBSET Int \in {SUBSET Int}` | 0 | 75 | 75 |

The rows are the regression tests `irontla-036-v17` to `irontla-036-v20`. They use `EXTENDS
Integers, Sequences, FiniteSets`, and `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` and `Spec ==
Init /\ [][Next]_x` where a row does not define them.

## Expected behavior

IronTLA should represent these sets by their parts, and enumerate them only if TLC does.

## Impact

IronTLA rejects models that TLC checks. Sets such as `[id : Nat, val : V]` named by a definition
are common in type invariants; where they are tested directly for membership, IronTLA works.

## Resolution

IronTLA fixed this in
[`d40b1de8`](https://github.com/miolini/irontla/commit/d40b1de87aa0e52a0635c88d6cf5744df8da72de),
released as `v1.1.3`. `v1.1.2` still fails tests of this finding and `v1.1.3` passes them.
`checkers/irontla` pins `v1.3.1` (miolini/irontla `53fe8412fc72f93b763bebebd84693fbb347cb7e`).

Rechecked on 2026-12-25 with `v1.3.1`, the static x86-64 build of `make irontla-build` run on
x86_64 Linux, against TLC `cc8aa01` (tlaplus/tlaplus `cc8aa015febd8504d74f19b475da489848af9de9`,
tla2tools 2026-12-24): the reproduction and every variant row give TLC's exit status.
FuzzTLA `b7b4710c`.
