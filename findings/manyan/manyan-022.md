---
state: closed
labels: [manyan]
---

# Manyan evaluates the domain of an applied `LET` function definition eagerly, where TLC keeps its function constructors lazy

## Summary

FuzzTLA's `Variants` module defines `Variant(tag, v)` as the function constructor `[t \in {tag}
|-> v]`, so `VariantGetOrElse("A", Variant("B", v), d)` is `d` and needs only the domain of the
variant. TLC turns a function constructor with an enumerable domain into an explicit function,
which evaluates its body, unless the evaluation control is `KeepLazy`. TLC sets `KeepLazy` when it
evaluates the function of an application `f[e]`, and a function defined by `LET r[t \in S] == e`
keeps it for everything evaluated while the definition is built, including `S`. So when the
variant is built in the domain `S` of an applied `LET` function definition, TLC never evaluates
`v`.

Manyan evaluates `v` there. When `v` is undefined, as `CASE FALSE -> <<1>>` is, Manyan stops with
TLC's evaluation error, exit 75, where TLC passes. Manyan follows TLC when the same domain belongs
to a function constructor `[t \in S |-> e]` that is applied, with or without a `LET` name, and in
every case where TLC itself evaluates `v`.

This is the shape of [`tlx-014`](../tlx/tlx-014.md), the first row of its table; Manyan follows
TLC on that finding's other rows. [lazy-function-constructor](../../conformance/lazy-function-constructor.md)
records TLC's order.

Observed with Manyan `v0.27.0` (soasme/manyan `faa057ba01223cb2b23511bc136f6e598b12036e`,
2026-12-14), the version that corpus114-manyan runs as an x86-64 build, and rerun on aarch64
builds of `make manyan-build`. It reproduces on soasme/manyan
`5d72daf440032b6fea2c8f77c6d95f052051da62` (version 0.30.0, the head of `main` on 2026-12-18).
No soasme/manyan issue covers it on 2026-12-18. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1.
Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `b5e72e3a`.

Fixed in [Manyan v0.30.1](https://github.com/soasme/manyan/releases/tag/v0.30.1), by
`8f3a82a`.

## Reproduction

`LetFunDomain.tla`, with FuzzTLA's `Variants.tla` (`src/main/resources/tla2sany/StandardModules/`)
in the same directory:

```tla
---- MODULE LetFunDomain ----
EXTENDS Integers, Sequences, Variants
VARIABLE x
Init == x = LET r[t \in {VariantGetOrElse("A", Variant("B", CASE FALSE -> <<1>>), <<1, 2, 3>>)}] == Len(t)
            IN r[<<1, 2, 3>>]
Next == UNCHANGED x
====
```

`LetFunDomain.cfg`:

```text
INIT Init
NEXT Next
```

```sh
manyan -workers 1 -deadlock -config LetFunDomain.cfg LetFunDomain.tla
```

Manyan exits 75; its fingerprint stack trace runs from the domain of `r` into `VariantGetOrElse`
and the `CASE`:

```text
Error: Attempted to evaluate a CASE with no conditions true.
line 4, col 61 to line 4, col 79 of module LetFunDomain
Error: TLC was unable to fingerprint.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config LetFunDomain.cfg LetFunDomain`
exits 0, with `x = 3`.

### Variants

`V` stands for `VariantGetOrElse("A", Variant("B", CASE FALSE -> <<1>>), <<1, 2, 3>>)`, whose
value is `<<1, 2, 3>>`. Each row sets an operator definition and `Init`; "error" is the `CASE`
error, exit 75, and the result is the same on `v0.27.0` and `5d72daf`.

| Definition | `Init` | TLC | Manyan |
| --- | --- | --- | --- |
| — | `x = LET r[t \in {V}] == Len(t) IN r[<<1, 2, 3>>]` | 0 | error |
| — | `x = LET r[t \in {Len(V)}] == t IN r[3]` | 0 | error |
| `LenOf(s) == LET r[t \in {s}] == Len(t) IN r[s]` | `x = LenOf(V)` | 0 | error |
| `F(n) == LET f[k \in 0..n] == k IN f[n]` | `x = F(IF 2 \in DOMAIN [u \in {1} \|-> CASE FALSE -> 1] THEN 0 ELSE 1)` | 0 | error |
| — | `x = LET r[t \in {V}] == Len(t) IN 3` | 0 | 0 |
| — | `x = [t \in {V} \|-> Len(t)][<<1, 2, 3>>]` | 0 | 0 |
| — | `x = LET r == [t \in {V} \|-> Len(t)] IN r[<<1, 2, 3>>]` | 0 | 0 |
| `LenAt(s) == LET r[t \in {1}] == Len(s) IN r[1]` | `x = LenAt(V)` | error | error |
| — | `x = Len(V)` | error | error |

The fourth row needs no variant: the function constructor is the operand of `DOMAIN`, which TLC
builds eagerly outside `KeepLazy` (`Init == x = IF 2 \in DOMAIN [u \in {1} |-> CASE FALSE -> 1]
THEN 0 ELSE 1` fails in both tools).

TLC's code, at `7c00e6c`:
- `Tool.java:2345`, `OPCODE_fa`: the function of an application is evaluated with
  `EvalControl.setKeepLazy(control)`.
- `Tool.java:2368-2393`, `OPCODE_fc`, `OPCODE_nrfs`, `OPCODE_rfs`: the domains are evaluated with
  the current control, and the constructor becomes an explicit function only when
  `!EvalControl.isKeepLazy(control)`.
- `FcnLambdaValue.java:94`, `makeRecursive`: a function defined by `r[t \in S] == e` keeps
  `KeepLazy` in its own control.

## Expected behavior

Manyan, which follows TLC's evaluation order elsewhere, should evaluate a function constructor in
the domain of an applied `LET` function definition lazily, as TLC does, and pass.

## Impact

In corpus114-manyan, 2 of the 71 aggregator deviations at 374,550 entries: TLC passed and
Manyan exited 75. Both reach the shape through the recursion library: `f645a48d` applies
`IntFactorial`, whose `LET fact[k \in 0..Clamp(n, 12)]` takes `n` from a `VariantGetOrElse`
whose variant value applies `Head` to `<<>>`, in the bound of an `\E` in `Next`; `fd5941f9`
applies `SeqReverseFun`, whose `LET rev[t \in {SubSeq(s, i, Len(s)) : ...}]` takes `s` from a
`VariantGetOrElse` whose variant value fails in `VariantGetUnsafe`, in the invariant. With
`Variant(t, v)` redefined as `IF v = v THEN [x \in {t} |-> v] ELSE [x \in {t} |-> v]`, which
forces `v`, TLC reports Manyan's error on both.

In the finished campaign, 1,001,101 entries, 11 more entries have this shape: 10 aggregator
deviations, where TLC passes or reports a violation and Manyan `v0.27.0` stops on the variant
value's error (for example `05463784`), and the Manyan crash `0f0a3e24`, exit 255 where TLC
reports an invariant violation. All 11 give Manyan `v0.27.0`'s result on the parent of
`8f3a82a` and TLC's exit status on `8f3a82a`.

## Resolution

Manyan fixed this in
[`8f3a82a`](https://github.com/soasme/manyan/commit/8f3a82a15adda131e942f1c8eed0efcc995e62a6), "A
function definition applied: its domain with KeepLazy, before the argument" (2026-12-19), first
released in [v0.30.1](https://github.com/soasme/manyan/releases/tag/v0.30.1): Manyan now computes
the domain of an applied function definition lazily, before the argument, as TLC does. The
`v0.30.1` changelog names this finding.

Rechecked on 2026-12-19 by building every code commit between soasme/manyan `5d72daf` and `2b31769`
(`v0.30.1`): the reproduction gives TLC's exit status from `8f3a82a` on and Manyan's earlier result
on its parent, and soasme/manyan `29cd986` gives TLC's exit status on the variant rows rerun.
