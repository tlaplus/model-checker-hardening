---
state: open
labels: [everystate]
---

# everystate cannot apply a function to `SUBSET Int` as its argument, which TLC evaluates

## Summary

A function whose domain contains `SUBSET Int`, such as `[e \in {SUBSET Int} |-> TRUE]`, is a
legal TLC value, and TLC applies it to `SUBSET Int`: the application is `TRUE`. TLC finds the
argument in the domain by comparing values, and `SUBSET Int` equals itself without being
enumerated. everystate stops with "Attempted to compute the number of elements in the overridden
value Int." and exits 75. The same holds for `SUBSET Nat`. With `Int` or `Nat` itself as the
argument, and for `SUBSET Int \in {SUBSET Int}`, everystate passes as TLC does.

This is a row of [`manyan-033`](../manyan/manyan-033.md), which Manyan prints with the same
message.

Observed with everystate `76d8caa` (mattzcarey/everystate
`76d8caab2acd72e00c83fb7c816bf9503b7ae78b`, after `v0.4.13`, the head of `main` on 2026-12-21),
built with `make everystate-build` on aarch64 Linux, and with `v0.4.9` (`101535b`), the revision
the regression tests record. No mattzcarey/everystate issue covers it on 2026-12-21. The
reference is TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools
2026-12-16) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`cdcbc467`.

## Reproduction

`SubsetIntArgument.tla`:

```tla
---- MODULE SubsetIntArgument ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == [e \in {SUBSET Int} |-> TRUE][SUBSET Int]
====
```

`SubsetIntArgument.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
everystate -workers 1 -deadlock -config SubsetIntArgument.cfg SubsetIntArgument.tla
```

everystate exits 75:

```text
Computing initial states...
Error: Attempted to compute the number of elements in the overridden value Int.
While working on the initial state:
x = 0
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config SubsetIntArgument.cfg
SubsetIntArgument` exits 0, after warning that `Inv` is a constant-level formula.

### Variants

Each row replaces `Inv`.

| `Inv` | TLC | everystate |
| --- | --- | --- |
| `[e \in {SUBSET Int} \|-> TRUE][SUBSET Int]` | 0 | 75 |
| `[e \in {SUBSET Nat} \|-> TRUE][SUBSET Nat]` | 0 | 75 |
| `[e \in {Int} \|-> TRUE][Int]` | 0 | 0 |
| `SUBSET Int \in {SUBSET Int}` | 0 | 0 |
| `{SUBSET Int} = {SUBSET Int}` | 0 | 0 |

## Expected behavior

everystate should apply the function as TLC does: find `SUBSET Int` in the domain by equality
and return the value of the body.

## Impact

Found by running the regression tests of `manyan-033` on everystate, in the second pass of the
[cross-check](../../docs/reports/cross-check-generic-checkers.md#5-second-pass-manyan-030-to-manyan-036):
`manyan-033-v4`.
