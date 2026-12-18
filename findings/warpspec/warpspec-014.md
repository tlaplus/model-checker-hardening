---
state: open
labels: [warpspec]
---

# WarpSpec gives an application the level of an operator argument that the operator ignores

## Summary

`Op(P(_)) == FALSE` ignores its operator argument, so `Op(L)` is the constant `FALSE` even when `L`
reads a variable, and TLC accepts `Op(L) ~> []<><<x' # x>>_x`. WarpSpec gives `Op(L)` the level of
`L`, a state-level formula, and rejects the property as a temporal formula of a form it cannot
check: "Evaluating a constant part of the temporal property Prop failed as TLC builds its tableau:
Temporal formulas containing actions must be of forms <>[]A or []<>A.", exit 255. With a constant
left side, `FALSE ~> []<><<x' # x>>_x`, or with an operator argument that
does not read a variable, it checks the property as TLC does.

This is the defect of [`manyan-015`](../manyan/manyan-015.md), fixed in Manyan v0.20.3.

Observed with WarpSpec 0.5.0 (praveenperera/warpspec `22207ce566c6d890d528d105a4d1439d75a6cd39`,
2026-12-14, the head of `master`), run as `warpspec check --cpu`, built natively on aarch64 Linux by
`make warpspec-build`. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `b5e72e3a`. No praveenperera/warpspec issue covers
it on 2026-12-18.

## Reproduction

`LevelArg.tla`:

```tla
---- MODULE LevelArg ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Op(P(_)) == FALSE
L(p) == x
LC(p) == 1
Prop == Op(L) ~> []<><<x' # x>>_x
====
```

`LevelArg.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
CHECK_DEADLOCK FALSE
```

```sh
warpspec check --cpu --threads 1 LevelArg.tla LevelArg.cfg
```

WarpSpec exits 255:

```text
Error: Evaluating a constant part of the temporal property Prop failed as TLC builds its tableau: Temporal formulas containing actions must be of forms <>[]A or []<>A.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config LevelArg.cfg LevelArg` exits 0:

```text
Model checking completed. No error has been found.
```

### Variants

Each row replaces `Prop`; `LC(p) == 1` does not read a variable. The reproduction is the first.

| `Prop` | TLC | WarpSpec |
| --- | --- | --- |
| `Op(L) ~> []<><<x' # x>>_x` | 0 | 255 |
| `Op(LAMBDA p : x) ~> []<><<x' # x>>_x` | 0 | 255 |
| `Op(L) ~> WF_x(x' = x)` | 0 | 255 |
| `Op(LC) ~> []<><<x' # x>>_x` | 0 | 0 |
| `FALSE ~> []<><<x' # x>>_x` | 0 | 0 |
| `Op(L) ~> []<>(x = 1)` | 0 | 0 |

## Expected behavior

WarpSpec should compute the level of an application from the operator body, as TLC does, and check
the property.

## Impact

Found by running the reproductions of the other generic checkers' findings on WarpSpec ([cross-check
report](../../docs/reports/cross-check-generic-checkers.md)).
