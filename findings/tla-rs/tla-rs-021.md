---
state: open
labels: [tla-rs]
---

# tla-rs reports a safety property that it checks with the tableau as a liveness violation, after the search

## Summary

TLC distinguishes a violation that a finite behavior shows, exit 12, from one that needs an
infinite behavior, exit 13, also for properties that it checks with the tableau: `[]([](x < 1))`
and `(x = 0) => [](x < 1)` exit 12. tla-rs checks them after the search, prints "Liveness property
violated" and exits 13. Where the initial state decides the property, TLC reports the violation
before the search; in the sixth row, tla-rs reports an evaluation error in a later state instead,
exit 75.

A plain `[]P` agrees, also under a label. The tests of [`irontla-026`](../irontla/irontla-026.md)
showed the difference. [`ttla-020`](../ttla/ttla-020.md) is the same defect in ttla for the initial
states.

Observed with tla-rs `c225326` (fabracht/tla-rs `c22532661f5ab5025bdbb1b13cb27cf17d772336`, the
head of `main` on 2026-12-21), built with `make tla-rs-build` on aarch64 Linux. `74717cf`
(`74717cf6fdcd69e668714b6643a955a58cc54eac`), the version of the recorded regression results, exits
1 for every violation, so it cannot show the difference. The reference is TLC `7c00e6c`
(tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `e7a6da78`.

## Reproduction

`SafetyTableau.tla`:

```tla
---- MODULE SafetyTableau ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == []([](x < 1))
====
```

`SafetyTableau.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
tla-rs --allow-deadlock --config SafetyTableau.cfg SafetyTableau.tla
```

tla-rs exits 13:

```text
Liveness property violated: Prop
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config SafetyTableau.cfg SafetyTableau`
exits 12:

```text
Error: Temporal property Prop was violated.
```

### Variants

Each row gives the definitions that differ from the module above. The rows are the regression tests
`tla-rs-021-*`.

| Definitions | TLC | tla-rs `74717cf` | tla-rs `c225326` |
| --- | --- | --- | --- |
| `Prop == []([](x < 1))` | 12, violated | 1 | 13, violated |
| `Prop == (x = 0) => [](x < 1)` | 12, violated | 1 | 13, violated |
| `Prop == IF x = 1 THEN <>(x = 1) ELSE FALSE` | 12, violated | 1 | 13, violated |
| `Prop == IF FALSE THEN <>FALSE ELSE FALSE` | 12, violated | 1 | 13, violated |
| `Prop == L :: ([](x >= 0) /\ x = 1)` | 12, violated | 1 | 13, violated |
| `Next == x < 2 /\ x' = <<1>>[x + 1]`, `Prop == IF FALSE THEN <>FALSE ELSE FALSE` | 12, violated | 1 | 75, error |
| `Prop == [](x < 1)` | 12, violated | 1 | 12, violated |
| `Prop == L :: [](x < 0)` | 12, violated | 1 | 12, violated |

## Expected behavior

tla-rs should exit 12 when a finite behavior violates the property, and check the initial states
against the tableau before the search.

## Impact

A script that separates safety from liveness violations by the exit status misclassifies the
result, and an error in `Next` can hide a violation. The verdict on a model without errors does not
change.
