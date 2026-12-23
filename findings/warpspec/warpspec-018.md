---
state: closed
labels: [warpspec]
---

# WarpSpec checks a property that folds to `FALSE` only after the search

## Summary

`IF FALSE THEN <>FALSE ELSE FALSE` is false on every behavior. TLC finds the violation when it
builds the tableau for the initial state, and exits 12. WarpSpec reports it after the search with
exit 13, also for a labelled conjunction with a constant false part. An evaluation error in a later
state then comes first: with `Next == x < 2 /\ x' = <<1>>[x + 1]`, TLC exits 12 and WarpSpec 75.

If the `ELSE` branch depends on the state, WarpSpec gives TLC's result. The tests of
[`irontla-026`](../irontla/irontla-026.md) and [`irontla-028`](../irontla/irontla-028.md) showed
the difference. [`everystate-015`](../everystate/everystate-015.md) and
[`ttla-020`](../ttla/ttla-020.md) are the same defect in other checkers.

Observed with WarpSpec `d7af49c` (praveenperera/warpspec
`d7af49c80f689b2686612322504e29a07a0d0db0`, the head of its main branch on 2026-12-22), built with
`make warpspec-build` on aarch64 Linux and run with `--cpu`. It is a regression: `67b6b00`
(`67b6b00dcc2d50fd059a29d8ca277471787706e9`), the version that `checkers/warpspec` pins, gives
TLC's result on every row. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `e7a6da78`.

## Reproduction

`ConstantFalseTableau.tla`:

```tla
---- MODULE ConstantFalseTableau ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == IF FALSE THEN <>FALSE ELSE FALSE
====
```

`ConstantFalseTableau.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
warpspec check --cpu --threads 1 ConstantFalseTableau.tla ConstantFalseTableau.cfg
```

WarpSpec exits 13:

```text
Error: Temporal property Prop was violated.
Error: The following behavior constitutes a counter-example:
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config ConstantFalseTableau.cfg
ConstantFalseTableau` exits 12:

```text
Error: Temporal property Prop was violated.
```

### Variants

Each row gives the definitions that differ from the module above. The rows are the regression tests
`warpspec-018-*`.

| Definitions | TLC | WarpSpec `67b6b00` | WarpSpec `d7af49c` |
| --- | --- | --- | --- |
| `Prop == IF FALSE THEN <>FALSE ELSE FALSE` | 12, violated | 12, violated | 13, violated |
| `Prop == IF FALSE THEN [](x < 1) ELSE FALSE` | 12, violated | 12, violated | 13, violated |
| `Prop == IF FALSE THEN <>(x = 1) ELSE 1 = 2` | 12, violated | 12, violated | 13, violated |
| `Prop == IF TRUE THEN FALSE ELSE <>(x = 1)` | 12, violated | 12, violated | 13, violated |
| `Prop == L :: ([](x >= 0) /\ FALSE)` | 12, violated | 12, violated | 13, violated |
| `Prop == L :: (1 = 2 /\ [](x < 9))` | 12, violated | 12, violated | 13, violated |
| `Next == x < 2 /\ x' = <<1>>[x + 1]`, `Prop == IF FALSE THEN <>FALSE ELSE FALSE` | 12, violated | 12, violated | 75, error |
| `Next == x < 2 /\ x' = <<1>>[x + 1]`, `Prop == L :: ([](x >= 0) /\ FALSE)` | 12, violated | 12, violated | 75, error |
| `Prop == IF FALSE THEN <>FALSE ELSE x = 1` | 12, violated | 12, violated | 12, violated |
| `Prop == IF x = 1 THEN <>(x = 1) ELSE FALSE` | 12, violated | 12, violated | 12, violated |
| `Prop == L :: ([]([]FALSE))` | 12, violated | 12, violated | 12, violated |

## Expected behavior

WarpSpec should check a property that folds to `FALSE` on the initial states, as `67b6b00` does.

## Impact

The exit status marks a safety violation as a liveness violation, and an error in `Next` hides the
violation. The verdict on a model without errors does not change.

## Resolution

WarpSpec fixed this in
[`e79f12f7`](https://github.com/praveenperera/warpspec/commit/e79f12f7f23cdbd381beb15a4ef6c6127547d54a),
"Fold FALSE properties and fix interp parity", judged by the commit message. `checkers/warpspec`
pins `fef03c7` (praveenperera/warpspec `fef03c780c096c6319190effdb05e58911f00e65`).

Rechecked on 2026-12-23 with `fef03c7`, built by `make warpspec-build` on aarch64 Linux, against
TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16):
the reproduction and every variant row give TLC's exit status. FuzzTLA `53997db1`.
