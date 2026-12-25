---
state: closed
labels: [manyan]
---

# Manyan cannot filter a function set with an empty range over an infinite domain

## Summary

`[Nat -> {}]` is the empty set. TLC filters it to the empty set. Manyan tries to enumerate the
domain and stops with "Attempted to enumerate a set of the form [D -> R],but the domain D: Nat",
exit 75. A set map and a quantifier over the function set itself agree with TLC, as does a finite
domain.

[`manyan-020`](manyan-020.md) was the same defect without the filter, fixed in `v0.21.0`; that fix
does not cover the filter. All other checkers give TLC's result on rows 1 to 5.

Observed with Manyan `v0.34.0` (soasme/manyan `81f8aeaf296bb0081879da60eaa384fcaee1913e`,
2026-12-23), the version that `checkers/manyan` pins, built with `make manyan-build` on aarch64
Linux. No soasme/manyan issue found on 2026-12-23 covers it. The reference is TLC `7c00e6c`
(tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `53997db1`.

## Reproduction

`FilterEmptyFunctionSet.tla`:

```tla
---- MODULE FilterEmptyFunctionSet ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == {f \in [Nat -> {}] : TRUE} = {}
====
```

`FilterEmptyFunctionSet.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
manyan -workers 1 -deadlock -config FilterEmptyFunctionSet.cfg FilterEmptyFunctionSet.tla
```

Manyan exits 75:

```text
Error: Attempted to enumerate a set of the form [D -> R],but the domain D: Nat
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config FilterEmptyFunctionSet.cfg FilterEmptyFunctionSet` exits 0.

### Variants

Each row gives the definitions that replace those of the reproduction. A definition that a row does
not give is `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` or `Spec == Init /\ [][Next]_x`. The
rows are the regression tests `manyan-043-*`.

| Definitions | TLC | Manyan |
| --- | --- | --- |
| `Inv == {f \in [Nat -> {}] : TRUE} = {}` | 0 | 75 |
| `Inv == {f \in [Int -> {}] : f[1] = 1} = {}` | 0 | 75 |
| `Inv == {f \in [STRING -> {}] : TRUE} = {}` | 0 | 75 |
| `Inv == \A f \in {g \in [Nat -> {}] : TRUE} : FALSE` | 0 | 75 |
| `Inv == {f[1] : f \in [Nat -> {}]} = {}` | 0 | 0 |
| `Inv == \A f \in [Nat -> {}] : FALSE` | 0 | 0 |
| `Inv == {f \in [{1} -> {}] : TRUE} = {}` | 0 | 0 |

## Expected behavior

Manyan should recognize the empty function set in a filter, as it does elsewhere.

## Impact

Manyan rejects a model that TLC checks. An empty range is rare in specifications by hand, but can
come from the constants of a model.

## Resolution

Fixed in [Manyan v0.35.1](https://github.com/soasme/manyan/releases/tag/v0.35.1), by
[`0a74e4d2`](https://github.com/soasme/manyan/commit/0a74e4d259abfcc1e95e459fbab71a5e9f27914e): a filter of `[Nat -> {}]` is empty, as in TLC (soasme/manyan#254).
`v0.35.0` still fails tests of this finding and `v0.35.1` passes them.
`checkers/manyan` pins `v0.35.2` (soasme/manyan `333a64d45f3a2c372e86f14f5a98c895a7263df7`).

Rechecked on 2026-12-25 with `v0.35.2`, built by `make manyan-build` on x86_64 Linux,
against TLC `cc8aa01` (tlaplus/tlaplus `cc8aa015febd8504d74f19b475da489848af9de9`,
tla2tools 2026-12-24): the reproduction and every variant row give TLC's exit status.
FuzzTLA `b7b4710c`.
