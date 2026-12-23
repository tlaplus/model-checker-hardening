---
state: closed
labels: [irontla]
---

# IronTLA reads `x \in S` in `Init` and `Next` as `FALSE` when it cannot enumerate `S`

## Summary

To compute states from `x \in S`, a checker has to enumerate `S`. If `S` is `Nat`, or not a set,
TLC stops: "In computing initial states, the right side of \IN is not enumerable", exit 75. IronTLA
generates no state and goes on. With `Init == x \in Nat` it finds 0 distinct states, checks no
invariant, and exits 0 with "No error has been found".

For a value that is not a set, such as `5` or `<<1>>`, both versions behave so. For `Nat` and
`Int`, `v1.0.1` stops with "Undefined identifier" ([`irontla-008`](irontla-008.md)); since
`4d4e59f`, the fix of that finding, they are values and pass silently. Under `\E`, and in a filter,
`SUBSET` or a function set over `Nat`, IronTLA reports the infinite set.

Observed with IronTLA `v1.0.11` (miolini/irontla `7895464e6f9dfe5fe926a0d4d2037859cd41e2f2`, the
head of `main` on 2026-12-21) and `v1.0.1` (`99ab9899513f99fb6b4868e0c9e349e5951b3c3d`, the version
that corpus117-irontla runs and `checkers/irontla` pinned then), as static x86-64 builds of `make
irontla-build` (LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1 -deadlock`. No
miolini/irontla issue covers it on 2026-12-22. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `e7a6da78`.

## Reproduction

`InfiniteInit.tla`:

```tla
---- MODULE InfiniteInit ----
EXTENDS Integers
VARIABLE x
Init == x \in Nat
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == x < 5
====
```

`InfiniteInit.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config InfiniteInit.cfg InfiniteInit.tla
```

IronTLA exits 0:

```text
Model checking completed. No error has been found.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config InfiniteInit.cfg InfiniteInit` exits
75:

```text
Error: In computing initial states, the right side of \IN is not enumerable.
```

### Variants

Each row gives the definitions that differ from the module above. The rows are the regression tests
`irontla-035-*`.

| Definitions | TLC | IronTLA `v1.0.1` | IronTLA `v1.0.11` |
| --- | --- | --- | --- |
| `Init == x \in Nat`, `Next == UNCHANGED x`, `Inv == x < 5` | 75, error | 75, error | 0 |
| `Init == x \in Int`, `Next == UNCHANGED x` | 75, error | 75, error | 0 |
| `Init == x \in 5`, `Next == UNCHANGED x` | 75, error | 0 | 0 |
| `Init == x \in <<1>>`, `Next == UNCHANGED x` | 75, error | 0 | 0 |
| `Init == x \in Nat /\ x < 2`, `Next == UNCHANGED x` | 75, error | 75, error | 0 |
| `Init == \E q \in Nat : x = q`, `Next == UNCHANGED x` | 75, error | 75, error | 75, error |
| `Init == x \in {q \in Nat : q < 2}`, `Next == UNCHANGED x` | 75, error | 75, error | 75, error |
| `Init == x \in SUBSET Nat`, `Next == UNCHANGED x` | 75, error | 75, error | 75, error |
| `Init == x \in [{1} -> Nat]`, `Next == UNCHANGED x` | 75, error | 75, error | 75, error |
| `Init == x \in Nat \cup {1}`, `Next == UNCHANGED x` | 75, error | 75, error | 0 |
| `Next == x' \in Nat`, `Inv == x < 5` | 75, error | 75, error | 0 |
| `Next == x' \in 5` | 75, error | 0 | 0 |
| `Next == \E q \in Nat : x' = q` | 75, error | 75, error | 75, error |
| `Init == x \in 0..1`, `Next == UNCHANGED x` | 0 | 0 | 0 |

## Expected behavior

IronTLA should stop with an error if the right side of `\in` is infinite or not a set when it
assigns a variable.

## Impact

IronTLA reports success without checking anything. `Init == x \in Nat`, with `Nat` meant to be
overridden in the configuration, is a common mistake, and the empty state graph is visible only in
the statistics. In corpus117-irontla, 3 entries show it on `v1.0.11`, `02febadb`, `b8cf1168` and
`c86c3f40`; TLC reports the error on them once a property that it cannot handle is removed. 310 more,
such as `4d1eebfd`, stop on `v1.0.1` as in TLC and give a verdict on `v1.0.11`.

## Resolution

IronTLA fixed this in
[`bc0a9d4a`](https://github.com/miolini/irontla/commit/bc0a9d4a1ca0e1f5fc7af59b77eddff3ec4ba4f3),
released as `v1.1.0`. `v1.0.11` fails the tests of this finding and `v1.1.0` passes them.
`checkers/irontla` pins `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`).

Rechecked on 2026-12-23 with `v1.1.1`, the static x86-64 build of `make irontla-build` run on
aarch64 Linux, against TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`,
tla2tools 2026-12-16): the reproduction and every variant row give TLC's exit status. So do seven
further sets, such as `Seq({1})`, `STRING` and `Nat \X {1}`. FuzzTLA `53997db1`.
