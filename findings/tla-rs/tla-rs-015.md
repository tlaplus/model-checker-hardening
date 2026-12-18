---
state: open
labels: [tla-rs]
---

# tla-rs evaluates the value of a variant in the domain of an applied function, where TLC defers it

## Summary

FuzzTLA's `Variants` module defines `Variant(tag, v)` as the function constructor `[t \in {tag}
|-> v]`, so `VariantGetOrElse("A", Variant("B", v), d)` is `d` and needs only the domain of the
variant. TLC keeps a function constructor lazy while it evaluates the function of an application
`f[e]`, domain included ([`manyan-022`](../manyan/manyan-022.md)), so it never evaluates `v`
when the variant is written in the domain of a function that is applied. tla-rs evaluates `v` and
stops with "no case matched", exit 75, where TLC passes, also when the variant reaches the domain
through an operator parameter as in [`tlx-014`](../tlx/tlx-014.md).

[`tla-rs-010`](tla-rs-010.md) records tla-rs's order for a constructor in a tuple and under
`DOMAIN`; this is the application context, which TLC treats separately.

Observed with tla-rs `ddadc76` (fabracht/tla-rs `ddadc76ad31db8bb522819be0ab6a232f83c281a`,
2026-12-17, the head of `main`), built natively on aarch64 Linux by `make tla-rs-build`, with the
arguments of `generic/tla-rs.toml`. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `b5e72e3a`. No fabracht/tla-rs issue covers it on
2026-12-18.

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
tla --allow-deadlock --config VariantDomain.cfg VariantDomain.tla
```

tla-rs exits 75:

```text
error: no case matched
   |
   = note: error occurred while evaluating Init
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config VariantDomain.cfg VariantDomain` exits
0:

```text
Model checking completed. No error has been found.
```

### Variants

`V` stands for `VariantGetOrElse("A", Variant("B", CASE FALSE -> <<1>>), <<1, 2, 3>>)`, whose value
is `<<1, 2, 3>>`. Each row sets an operator definition and `Init`; the reproduction is the first.

| Definition, `Init` | TLC | tla-rs |
| --- | --- | --- |
| `x = LET r[t \in {V}] == Len(t) IN r[<<1, 2, 3>>]` | 0 | 75 |
| `x = LET r[t \in {Len(V)}] == t IN r[3]` | 0 | 75 |
| `x = [t \in {V} \|-> Len(t)][<<1, 2, 3>>]` | 0 | 75 |
| `x = LET r == [t \in {V} \|-> Len(t)] IN r[<<1, 2, 3>>]` | 0 | 75 |
| `LenOf(s) == LET r[t \in {s}] == Len(t) IN r[s]`, `x = LenOf(V)` | 0 | 75 |
| `x = LET r[t \in {V}] == Len(t) IN 3` | 0 | 0 |
| `x = Len(V)` | 75 | 75 |

In the last row TLC evaluates the variant too: `Len(V)` is not the function of an application.

## Expected behavior

tla-rs should evaluate a variant in the domain of an applied function lazily, as TLC does.

## Impact

Found by running the reproductions of the other generic checkers' findings on tla-rs ([cross-check
report](../../docs/reports/cross-check-generic-checkers.md)). The reproductions of `manyan-022` and
`tlx-014` fail on tla-rs.
