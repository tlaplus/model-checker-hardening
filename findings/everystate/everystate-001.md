---
state: closed
labels: [everystate]
---

# everystate cannot evaluate `UNCHANGED` of an expression that contains a `LET`

## Summary

everystate reports "the identifier x is either undefined or not an operator" for
`UNCHANGED (LET y == x IN y)`, where `x` is a state variable. It exits 255 on the
next-state relation `Next == UNCHANGED (LET y == x IN y)`, and 76 when the same
expression is an invariant's `ENABLED UNCHANGED (LET y == x IN y)`. TLC checks both without
error. `UNCHANGED e` is `e' = e`, and everystate evaluates `(LET y == x IN y)' = x`
correctly, so the defect is in how it primes the operand of `UNCHANGED`.

Observed with everystate `v0.4.6` (mattzcarey/everystate
`d29a5f40b0c0f05a664d0fda877342ef8fb05564`, 2026-12-01), built with cargo 1.99.1 by
`make everystate-build` on aarch64 Linux; corpus96-everystate ran an x86-64 build of the same
revision. It reproduces on mattzcarey/everystate `d3cbb45b5521b27b9863282bbaeccc28c47c57b3`
(the head of `main` on 2026-12-03). The reference is TLC `faafd17` (tlaplus/tlaplus
`faafd1753ce53f89ea378419a697cfd2c905f3b7`, tla2tools 2026-12-01) on OpenJDK 25.0.5.1.
Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `26cae06e`.

Fixed in everystate by `17c87100`, released in `v0.4.7`, which gives TLC's exit status on the
reproduction and every variant row.

## Reproduction

`UnchangedLet.tla`:

```tla
---- MODULE UnchangedLet ----
VARIABLE x
Init == x = 0
Next == UNCHANGED (LET y == x IN y)
====
```

`UnchangedLet.cfg`:

```text
INIT Init
NEXT Next
```

```sh
everystate -workers 1 -deadlock -config UnchangedLet.cfg UnchangedLet.tla
```

everystate exits 255:

```text
Finished computing initial states: 1 distinct state generated at 2026-12-03 09:36:40.
Error: TLC threw an unexpected exception.
This was probably caused by an error in the spec or model.
See the User Output or TLC Console for clues to what happened.
The exception was a java.lang.RuntimeException
: In evaluation, the identifier x is either undefined or not an operator.
(evaluating the expression at line 4, col 29 to line 4, col 29 of module UnchangedLet)
Error: The behavior up to this point is:
State 1: <Initial predicate>
x = 0

1 states generated, 1 distinct states found, 0 states left on queue.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config UnchangedLet.cfg UnchangedLet`
exits 0 with `Model checking completed. No error has been found.` after 1 distinct state.

### Variants

The module extends `Integers` and checks `INVARIANT Inv`. "Error" is the error above;
everystate `d3cbb45` gives the same exit statuses as `v0.4.6`.

| `Next` | `Inv` | TLC | everystate |
| --- | --- | --- | --- |
| `UNCHANGED (LET y == x IN y)` | `TRUE` | no error | error, exit 255 |
| `UNCHANGED (LET y == 1 IN x)` | `TRUE` | no error | error, exit 255 |
| `UNCHANGED <<LET y == x IN y>>` | `TRUE` | no error | error, exit 255 |
| `(LET y == x IN y)' = x` | `TRUE` | no error | no error |
| `UNCHANGED x` | `ENABLED UNCHANGED (LET y == x IN y)` | no error | error, exit 76 |
| `UNCHANGED x` | `LET y == x IN ENABLED UNCHANGED y` | no error | no error |
| `UNCHANGED x` | `ENABLED ((LET y == x IN y)' = x)` | no error | no error |

## Expected behavior

everystate should evaluate `UNCHANGED e` as `e' = e` for every expression `e`, including one
that contains a `LET`.

## Impact

In corpus96-everystate, a 500,000-entry pbt campaign, the invariant of `e54c9ed1` is
`ENABLED (UNCHANGED (LET LocalOp4 == step IN step))`. TLC passed the entry; everystate
reported this error. FuzzTLA's printer writes `LET` wherever a generated operator has a local
definition, so any `UNCHANGED` over such an operator is affected.

## Resolution

everystate fixed this in `17c87100` (mattzcarey/everystate
`17c87100a4fc616e38aa02c5c9a52cbfec080127`, "UNCHANGED of a LET, an operator call or an
instance's tuple as in TLC", #157, 2026-12-09). Its parent `02283a4e` still fails the
reproduction and the second, third and fifth rows, with exit 75 since `53964d7d`
([`everystate-004`](everystate-004.md)), and `17c87100` passes them. Both were built with
`cargo build --release --locked --bin everystate` on aarch64 Linux.

Rechecked on 2026-12-09 with everystate `v0.4.7` (mattzcarey/everystate
`bebe03c3ca59a197176f4d373771cf75bcd0307e`, the head of `main`), which `main` pins, against TLC
`ee917f6` (tlaplus/tlaplus `ee917f66ce5cd75fe18845f5fdd9aa0dbdf41e9c`, tla2tools 2026-12-06),
with `-workers 1 -deadlock` as the preset runs it: the reproduction and every variant row exit
0, as TLC does, with TLC's number of distinct states. corpus96-everystate was not rerun. FuzzTLA
`fe7dfc63`.
