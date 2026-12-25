---
state: closed
labels: [ttla]
---

# ttla builds `UNION` where TLC defers it, and defers union where TLC builds it

## Summary

TLC keeps `UNION {Int, {1}}` unevaluated in an unselected tuple element, so `<<1, UNION {Int,
{1}}>>[1]` is 1. ttla `v0.17.0` builds the union, compares `Int` with `{1}` and exits 75. In the
opposite direction, TLC builds `UNION {{Int, {1}}}` and `{1} \cup {"a"}` and reports their
incomparable elements, while ttla keeps them unevaluated and passes.

The eager cases are regressions from ttla `v0.15.0`; the two deferred `UNION` cases already differ
on `v0.15.0`, and the deferred binary union is also a regression. This is the evaluation-order
defect of [`everystate-009`](../everystate/everystate-009.md). The eager rows also occur in
[`irontla-044`](../irontla/irontla-044.md), and the binary-union row comes from
[`tla-rs-020`](../tla-rs/tla-rs-020.md).

Observed with ttla `v0.17.0` (voiys/tiger-tla `a88c51798672a8cd686c47cfecefb45d43195422`, the head
of `main` on 2026-12-23), built with `make ttla-build` on aarch64 Linux, and compared with the
pinned `v0.15.0` (`0af9205e88dd87715ff86aa307853bd237204952`), the former pin. No voiys/tiger-tla issue found on
2026-12-23 covers it. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `6c35221ec24cb6b6d1355b8535e6be4e82087d0c`.

## Reproduction

`UnionOrder.tla`:

```tla
---- MODULE UnionOrder ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Inv == <<1, UNION {Int, {1}}>>[1] = 1
====
```

`UnionOrder.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
ttla -workers 1 -deadlock -config UnionOrder.cfg UnionOrder.tla
```

ttla `v0.17.0` exits 75:

```text
Error: Evaluating invariant Inv failed.
Attempted to compare overridden value Int with non-overridden value:
{1}
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config UnionOrder.cfg UnionOrder` and ttla
`v0.15.0` exit 0.

### Variants

Each row replaces `Inv`. The rows are the regression tests `ttla-035-*`; the last row uses
`MixedSet.tla`, whose `Next` is `UNCHANGED x` and whose specification is `Init /\ [][Next]_x`.

| `Inv` | TLC | ttla `v0.15.0` | ttla `v0.17.0` |
| --- | --- | --- | --- |
| `<<1, UNION {Int, {1}}>>[1] = 1` | 0 | 0 | 75 |
| `<<1, UNION {{1}, Nat}>>[1] = 1` | 0 | 0 | 75 |
| `<<UNION {Int, {1}}>> # <<>>` | 0 | 0 | 75 |
| `<<1, UNION {{Int, {1}}}>>[1] = 1` | 75 | 0 | 0 |
| `[a \|-> 1, b \|-> UNION {{Int, {1}}}].a = 1` | 75 | 0 | 0 |
| `UNION {Int, {1}} # {}` | 75 | 75 | 75 |
| `1 \in UNION {Int, {1}}` | 75 | 0 | 75 |
| `<<1, UNION {Int, Nat}>>[1] = 1` | 0 | 0 | 0 |
| `<<1, {Int, {1}}>>[1] = 1` | 0 | 0 | 0 |
| `LET U == UNION {Int, {1}} IN TRUE` | 0 | 0 | 0 |
| `({1} \cup {"a"}) # {}` | 75 | 75 | 0 |

## Expected behavior

ttla should build a union, and compare the elements of its operand and result, where TLC does. It
should neither evaluate an unneeded union nor postpone one whose elements TLC requires.

## Impact

Depending on where the same union occurs, ttla either rejects a model that TLC checks or passes a
model whose invariant TLC cannot evaluate. Upgrading to `v0.17.0` introduces both directions on
inputs that `v0.15.0` checked as TLC does.

## Resolution

ttla fixed this in [`c686f9a`](https://github.com/voiys/tiger-tla/commit/c686f9ae1997fd94c9600013b909bb7b8f3e6875),
"fix(eval,liveness,ir): resolve all 8 open fuzztla ttla issues (#686, #715-#718, #720-#722)".
`checkers/ttla` now pins `9071acfd7767e59868e933b07d96bef6188b4393`.

Rechecked on 2026-12-25 with `make ttla-build` (Zig 0.17.1 on aarch64 macOS) via
`script/regression.py` against TLC `7c00e6c` recorded in FuzzTLA `b7b4710c`: the reproduction and
all 11 variant rows (`ttla-035-*`) give TLC's exit status.
