# everystate evaluates `0^0`; TLC fails

Observed in corpus96-everystate, TLC against everystate: 66 of 1,996 aggregator deviations
(3.31%); TLC failed and everystate passed.

TLC reports `0^0 is undefined.` and exits 75. everystate evaluates `0^0` to 1, as Rust's
`checked_pow` does, and checks the specification with that value. An invariant
`0^0 = 1` therefore passes on everystate and fails on TLC, and `0^0 # 1` is a violation on
everystate. Apalache also treats `0^0` as undefined
([zero-power-zero-apalache-fails](zero-power-zero-apalache-fails.md)), so everystate is the
only one of the three checkers that gives it a value.

Observed with everystate `v0.4.6` (mattzcarey/everystate
`d29a5f40b0c0f05a664d0fda877342ef8fb05564`) and unchanged at `d3cbb45b5521`, against TLC
`faafd17` (tlaplus/tlaplus `faafd1753ce53f89ea378419a697cfd2c905f3b7`). Apalache (`0.63.0`,
`67b8ec69`) did not run. FuzzTLA `26cae06e`.

everystate `v0.4.7` (mattzcarey/everystate `bebe03c3ca59`) follows TLC: since `55a0321a`, "0^0
is TLC's error", it reports `0^0 is undefined.` and exits 75 on the MWE and on `Inv == 0^0 # 1`.
Rechecked on 2026-12-09 against TLC `ee917f6`; the difference stays recorded for
corpus96-everystate.

## Representative MWE

```tla
---- MODULE ZeroPowerZeroEverystate ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Inv == 0^0 = 1
====
```

With `INIT Init`, `NEXT Next` and `INVARIANT Inv`, TLC exits 75 with `0^0 is undefined.`,
and everystate exits 0. With `Inv == 0^0 # 1`, everystate exits 12 with an invariant
violation in the initial state.
