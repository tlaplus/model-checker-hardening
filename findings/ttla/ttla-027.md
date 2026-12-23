---
state: closed
labels: [ttla]
---

# ttla reports an invariant violation where TLC first stops on an error in a liveness property on an earlier state

## Summary

TLC evaluates the state predicates of a liveness property on each state when it adds the state to
the liveness graph. In the module below, `<<1>>[x + 1]` fails on `x = 1`, and TLC stops there with
exit 255 ([`tlc-010`](../TLC/tlc-010.md) is about this status). ttla evaluates the predicates of
`<>P` and `P ~> Q` on successor states only when it checks liveness after the search. It goes on,
finds `Inv` violated on `x = 2` and exits 12, and the error is not reported.

On an initial state ttla evaluates these predicates as TLC does, since the fix of
[`ttla-005`](ttla-005.md), and `[][]P` during the search, since the fix of
[`ttla-014`](ttla-014.md). Without the invariant it reports the error with exit 75.
[`irontla-013`](../irontla/irontla-013.md) and [`everystate-005`](../everystate/everystate-005.md)
are the same order in other checkers.

Observed with ttla `b0292c2` (voiys/tiger-tla `b0292c241a3d16e2aad0083da78f7b712c27a5a7`, after
`v0.16.0`, the head of `main` on 2026-12-21) and `v0.15.0`
(`0af9205e88dd87715ff86aa307853bd237204952`), the version that `checkers/ttla` then pinned, built with
`make ttla-build` on aarch64 Linux. No voiys/tiger-tla issue found on 2026-12-22 covers it. The
reference is TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools
2026-12-16) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`014eea7d`.

## Reproduction

`ErrorBeforeViolation.tla`:

```tla
---- MODULE ErrorBeforeViolation ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == x < 2
Prop == <>(<<1>>[x + 1] = 2)
====
```

`ErrorBeforeViolation.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
PROPERTY Prop
```

```sh
ttla -workers 1 -deadlock -config ErrorBeforeViolation.cfg ErrorBeforeViolation.tla
```

ttla exits 12:

```text
Error: Invariant Inv is violated.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config ErrorBeforeViolation.cfg
ErrorBeforeViolation` exits 255:

```text
Error: The behavior up to this point is:
State 1: <Initial predicate>
x = 0

2 states generated, 2 distinct states found, 1 states left on queue.
```

TLC does not print the reason. Without the invariant, ttla reports it: `<<1>>` has no index 2.

### Variants

Each row gives the definitions that differ from the module above. The rows are the regression tests
`ttla-027-*`.

| Definitions | TLC | ttla `0af9205` | ttla `b0292c2` |
| --- | --- | --- | --- |
| `Inv == x < 2`, `Prop == <>(<<1>>[x + 1] = 2)` | 255 | 12, violated | 12, violated |
| `Inv == x < 2`, `Prop == (x = 0) ~> (<<1>>[x + 1] = 2)` | 255 | 12, violated | 12, violated |
| `Inv == x < 2`, `Prop == (<<1>>[x + 1] = 1) ~> (x = 7)` | 255 | 12, violated | 12, violated |
| `Inv == x < 2`, `Prop == <>(x = 7) /\ <>(<<1>>[x + 1] = 2)` | 255 | 12, violated | 12, violated |
| `Inv == x < 2`, `Prop == <>(x = 2) => <>(<<1>>[x + 1] = 2)` | 255 | 12, violated | 12, violated |
| `Inv == x < 2`, `Prop == [][](<<1>>[x + 1] = 1)` | 255 | 75, error | 75, error |
| `Inv == x < 2`, `Prop == []<>(<<1>>[x + 1] = 2)` | 12, violated | 12, violated | 12, violated |
| `Inv == x < 1`, `Prop == <>(<<1>>[x + 1] = 2)` | 12, violated | 12, violated | 12, violated |
| `Prop == <>(<<1>>[x + 1] = 2)` | 255 | 75, error | 75, error |

## Expected behavior

ttla should evaluate the state predicates of the property on each state during the search and
report the error before a violation on a later state.

## Impact

ttla and TLC give different verdicts, 12 and an evaluation error. Once the invariant is repaired,
ttla reports the error too, so no defect of the model stays hidden. The tests of `irontla-013` that
were added for IronTLA `v1.0.11` showed it.

## Resolution

ttla fixed this in [`7f8ce25`](https://github.com/voiys/tiger-tla/commit/7f8ce2546de512361d8ea470790918fdf609d9f5),
released in `v0.17.0` (`a88c51798672a8cd686c47cfecefb45d43195422`). Rechecked on 2026-12-23
against TLC `7c00e6c` with FuzzTLA `6c35221ec24cb6b6d1355b8535e6be4e82087d0c`: every variant now
reports the earlier error or the same invariant violation as TLC. The error rows exit 75 for TLC's
255, the known status difference of [`tlc-010`](../TLC/tlc-010.md). The additional
`irontla-013-v5` and `irontla-013-v7` probes also report the earlier error. `checkers/ttla` now
pins the fixed version.
