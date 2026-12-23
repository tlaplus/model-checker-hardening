---
state: closed
labels: [ttla]
---

# ttla checks a property that TLC rejects as a tautology when an `IF` with a constant condition selects `TRUE`

## Summary

`IF TRUE THEN TRUE ELSE <>(x = 1)` holds on every behavior. TLC finds that its negation is
unsatisfiable, reports a tautology before the search and exits 77. ttla does not evaluate the
constant condition when it looks for tautologies: it checks the model and exits 0, or stops with an
evaluation error of the model that TLC never reaches, exit 75.

ttla rejects the tautologies built with `=>` and `\/`. [`ttla-008`](ttla-008.md) and
[`ttla-016`](ttla-016.md), both closed, are other forms that ttla missed. The tests of
[`irontla-027`](../irontla/irontla-027.md) showed the difference.

Observed with ttla `b0292c2` (voiys/tiger-tla `b0292c241a3d16e2aad0083da78f7b712c27a5a7`, after
`v0.16.0`, the head of `main` on 2026-12-21) and `v0.15.0`
(`0af9205e88dd87715ff86aa307853bd237204952`), the version that `checkers/ttla` then pinned, built with
`make ttla-build` on aarch64 Linux. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `e7a6da78`.

## Reproduction

`ConstantConditionTautology.tla`:

```tla
---- MODULE ConstantConditionTautology ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == IF TRUE THEN TRUE ELSE <>(x = 1)
====
```

`ConstantConditionTautology.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
ttla -workers 1 -deadlock -config ConstantConditionTautology.cfg ConstantConditionTautology.tla
```

ttla exits 0:

```text
Model checking completed. No error has been found.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config ConstantConditionTautology.cfg
ConstantConditionTautology` exits 77:

```text
Error: Temporal formula is a tautology (its negation is unsatisfiable).
```

### Variants

Each row gives the definitions that differ from the module above. The rows are the regression tests
`ttla-023-*`.

| Definitions | TLC | ttla `0af9205` | ttla `b0292c2` |
| --- | --- | --- | --- |
| `Prop == IF TRUE THEN TRUE ELSE <>(x = 1)` | 77, tautology | 0 | 0 |
| `Prop == IF 1 = 1 THEN TRUE ELSE <>(x = 1)` | 77, tautology | 0 | 0 |
| `Prop == IF FALSE THEN [](x < 1) ELSE TRUE` | 77, tautology | 0 | 0 |
| `Prop == (IF TRUE THEN TRUE ELSE <>(x = 1)) \/ [](x = 1)` | 77, tautology | 0 | 0 |
| `Next == x < 2 /\ x' = <<1>>[x + 1]`, `Prop == IF TRUE THEN TRUE ELSE <>(x = 1)` | 77, tautology | 75, error | 75, error |
| `Prop == FALSE => <>(x = 1)` | 77, tautology | 77, tautology | 77, tautology |
| `Prop == TRUE \/ [](x < 1)` | 77, tautology | 77, tautology | 77, tautology |
| `Prop == IF TRUE THEN x = 0 \/ x # 0 ELSE <>(x = 1)` | 0 | 0 | 0 |

## Expected behavior

ttla should evaluate a constant `IF` condition in a property before it decides whether the property
is a tautology.

## Impact

ttla passes a property that says nothing about the model, without TLC's warning.

## Resolution

ttla fixed this in [`7f8ce25`](https://github.com/voiys/tiger-tla/commit/7f8ce2546de512361d8ea470790918fdf609d9f5),
released in `v0.17.0` (`a88c51798672a8cd686c47cfecefb45d43195422`). Rechecked on 2026-12-23
against TLC `7c00e6c` with FuzzTLA `6c35221ec24cb6b6d1355b8535e6be4e82087d0c`: the reproduction
and every variant give TLC's exit status. The additional `irontla-027-v11` tautology probe also
exits 77. `checkers/ttla` now pins the fixed version.
