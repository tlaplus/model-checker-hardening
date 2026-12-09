---
state: closed
labels: [everystate]
---

# everystate evaluates the consequent of `[]P ~> Q` when `[]P` never holds

## Summary

everystate reports an evaluation error in `Q` for `[]b ~> Q` on a specification in which `b`
is always `FALSE`. TLC never evaluates `Q` there and reports that the property holds, which
it does for any value of `Q`. When the antecedent is not an always formula, as in
`b ~> Q` or `<>b ~> Q`, TLC evaluates `Q` too, and both tools report the error.

This is the defect that Manyan had as
[`manyan-017`](../manyan/manyan-017.md), with the same reproduction.

Observed with everystate `v0.4.6` (mattzcarey/everystate
`d29a5f40b0c0f05a664d0fda877342ef8fb05564`, 2026-12-01), built with cargo 1.99.1 by
`make everystate-build` on aarch64 Linux; corpus96-everystate ran an x86-64 build of the same
revision. It reproduces on mattzcarey/everystate `d3cbb45b5521b27b9863282bbaeccc28c47c57b3`
(the head of `main` on 2026-12-03). The reference is TLC `faafd17` (tlaplus/tlaplus
`faafd1753ce53f89ea378419a697cfd2c905f3b7`, tla2tools 2026-12-01) on OpenJDK 25.0.5.1.
Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `26cae06e`.

Fixed in everystate by `a50a0e9a`, released in `v0.4.7`, which gives TLC's exit status on the
reproduction and every variant row.

## Reproduction

`EagerLeads.tla`:

```tla
---- MODULE EagerLeads ----
EXTENDS Integers, Sequences
VARIABLES x, b
Init == x = 0 /\ b = FALSE
Next == x < 2 /\ x' = x + 1 /\ b' = FALSE
Spec == Init /\ [][Next]_<<x, b>>
Prop == []b ~> (Head(<<>>) = x)
====
```

`EagerLeads.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
everystate -workers 1 -deadlock -config EagerLeads.cfg EagerLeads.tla
```

everystate exits 255:

```text
Checking temporal properties for the complete state space with 3 total distinct states at (2026-12-03 09:37:11)
Error: TLC threw an unexpected exception.
This was probably caused by an error in the spec or model.
See the User Output or TLC Console for clues to what happened.
The exception was a java.lang.RuntimeException
: Attempted to apply Head to the empty sequence.
3 states generated, 3 distinct states found, 0 states left on queue.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config EagerLeads.cfg EagerLeads`
exits 0 with `Model checking completed. No error has been found.`

### Variants

Each row is the body of `Prop ==` in the module above. "Error" is the `Head` error above;
everystate `d3cbb45` gives the same results as `v0.4.6`.

| Property | TLC | everystate |
| --- | --- | --- |
| `[]b ~> (Head(<<>>) = x)` | no error | error |
| `[]b ~> [](Head(<<>>) = x)` | no error | error |
| `[]b ~> <>(Head(<<>>) = x)` | no error | error |
| `[](x > x) ~> (Head(<<>>) = x)` | no error | error |
| `TRUE ~> ([]b ~> (Head(<<>>) = x))` | no error | error |
| `[]b ~> FALSE` | no error | no error |
| `b ~> (Head(<<>>) = x)` | error | error |
| `<>b ~> (Head(<<>>) = x)` | error | error |

The `[]b ~> FALSE` row shows that the property holds whatever `Q` is.

## Expected behavior

everystate should not evaluate `Q` on behaviors where `[]P` does not hold, as TLC does not,
and should report that `[]P ~> Q` holds when `[]P` never holds.

## Impact

In corpus96-everystate, a 500,000-entry pbt campaign, TLC passed two entries on which
everystate reported this error: `0f6af482`, whose property is
`TRUE ~> ([]([](step > step)) ~> Q)`, and `dd95cec5`, whose property is `[]var2 ~> Q`. In
both, `Q` contains an undefined expression; with `Q` replaced by `FALSE`, both tools pass.
everystate's report is a spurious error on a property that holds.

## Resolution

everystate fixed this in `a50a0e9a` (mattzcarey/everystate
`a50a0e9a06b766659e2fefa6898c639e35080890`, "Tableau predicates in TLC's order and in every
state, as TLC", #160, 2026-12-09). Its parent `55a0321a` still exits 255 on the first five
rows, and `a50a0e9a` exits 0 on them. Both were built with `cargo build --release --locked
--bin everystate` on aarch64 Linux.

Rechecked on 2026-12-09 with everystate `v0.4.7` (mattzcarey/everystate
`bebe03c3ca59a197176f4d373771cf75bcd0307e`, the head of `main`), which `main` pins, against TLC
`ee917f6` (tlaplus/tlaplus `ee917f66ce5cd75fe18845f5fdd9aa0dbdf41e9c`, tla2tools 2026-12-06),
with `-workers 1 -deadlock` as the preset runs it: the reproduction and every variant row give
TLC's exit status: 0 on the first six rows and 255 on the last two. corpus96-everystate was not
rerun. FuzzTLA `fe7dfc63`.
