---
state: closed
labels: [ttla]
---

# ttla evaluates `Q` of `(\E q \in {} : P) ~> Q`, which TLC never evaluates

## Summary

TLC replaces `\E q \in S : P` in a temporal formula by the disjunction over the elements of a
constant `S`. For an empty `S` this is `FALSE`, so `(\E q \in {} : P) ~> Q` holds and TLC never
evaluates `Q`. ttla `v0.17.0` evaluates `Q` when it is a state predicate and stops on its error,
exit 75. The same happens for an `IF` with a constant condition that selects `FALSE`, and with `=>`
for `~>`, where TLC rejects the property as a tautology, exit 77.

This is a regression from ttla `v0.15.0`, which reports no error on every row below (it passes the
tautology row instead of rejecting it). It also
reintroduces the broader evaluation-order defect of the closed [`ttla-011`](ttla-011.md): the same
head evaluates pruned predicates in the tests of `everystate-002`, `manyan-017`, `tla-rs-011` and
`tlx-028`. [`everystate-019`](../everystate/everystate-019.md) is the source finding;
[`manyan-044`](../manyan/manyan-044.md) and [`tlx-033`](../tlx/tlx-033.md) are the same defect in
other checkers.

Observed with ttla `v0.17.0` (voiys/tiger-tla `a88c51798672a8cd686c47cfecefb45d43195422`, the head
of `main` on 2026-12-23), built with `make ttla-build` on aarch64 Linux, and compared with the
pinned `v0.15.0` (`0af9205e88dd87715ff86aa307853bd237204952`), the former pin. No voiys/tiger-tla issue found on
2026-12-23 covers it. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `6c35221ec24cb6b6d1355b8535e6be4e82087d0c`.

## Reproduction

`EmptyExists.tla`:

```tla
---- MODULE EmptyExists ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == (\E q \in {} : x = q) ~> (Head(<<>>) = x)
====
```

`EmptyExists.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
ttla -workers 1 -deadlock -config EmptyExists.cfg EmptyExists.tla
```

ttla `v0.17.0` exits 75:

```text
Error: Evaluating a temporal property failed while checking liveness:
Attempted to apply Head to the empty sequence.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config EmptyExists.cfg EmptyExists` and ttla
`v0.15.0` exit 0.

### Variants

Each row gives the definitions that replace those of the reproduction. A definition that a row does
not give is `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` or `Spec == Init /\ [][Next]_x`. The
rows are the regression tests `ttla-034-*`.

| Definitions | TLC | ttla `v0.15.0` | ttla `v0.17.0` |
| --- | --- | --- | --- |
| `Prop == (\E q \in {} : x = q) ~> (Head(<<>>) = x)` | 0 | 0 | 75 |
| `E == {}`, `Prop == (\E q \in E : x = q) ~> (Head(<<>>) = x)` | 0 | 0 | 75 |
| `Prop == (\E q \in {1} \ {1} : x = q) ~> (Head(<<>>) = x)` | 0 | 0 | 75 |
| `Prop == (\E q \in {} : x = q) ~> (x = 1 /\ Head(<<>>) = x)` | 0 | 0 | 75 |
| `Prop == (\E q \in {} : <>(x = q)) ~> (Head(<<>>) = x)` | 0 | 0 | 0 |
| `Prop == (IF 1 = 2 THEN x = 1 ELSE FALSE) ~> (Head(<<>>) = x)` | 0 | 0 | 75 |
| `Prop == (\E q \in {} : x = q) => <>(Head(<<>>) = x)` | 77 | 0 | 75 |
| `Prop == (\E q \in {} : TRUE) ~> (Head(<<>>) = x)` | 0 | 0 | 0 |
| `Prop == (\E q \in {} : x = q) ~> (x = 5)` | 0 | 0 | 0 |

## Expected behavior

ttla should treat the quantifier over an empty constant set as `FALSE`, as it does for `FALSE ~> Q`,
and evaluate a state predicate only where TLC's tableau needs it.

## Impact

ttla reports an evaluation error for a property that TLC checks without one. The regression affects
both simple constant-folded antecedents and larger nested properties, so a property that held on
`v0.15.0` can stop the search after upgrading to `v0.17.0`.

## Resolution

ttla fixed this in [`c686f9a`](https://github.com/voiys/tiger-tla/commit/c686f9ae1997fd94c9600013b909bb7b8f3e6875),
"fix(eval,liveness,ir): resolve all 8 open fuzztla ttla issues (#686, #715-#718, #720-#722)".
`checkers/ttla` now pins `9071acfd7767e59868e933b07d96bef6188b4393`.

Rechecked on 2026-12-25 with `make ttla-build` (Zig 0.17.1 on aarch64 macOS) via
`script/regression.py` against TLC `7c00e6c` recorded in FuzzTLA `b7b4710c`: the reproduction and
all 9 variant rows (`ttla-034-*`) give TLC's exit status, along with the related pruned-predicate
tests in `everystate-002`, `manyan-017`, `tla-rs-011` and `tlx-028`.
