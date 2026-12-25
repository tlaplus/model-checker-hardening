---
state: closed
labels: [irontla]
---

# IronTLA compares the elements of a set that TLC never builds

## Summary

TLC does not build a set or a `UNION` whose value is not needed, so `<<1, {1, "a"}>>[1]` is 1.
IronTLA builds the set, compares its elements and stops with "Attempted to compare incomparable
values", exit 75. The same happens for the domain `{Nat, {1}}` of an applied function.

This is a regression of `v1.1.0` for rows 1 to 3 and of `v1.1.1` for row 4: `v1.0.11` compared no
such values, also where TLC does ([`irontla-023`](irontla-023.md)).
[`everystate-009`](../everystate/everystate-009.md) was the same defect for `UNION`.

Observed with IronTLA `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`, the
head of `main` on 2026-12-23), the version that `checkers/irontla` pins, as a static x86-64 build
of `make irontla-build` (LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1
-deadlock`, and compared with `v1.0.11` (`7895464e6f9dfe5fe926a0d4d2037859cd41e2f2`). No
miolini/irontla issue found on 2026-12-23 covers it. The reference is TLC `7c00e6c`
(tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `53997db1`.

## Reproduction

`IncomparableUnneeded.tla`:

```tla
---- MODULE IncomparableUnneeded ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == <<1, {1, "a"}>>[1] = 1
====
```

`IncomparableUnneeded.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config IncomparableUnneeded.cfg IncomparableUnneeded.tla
```

IronTLA exits 75:

```text
Error: Attempted to compare incomparable values (line 7)
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config IncomparableUnneeded.cfg IncomparableUnneeded` exits 0.

### Variants

Each row gives the definitions that replace those of the reproduction. A definition that a row does
not give is `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` or `Spec == Init /\ [][Next]_x`. The
rows are the regression tests `irontla-044-*`.

| Definitions | TLC | IronTLA `v1.0.11` | IronTLA `v1.1.1` |
| --- | --- | --- | --- |
| `Inv == <<1, {1, "a"}>>[1] = 1` | 0 | 0 | 75 |
| `Inv == <<1, {Int, {1}}>>[1] = 1` | 0 | 0 | 75 |
| `Inv == <<1, UNION {Int, {1}}>>[1] = 1` | 0 | 0 | 75 |
| `Inv == 1 \in {1} \cup UNION {Int, {1}}` | 0 | 0 | 75 |
| `Inv == [i \in {1, 2} \|-> UNION {Int, {1}}] # <<>>` | 0 | 75 | 75 |
| `Inv == [e \in {Nat, {1}} \|-> TRUE][Nat]` | 0 | 75 | 75 |
| `Inv == <<1, {Nat, Int}>>[1] = 1` | 0 | 0 | 0 |
| `Inv == {1, "a"} # {}` | 75 | 75 | 75 |

## Expected behavior

IronTLA should build a set in an unselected part of a tuple or function only when its value is
needed.

## Impact

IronTLA rejects models that TLC checks. The rows are ill-typed or mix `Int` with finite sets, which
is rare in specifications by hand.

## Resolution

IronTLA fixed this in
[`7dd13197`](https://github.com/miolini/irontla/commit/7dd13197c69c60901fd8911d5651b8e6de664d24),
released as `v1.1.2`. `v1.1.1` still fails tests of this finding and `v1.1.2` passes them.
`checkers/irontla` pins `v1.3.1` (miolini/irontla `53fe8412fc72f93b763bebebd84693fbb347cb7e`).

Rechecked on 2026-12-25 with `v1.3.1`, the static x86-64 build of `make irontla-build` run on
x86_64 Linux, against TLC `cc8aa01` (tlaplus/tlaplus `cc8aa015febd8504d74f19b475da489848af9de9`,
tla2tools 2026-12-24): the reproduction and every variant row give TLC's exit status.
FuzzTLA `b7b4710c`.
