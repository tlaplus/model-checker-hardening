---
state: closed
labels: [everystate]
---

# everystate checks a property that folds to `FALSE` only after the search

## Summary

`IF FALSE THEN <>FALSE ELSE FALSE` is false on every behavior. TLC does not reject it as a
constant, since the `IF` has a temporal branch; it finds the violation when it builds the tableau
for the initial state, and exits 12. everystate folds the formula to `FALSE`, checks it after the
search, and exits 13. An evaluation error in a later state then comes first: in the seventh row TLC
reports the violation, exit 12, and everystate the error, exit 75.

If the `ELSE` branch depends on the state, as in `x = 1`, everystate gives TLC's result. The tests
of [`irontla-026`](../irontla/irontla-026.md) showed the difference.
[`ttla-020`](../ttla/ttla-020.md) is the same defect in ttla, for all formulas;
[`everystate-008`](everystate-008.md) is a difference of the exit status in the other direction,
and [`everystate-011`](everystate-011.md) another effect of folding an `IF`.

Observed with everystate `06b376b` (mattzcarey/everystate
`06b376ba87b4ccd73447d396be4a7e992dc52296`, after `v0.4.13`, the head of `main` on 2026-12-21) and
`101535b` (`101535b901ed10a521bbadef647498b77acd9d95`), built with `make everystate-build` on
aarch64 Linux. The reference is TLC `7c00e6c` (tlaplus/tlaplus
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
everystate -workers 1 -deadlock -config ConstantFalseTableau.cfg ConstantFalseTableau.tla
```

everystate exits 13:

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
`everystate-015-*`.

| Definitions | TLC | everystate `101535b` | everystate `06b376b` |
| --- | --- | --- | --- |
| `Prop == IF FALSE THEN <>FALSE ELSE FALSE` | 12, violated | 13, violated | 13, violated |
| `Prop == IF FALSE THEN [](x < 1) ELSE FALSE` | 12, violated | 13, violated | 13, violated |
| `Prop == IF FALSE THEN <>(x = 1) ELSE 1 = 2` | 12, violated | 13, violated | 13, violated |
| `Prop == IF TRUE THEN FALSE ELSE <>(x = 1)` | 12, violated | 13, violated | 13, violated |
| `Prop == L :: ([]([]FALSE))` | 12, violated | 13, violated | 13, violated |
| `Prop == L :: ([](x >= 0) /\ x = 1)` | 12, violated | 13, violated | 13, violated |
| `Next == x < 2 /\ x' = <<1>>[x + 1]`, `Prop == IF FALSE THEN <>FALSE ELSE FALSE` | 12, violated | 75, error | 75, error |
| `Prop == IF FALSE THEN <>FALSE ELSE x = 1` | 12, violated | 12, violated | 12, violated |
| `Prop == IF x = 1 THEN <>(x = 1) ELSE FALSE` | 12, violated | 12, violated | 12, violated |
| `Prop == []([](x < 1))` | 12, violated | 12, violated | 12, violated |

## Expected behavior

everystate should check a property that folds to `FALSE` on the initial states, as it checks one
that evaluates to `FALSE` there.

## Impact

The exit status marks a safety violation as a liveness violation, and an error in `Next` hides the
violation. The verdict on a model without errors does not change.

## Resolution

everystate fixed this in
[`b0a4442c`](https://github.com/mattzcarey/everystate/commit/b0a4442c2a1cfc7f985b10fb4ee913abb42f393e),
"Evaluate temporal properties, function constructors and UNION as TLC does", released in `v0.4.14`.
Its parent `06b376b` fails tests of this finding. `checkers/everystate` pins `v0.4.14`
(mattzcarey/everystate `2ac4793c49a5c90adf77b3951b0ef61733040488`).

Rechecked on 2026-12-23 with `v0.4.14`, built by `make everystate-build` on aarch64 Linux, against
TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16):
the reproduction and every variant row give TLC's exit status. So do 12 further properties, such as
`TRUE => []FALSE` and `[]([]FALSE)`. FuzzTLA `53997db1`.
