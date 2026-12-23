---
state: closed
labels: [ttla]
---

# ttla checks a property that an initial state violates through the tableau only after the search

## Summary

`Prop == IF x = 1 THEN <>(x = 5) ELSE FALSE` is `FALSE` in the initial state `x = 0`. TLC finds
this when it builds the tableau of the property for the initial states: it reports the violation
with a counterexample of one state and exits 12. ttla checks the property only after the
search, on the whole state graph: it reports a counterexample of four states ending in stuttering
and exits 13, TLC's status for a liveness violation.

Because ttla waits for the end of the search, an evaluation error in a later state comes first:
with `Next == x < 3 /\ x' = <<1, 2>>[x + 1]`, TLC reports the violation, exit 12, and ttla the
error, exit 75. Where the initial state does not decide the property and TLC stops on an error in
the property during the search, ttla reports the violation of another conjunct instead. With
`[]` in place of `<>`, ttla gives TLC's result.

This is the shape of [`manyan-030`](../manyan/manyan-030.md) and
[`manyan-028`](../manyan/manyan-028.md) in ttla. [`ttla-014`](ttla-014.md), fixed in `v0.13.0`,
was the case of `[][]P`.

Observed with ttla `b0292c2` (voiys/tiger-tla `b0292c241a3d16e2aad0083da78f7b712c27a5a7`, after
`v0.16.0`, the head of `main` on 2026-12-21), built with `make ttla-build` on aarch64 Linux, and
with `v0.15.0` (`0af9205`), the version that `checkers/ttla` then pinned. No voiys/tiger-tla issue covers
it on 2026-12-21. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `cdcbc467`.

## Reproduction

`InitialTableau.tla`:

```tla
---- MODULE InitialTableau ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 3 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == IF x = 1 THEN <>(x = 5) ELSE FALSE
====
```

`InitialTableau.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
ttla -workers 1 -deadlock -config InitialTableau.cfg InitialTableau.tla
```

ttla exits 13:

```text
Checking temporal properties for the complete state space with 4 total distinct states at (2026-12-21 21:00:29)
Error: Temporal property Prop was violated.

Error: The following behavior constitutes a counter-example:

State 1: <Initial predicate>
x = 0

State 2: <Next line 5, col 9 to line 5, col 27 of module InitialTableau>
x = 1
...
State 5: Stuttering
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config InitialTableau.cfg InitialTableau`
exits 12:

```text
Computing initial states...
Finished computing initial states: 1 distinct state generated at 2026-12-21 21:00:29.
Error: Temporal property Prop was violated.

Error: The following behavior constitutes a counter-example:

State 1: <Initial predicate>
x = 0

2 states generated, 2 distinct states found, 1 states left on queue.
```

### Variants

Each row replaces `Prop`, or `Next` where stated. The rows are the variant rows of `manyan-030`,
as its regression tests hold them.

| `Prop` | TLC | ttla |
| --- | --- | --- |
| `IF x = 1 THEN <>(x = 5) ELSE FALSE` | 12 | 13 |
| `IF x = 1 THEN <>(x > 0 /\ <<>>[x] = 1) ELSE FALSE` | 12 | 13 |
| `IF x = 1 THEN []<>(x > 0 /\ <<>>[x] = 1) ELSE FALSE` | 12 | 13 |
| `IF x = 1 THEN <>[](x < 2 \/ <<>>[x] = 1) ELSE FALSE` | 12 | 13 |
| `IF x = 1 THEN <>(x = 5) ELSE FALSE`, `Next == x < 3 /\ x' = <<1, 2>>[x + 1]` | 12 | 75, the error in `Next` |
| `IF x = 0 THEN <>(x = 9) /\ [](x < 2 \/ <<1>>[x] = 1) ELSE FALSE` | 255, the error at `x = 2` | 13 |
| `IF x = 1 THEN [](x = 0 \/ <<1>>[x] = 1) ELSE FALSE` | 12 | 12 |
| `(x = 1 /\ [](x = 0 \/ <<1>>[x] = 1)) \/ FALSE` | 12 | 12 |

## Expected behavior

ttla should check the initial states against the property's tableau before it explores their
successors, and report the violation with a counterexample of one state and exit 12, as TLC does.

## Impact

Found by running the regression tests of `manyan-030` on ttla, in the second pass of the
[cross-check](../../docs/reports/cross-check-generic-checkers.md#5-second-pass-manyan-030-to-manyan-036).

## Resolution

ttla fixed this in [`7f8ce25`](https://github.com/voiys/tiger-tla/commit/7f8ce2546de512361d8ea470790918fdf609d9f5),
"fix(liveness,eval,gpu-lower): fix hardening findings #647/#648/#649/#684/#685/#688", released in
`v0.17.0` (`a88c51798672a8cd686c47cfecefb45d43195422`). Rechecked on 2026-12-23 against TLC
`7c00e6c` with FuzzTLA `6c35221ec24cb6b6d1355b8535e6be4e82087d0c`: every variant gives TLC's
result, except that the last evaluation-error row exits 75 for TLC's 255 with the same error; that
status is [`tlc-010`](../TLC/tlc-010.md), not this finding. The additional `everystate-015-v3` and
`everystate-015-v7` probes also exit 12 as TLC does. `checkers/ttla` now pins the fixed version.
