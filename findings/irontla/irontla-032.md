---
state: closed
labels: [irontla]
---

# IronTLA cannot use a function or set filter over `Int` or `Nat` as a value

## Summary

TLC keeps a function constructor `[y \in S |-> e]` and a filter `{n \in S : P}` unevaluated when
`S` is infinite. They can be bound by `LET`, passed to an operator, or held in a tuple or a set, as
long as only applications and membership tests are evaluated. IronTLA evaluates them at once and
stops, exit 75: `v1.0.11` with "Cannot enumerate infinite set", `v1.0.1` with "Undefined
identifier", by [`irontla-008`](irontla-008.md).

IronTLA accepts the constructor where it is applied directly, and a function defined as `F[y \in
Nat] == e`, but not `F == [y \in Nat |-> e]`. [`tla-rs-013`](../tla-rs/tla-rs-013.md) is a similar
limit of tla-rs.

Observed with IronTLA `v1.0.11` (miolini/irontla `7895464e6f9dfe5fe926a0d4d2037859cd41e2f2`, the
head of `main` on 2026-12-21) and `v1.0.1` (`99ab9899513f99fb6b4868e0c9e349e5951b3c3d`, the version
that corpus117-irontla runs and `checkers/irontla` pinned then), as static x86-64 builds of `make
irontla-build` (LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1 -deadlock`. No
miolini/irontla issue covers it on 2026-12-22. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `e7a6da78`.

## Reproduction

`InfiniteFunctionValue.tla`:

```tla
---- MODULE InfiniteFunctionValue ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == {[y \in Int |-> 1]} # {}
====
```

`InfiniteFunctionValue.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config InfiniteFunctionValue.cfg InfiniteFunctionValue.tla
```

IronTLA exits 75:

```text
Error: Cannot enumerate infinite set (line 7)
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config InfiniteFunctionValue.cfg
InfiniteFunctionValue` exits 0:

```text
Model checking completed. No error has been found.
```

### Variants

Each row gives the definitions that differ from the module above. The rows are the regression tests
`irontla-032-*`.

| Definitions | TLC | IronTLA `v1.0.1` | IronTLA `v1.0.11` |
| --- | --- | --- | --- |
| `Inv == {[y \in Int \|-> 1]} # {}` | 0 | 76, error | 75, error |
| `Inv == LET f == [y \in Nat \|-> y] IN f[3] = 3` | 0 | 76, error | 75, error |
| `Inv == <<[y \in Int \|-> 1]>>[1][2] = 1` | 0 | 76, error | 75, error |
| `Inv == \A f \in {[y \in Int \|-> y]} : f[3] = 3` | 0 | 76, error | 75, error |
| `Inv == \E s \in {{n \in Nat : n > 3}} : 4 \in s` | 0 | 76, error | 75, error |
| `Inv == F[3] = 3`, `F == [y \in Nat \|-> y]` | 0 | 76, error | 75, error |
| `Inv == G(F) = 3`, `F[y \in Nat] == y`, `G(f) == f[3]` | 0 | 76, error | 75, error |
| `Next == \E f \in {[y \in Int \|-> 1]} : x < 2 /\ x' = x + 1` | 0 | 75, error | 75, error |
| `Inv == F[3] = 3`, `F[y \in Nat] == y` | 0 | 0 | 0 |
| `Inv == [y \in Int \|-> y][3] = 3` | 0 | 76, error | 0 |
| `Inv == 4 \in {n \in Nat : n > 3}` | 0 | 0 | 0 |

## Expected behavior

IronTLA should keep a constructor or filter over an infinite set unevaluated until its values are
needed.

## Impact

`LET f == [y \in Nat |-> e] IN f[3]` and operators that take such a function are ordinary TLA+, and
IronTLA cannot check them. In corpus117-irontla, 3 entries stop on `v1.0.11` for this reason:
`a89711a0`, `65718be7` and `7ff1be1d`.

## Resolution

IronTLA fixed this in
[`bc0a9d4a`](https://github.com/miolini/irontla/commit/bc0a9d4a1ca0e1f5fc7af59b77eddff3ec4ba4f3),
released as `v1.1.0`. `v1.0.11` fails the tests of this finding and `v1.1.0` passes them.
`checkers/irontla` pins `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`).

Rechecked on 2026-12-23 with `v1.1.1`, the static x86-64 build of `make irontla-build` run on
aarch64 Linux, against TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`,
tla2tools 2026-12-16): the reproduction and every variant row give TLC's exit status. So do eight
further functions and filters, such as nested functions over `Nat` and `Int`. FuzzTLA `53997db1`.
