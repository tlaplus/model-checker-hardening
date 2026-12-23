---
state: closed
labels: [warpspec]
---

# WarpSpec evaluates the value of a variant in the domain of an applied `LET` function definition

## Summary

FuzzTLA's `Variants` module defines `Variant(tag, v)` as the function constructor `[t \in {tag}
|-> v]`, so `VariantGetOrElse("A", Variant("B", v), d)` is `d` and needs only the domain of the
variant. TLC keeps a function constructor lazy while it evaluates the function of an application
`f[e]`, including the domain of a `LET` function definition
([`manyan-022`](../manyan/manyan-022.md)),
so it never evaluates `v` there. WarpSpec evaluates `v` and stops with "Evaluating Init failed: CASE
with no arm that can hold.", exit 75, where TLC passes.

This is the defect of `manyan-022`. WarpSpec's earlier lazy-constructor differences,
[`warpspec-003`](warpspec-003.md) and [`warpspec-011`](warpspec-011.md), concern a constructor in a
tuple and under `DOMAIN`.

Observed with WarpSpec 0.5.0 (praveenperera/warpspec `22207ce566c6d890d528d105a4d1439d75a6cd39`,
2026-12-14, the head of `master`), run as `warpspec check --cpu`, built natively on aarch64 Linux by
`make warpspec-build`. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `b5e72e3a`. No praveenperera/warpspec issue covers
it on 2026-12-18.

## Reproduction

`VariantDomain.tla`:

```tla
---- MODULE VariantDomain ----
EXTENDS Integers, Sequences, Variants
VARIABLE x

Init == x = LET r[t \in {VariantGetOrElse("A", Variant("B", CASE FALSE -> <<1>>), <<1, 2, 3>>)}] == Len(t) IN r[<<1, 2, 3>>]
Next == UNCHANGED x
====
```

`VariantDomain.cfg`:

```text
INIT Init
NEXT Next
CHECK_DEADLOCK FALSE
```

```sh
warpspec check --cpu --threads 1 VariantDomain.tla VariantDomain.cfg
```

WarpSpec exits 75:

```text
Error: Evaluating Init failed: CASE with no arm that can hold.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config VariantDomain.cfg VariantDomain` exits
0:

```text
Model checking completed. No error has been found.
```

### Variants

`V` stands for `VariantGetOrElse("A", Variant("B", CASE FALSE -> <<1>>), <<1, 2, 3>>)`, whose value
is `<<1, 2, 3>>`. Each row sets an operator definition and `Init`; the reproduction is the first.

| Definition, `Init` | TLC | WarpSpec |
| --- | --- | --- |
| `x = LET r[t \in {V}] == Len(t) IN r[<<1, 2, 3>>]` | 0 | 75 |
| `x = LET r[t \in {Len(V)}] == t IN r[3]` | 0 | 75 |
| `x = [t \in {V} \|-> Len(t)][<<1, 2, 3>>]` | 0 | 0 |
| `x = LET r == [t \in {V} \|-> Len(t)] IN r[<<1, 2, 3>>]` | 0 | 0 |
| `LenOf(s) == LET r[t \in {s}] == Len(t) IN r[s]`, `x = LenOf(V)` | 0 | 0 |
| `x = LET r[t \in {V}] == Len(t) IN 3` | 0 | 0 |
| `x = Len(V)` | 75 | 75 |

WarpSpec follows TLC when the variant is in the domain of an applied function constructor, also one
named by a `LET`, and when it reaches the domain through an operator parameter. In the last row TLC
evaluates the variant too: `Len(V)` is not the function of an application.

## Expected behavior

WarpSpec should evaluate a variant in the domain of an applied function lazily, as TLC does.

## Impact

Found by running the reproductions of the other generic checkers' findings on WarpSpec ([cross-check
report](../../docs/reports/cross-check-generic-checkers.md)). The reproduction of `manyan-022` fails
on WarpSpec.

## Resolution

WarpSpec fixed this between `22207ce` and `c10fd51`; the commit was not determined.
`checkers/warpspec` pins `fef03c7` (praveenperera/warpspec
`fef03c780c096c6319190effdb05e58911f00e65`).

Rechecked on 2026-12-23 with `fef03c7`, built by `make warpspec-build` on aarch64 Linux, against
TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16):
the reproduction and every variant row give TLC's exit status. So do two further `LET` functions
with `VariantTag` and `VariantGetOrElse`. FuzzTLA `53997db1`.
