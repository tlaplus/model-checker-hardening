---
state: open
labels: [irontla]
---

# IronTLA evaluates state predicates of a nested temporal property that TLC never needs

## Summary

TLC checks `[]P ~> Q` and `(P ~> Q) ~> R` with a tableau and evaluates a state predicate only in the nodes
that contain it. If `P` of `[]P ~> Q` is false in every state, TLC passes without evaluating `Q`; if `R` of
`(P ~> Q) ~> R` is always true, it passes without evaluating `P` or `Q`. IronTLA `v1.0.11` evaluates every
state predicate of the property on the states and stops when one fails, exit 75, on a property that holds
whatever its value is.

IronTLA evaluates these properties since `v1.0.11`; earlier versions stop with "unsupported node"
([`irontla-005`](irontla-005.md)). [`irontla-017`](irontla-017.md) is about `Q` of `FALSE ~> Q`, which
`v1.0.11` recognizes for the literal `FALSE`. The same defect was filed for Manyan
([`manyan-017`](../manyan/manyan-017.md)), everystate ([`everystate-002`](../everystate/everystate-002.md)),
tla-rs ([`tla-rs-011`](../tla-rs/tla-rs-011.md)) and tlx ([`tlx-018`](../tlx/tlx-018.md),
[`tlx-028`](../tlx/tlx-028.md)).

Observed with IronTLA `v1.0.11` (miolini/irontla `7895464e6f9dfe5fe926a0d4d2037859cd41e2f2`, the
head of `main` on 2026-12-22 and the version that `checkers/irontla` pins), as the static x86-64 build of
`make irontla-build` (LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1 -deadlock`. No
miolini/irontla issue covers it on 2026-12-22. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `f5dff289`.

## Reproduction

`UnneededPredicate.tla`:

```tla
---- MODULE UnneededPredicate ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
P == Head(<<>>) = x
Q == x >= 0
Prop == [](x > 5) ~> P
====
```

`UnneededPredicate.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config UnneededPredicate.cfg UnneededPredicate.tla
```

IronTLA exits 75:

```text
Error: Head/Tail on empty seq (line 7)
Error: Temporal property not checked: unsupported node (line 9)
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config UnneededPredicate.cfg UnneededPredicate`
exits 0:

```text
Model checking completed. No error has been found.
```

### Variants

Each row replaces `Prop`. The rows are the regression tests `irontla-040-*`; the third is `tlx-028-v6`.

| `Prop` | TLC | IronTLA |
| --- | --- | --- |
| `[](x > 5) ~> P` | 0 | 75, error |
| `[](x > 5) => <>P` | 0 | 75, error |
| `(P ~> FALSE) ~> Q` | 0 | 75, error |
| `((x = 1) ~> P) ~> Q` | 0 | 75, error |
| `(P ~> P) ~> Q` | 0 | 75, error |
| `[](P => <>FALSE) ~> Q` | 0 | 75, error |
| `[](x >= 0) ~> P` | 255, error | 75, error |
| `[](x > 5) ~> (x = 7)` | 0 | 0 |
| `((x = 1) ~> (x = 7)) ~> Q` | 0 | 0 |

In the seventh row TLC needs `P` as well; its exit 255 is [`tlc-010`](../TLC/tlc-010.md).

### Rows at `v1.1.1`

Checked on 2026-12-23 with `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`),
the static x86-64 build of `make irontla-build` run on aarch64 Linux, against TLC `7c00e6c`;
FuzzTLA `53997db1`. `v1.1.0` gives TLC's result on the rows above, with exit 75 for 255 in one row.
These differ, the second a regression that misses the error:

| Definitions | TLC | IronTLA `v1.0.11` | IronTLA `v1.1.1` |
| --- | --- | --- | --- |
| `Prop == [](x > 5) ~> [](Head(<<>>) = x)` | 0 | 75 | 75 |
| `Prop == (<>[](x = 7)) ~> (Head(<<>>) = x)` | 255 | 75 | 0 |

The rows are the regression tests `irontla-040-v10` to `irontla-040-v11`. They use `EXTENDS
Integers, Sequences, FiniteSets`, and `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` and `Spec ==
Init /\ [][Next]_x` where a row does not define them.

## Expected behavior

IronTLA should evaluate a state predicate only where the check of the property needs its value, and pass the
rows that TLC passes.

## Impact

IronTLA rejects properties that hold. Found by running the tests of `tlx-028` on IronTLA
([cross-check](../../docs/reports/cross-check-generic-checkers.md#7-fourth-pass-tlx-028-to-tlx-031)). The
reproductions of `manyan-017` and `tla-rs-011` fail in the same way since `v1.0.11`.
