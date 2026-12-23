---
state: closed
labels: [everystate]
---

# everystate gives two different sets of integers the same state fingerprint and drops one of the states

## Summary

everystate identifies a state by a 64-bit fingerprint and does not compare the states themselves.
The word that stands for a set in that fingerprint is the sum, modulo 2^64, of a term per element,
and the term of an integer is one multiplication of a near-linear function of it. Small sets of
integers therefore collide far more often than a random 64-bit hash allows: `{32, 222}` and
`{121, 137}` have the same word. A state that differs from a state already found only in such a set
is taken as known. everystate does not explore it or check invariants in it, and so it reports no
error for a specification that TLC shows violates an invariant. It prints a fingerprint collision
probability of 1.1E-19 for the run.

Observed with everystate `v0.4.7` (mattzcarey/everystate
`bebe03c3ca59a197176f4d373771cf75bcd0307e`, 2026-12-09) in corpus103-everystate. It reproduces on
`fa1dad3` (mattzcarey/everystate `fa1dad38bf6fcbd4fb44690d7b485adc8315cbbe`, 2026-12-11, the head of
`main`) and on every earlier build back to `v0.4.6` (`d29a5f40b0c0`), all built with cargo 1.99.1 by
`make everystate-build` on aarch64 Linux, with one worker and with four. The set term `elem_term`
dates from `d1e6c48` ("Search on value ids", #65, 2026-11-30). The reference is TLC `ee917f6`
(tlaplus/tlaplus `ee917f66ce5cd75fe18845f5fdd9aa0dbdf41e9c`, tla2tools 2026-12-06) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `603c7f92`.

## Reproduction

`SetCollision.tla`:

```tla
---- MODULE SetCollision ----
EXTENDS Integers
VARIABLE x
Init == x \in {{32, 222}, {121, 137}}
Next == UNCHANGED x
Inv == x # {121, 137}
====
```

`SetCollision.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
everystate -workers 1 -deadlock -config SetCollision.cfg SetCollision.tla
```

everystate finds one distinct initial state of two, and exits 0:

```text
Computing initial states...
Finished computing initial states: 2 states generated, with 1 of them distinct at 2026-12-11 06:43:33.
Model checking completed. No error has been found.
  Estimates of the probability that TLC did not check all reachable states
  because two distinct states had the same fingerprint:
  calculated (optimistic):  val = 1.1E-19
3 states generated, 1 distinct states found, 0 states left on queue.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config SetCollision.cfg SetCollision`
exits 12:

```text
Error: Invariant Inv is violated by the initial state:
x = {121, 137}
```

With `Inv == x # {32, 222}`, the state everystate keeps, both tools report the violation.

### Cause

In `src/value.rs`, the word of a set of `n` elements is
`set_tag(n) + Σ elem_term(value_word(e))`, with `elem_term(w) = mum(w ^ C1, C2)` for constants `C1`
and `C2`, `mum` the 64-bit fold of a 128-bit product, and `value_word(i) = 1 ^ (i << 4)` for an
integer `i`. In `src/checker.rs`, a state's fingerprint is a mix of the sum of one term per variable
of these words, and a state whose fingerprint is known is not explored. A Python transcription
of these functions gives `{32, 222}` and `{121, 137}` the same word. It also gives the same word to
`{-222, -168}` and `{-212, -210}`. These are the only colliding pairs among the 319,600 two-element
sets of integers in `-400..399`, but a random 64-bit word would make even one such pair
improbable (about 3·10⁻⁹).

## Expected behavior

everystate should explore every reachable state, as TLC does. A fingerprint that stands for a
state should not collide on small, structured values; either the set word should mix its
elements as a hash does, or a fingerprint match should be confirmed by comparing the states.

## Impact

everystate is unsound here: it can report "No error has been found" for a specification with a
reachable violation, and the collision probability it prints does not warn of it. In
corpus103-everystate, `6fe52e61` and `15b15949`, two mutants of one module, assign `var0` a subset
of a union of sets of integers that grows over five steps. TLC finds 952,122 distinct states and
everystate 952,114. The 8 missing states are those at step 5 whose `var0` contains `{82, 750}`,
which collide with the same states with `{178, 398}` in its place. Neither entry's invariant
depends on those states, so only the state count differs. FuzzTLA's aggregator compares
distinct-state counts, which is how it caught them.

## v0.4.11

The reproduction above still exits 0 on everystate `v0.4.11` (mattzcarey/everystate
`7c0442bc8422ff7484bd244442d81718d417c407`, 2026-12-12), and TLC `308bdb6` exits 12.
corpus107-everystate, which ran `v0.4.7`, has no entry on which both tools passed with different
state counts. FuzzTLA `b8386c43`.

## Resolution

everystate fixed this in
[`d8813a3d`](https://github.com/mattzcarey/everystate/commit/d8813a3d77ee39751a7532483241fe3018900c8c),
"Fix missed states when different values had the same fingerprint", released in `v0.4.13`, judged
by the commit message. `checkers/everystate` pins `v0.4.14` (mattzcarey/everystate
`2ac4793c49a5c90adf77b3951b0ef61733040488`).

Rechecked on 2026-12-23 with `v0.4.14`, built by `make everystate-build` on aarch64 Linux, against
TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16):
the reproduction and every variant row give TLC's exit status. FuzzTLA `53997db1`.
