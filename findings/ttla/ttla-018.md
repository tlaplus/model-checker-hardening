---
state: closed
labels: [ttla]
---

# ttla evaluates the value of a variant in the domain of an applied function, where TLC defers it

## Summary

FuzzTLA's `Variants` module defines `Variant(tag, v)` as the function constructor `[t \in {tag}
|-> v]`, so `VariantGetOrElse("A", Variant("B", v), d)` is `d` and needs only the domain of the
variant. TLC turns a function constructor into an explicit function, which evaluates its body,
unless its evaluation control is `KeepLazy`, which it sets while it evaluates the function of an
application `f[e]`, domain included ([`manyan-022`](../manyan/manyan-022.md)). So when the variant
is written in the domain of a function that is applied, TLC never evaluates `v`. ttla evaluates it,
for a function constructor and for a `LET` function definition alike, and stops with exit 75 when
`v` is undefined, where TLC passes. When the variant reaches the domain through an operator
parameter, as in [`tlx-014`](../tlx/tlx-014.md), ttla follows TLC.

[`ttla-006`](ttla-006.md), fixed in ttla 0.12.1, was the same difference for a variant taken from a
tuple. Manyan has the `LET` case only (`manyan-022`).

Observed with ttla 0.14.0 (voiys/tiger-tla `9185c1454ba6e29b47790460faca85bc01e139a1`, 2026-12-17,
the latest release; `main` adds only documentation and packaging), as its aarch64 Linux release
binary. The reference is TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`,
tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`b5e72e3a`. No voiys/tiger-tla issue covers it on 2026-12-18.

Fixed in [ttla v0.15.0](https://github.com/voiys/tiger-tla/releases/tag/v0.15.0) (`0af9205e`), by
[`8ab1d10b`](https://github.com/voiys/tiger-tla/commit/8ab1d10bf67bd318d47cdd089461cd03f2c00f8c):
variant values written in the domain of an applied function are evaluated lazily, matching TLC
`7c00e6c`.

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
```

```sh
ttla -workers 1 -deadlock -config VariantDomain.cfg VariantDomain.tla
```

ttla exits 75:

```text
Error: Attempted to evaluate a CASE expression in which none of the conditions were true.
(evaluating the expression at line 5, col 61 to line 5, col 79 of module VariantDomain)
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config VariantDomain.cfg VariantDomain` exits
0:

```text
Model checking completed. No error has been found.
```

### Variants

`V` stands for `VariantGetOrElse("A", Variant("B", CASE FALSE -> <<1>>), <<1, 2, 3>>)`, whose value
is `<<1, 2, 3>>`. Each row sets an operator definition and `Init`; the reproduction is the first.

| Definition, `Init` | TLC | ttla |
| --- | --- | --- |
| `x = LET r[t \in {V}] == Len(t) IN r[<<1, 2, 3>>]` | 0 | 75 |
| `x = LET r[t \in {Len(V)}] == t IN r[3]` | 0 | 75 |
| `x = [t \in {V} \|-> Len(t)][<<1, 2, 3>>]` | 0 | 75 |
| `x = LET r == [t \in {V} \|-> Len(t)] IN r[<<1, 2, 3>>]` | 0 | 75 |
| `LenOf(s) == LET r[t \in {s}] == Len(t) IN r[s]`, `x = LenOf(V)` | 0 | 0 |
| `x = LET r[t \in {V}] == Len(t) IN 3` | 0 | 0 |
| `x = Len(V)` | 75 | 75 |

In the last row TLC evaluates the variant too: `Len(V)` is not the function of an application.

## Expected behavior

ttla should evaluate a variant written in the domain of an applied function lazily, as TLC does.

## Impact

Found by running the reproductions of the other generic checkers' findings on ttla ([cross-check
report](../../docs/reports/cross-check-generic-checkers.md)). The reproduction of `manyan-022` fails
on ttla.
