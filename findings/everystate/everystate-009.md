---
state: closed
labels: [everystate]
---

# everystate builds `UNION` of a set that holds `Int` or `Nat` where TLC defers it, and defers it where TLC builds it

## Summary

TLC and everystate both keep some `UNION S` values unevaluated, but not the same ones. Where
`S` holds `Int`, `Nat` or another infinite set next to a finite set, `UNION S` as an element of a
tuple or record makes everystate compare the infinite set with the finite one. It fails with
"Attempted to compare overridden value Int with non-overridden value" and exits 75, while TLC
keeps the value and passes. Where `S` holds only finite sets, one of which contains `Int`, TLC
builds `UNION S` at once. It fails with the same message, and everystate keeps the value and
passes. Where both tools need the elements of `UNION S`, both fail.

The same comparison in a set literal gives TLC's result in everystate since `v0.4.7`, and outside
a set literal since `2376fbf` (#170); see
[finite-set-containing-infinite-set](../../conformance/finite-set-containing-infinite-set.md#everystate).
everystate's CONFORMANCE.md notes that TLC keeps a `UNION` unevaluated until a state is
fingerprinted, but not this difference in where the operand is evaluated.

Observed with everystate `v0.4.7` (mattzcarey/everystate
`bebe03c3ca59a197176f4d373771cf75bcd0307e`, 2026-12-09) in corpus107-everystate, which ran an
x86-64 build of it. It reproduces on a build of the same revision and of `v0.4.11`
(mattzcarey/everystate `7c0442bc8422ff7484bd244442d81718d417c407`, 2026-12-12, the head of `main`
on 2026-12-13), both built with cargo 1.99.1 by `make everystate-build` on aarch64 Linux. The
reference is TLC `308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`,
tla2tools 2026-12-11) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved.
FuzzTLA `b8386c43`.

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
everystate -workers 1 -deadlock -config UnionOrder.cfg UnionOrder.tla
```

everystate exits 75:

```text
Computing initial states...
Error: Attempted to compare overridden value Int with non-overridden value:
{1}
(evaluating the expression at line 6, col 19 to line 6, col 28 of module UnionOrder)
While working on the initial state:
x = 0
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config UnionOrder.cfg UnionOrder` prints
"Model checking completed. No error has been found." and exits 0.

With `Inv == <<1, UNION {{Int, {1}}}>>[1] = 1`, the statuses swap. everystate exits 0, and TLC
exits 75:

```text
Computing initial states...
Error: Attempted to compare overridden value Int with non-overridden value:
{1}
While working on the initial state:
x = 0
```

### Variants

Each row is the body of `Inv` in the module above; the columns give the exit statuses.
everystate `v0.4.7` and `v0.4.11` agree on every row.

| `Inv` | TLC | everystate |
| --- | ---: | ---: |
| `<<1, UNION {Int, {1}}>>[1] = 1` | 0 | 75 |
| `<<1, UNION {{1}, Nat}>>[1] = 1` | 0 | 75 |
| `<<UNION {Int, {1}}>> # <<>>` | 0 | 75 |
| `<<1, UNION {{Int, {1}}}>>[1] = 1` | 75 | 0 |
| `[a \|-> 1, b \|-> UNION {{Int, {1}}}].a = 1` | 75 | 0 |
| `UNION {Int, {1}} # {}` | 75 | 75 |
| `1 \in UNION {Int, {1}}` | 75 | 75 |
| `<<1, UNION {Int, Nat}>>[1] = 1` | 0 | 0 |
| `<<1, {Int, {1}}>>[1] = 1` | 0 | 0 |
| `LET U == UNION {Int, {1}} IN TRUE` | 0 | 0 |

The rows are consistent with this reading: TLC builds `UNION S` at once when every element of
`S` is a finite set, which it can enumerate, and keeps it otherwise. everystate compares the
elements of `S` when `UNION S` becomes part of a tuple or record, and does not compare the
elements of the result.

## Expected behavior

everystate should build `UNION S`, and compare the elements of `S` and of the result, exactly
where TLC does, so that a set that mixes an infinite set with finite sets gives TLC's result.

## Impact

The corpus entry is `4c8713b9`. In the bound of an `\E` in the next-state action, a record has a
field `UNION {{Int, ...}}` that the action never reads. TLC fails on that field while it computes
the successors of the initial state, and exits 75. everystate explores 6 distinct states and
passes. It is 1 of the 1,328 deviations of corpus107-everystate that
remain on `v0.4.11`. The difference is narrow, but everystate treats a mix of infinite and finite
sets as TLC does everywhere else (#170).

## Resolution

everystate fixed this in
[`b0a4442c`](https://github.com/mattzcarey/everystate/commit/b0a4442c2a1cfc7f985b10fb4ee913abb42f393e),
"Evaluate temporal properties, function constructors and UNION as TLC does", released in `v0.4.14`.
Its parent `06b376b` fails tests of this finding. `checkers/everystate` pins `v0.4.14`
(mattzcarey/everystate `2ac4793c49a5c90adf77b3951b0ef61733040488`).

Rechecked on 2026-12-23 with `v0.4.14`, built by `make everystate-build` on aarch64 Linux, against
TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16):
the reproduction and every variant row give TLC's exit status. So do 12 further unions, such as
`UNION {SUBSET {1}, Int}` and a union in a function body. FuzzTLA `53997db1`.
