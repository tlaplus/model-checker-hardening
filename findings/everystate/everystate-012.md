---
state: open
labels: [everystate]
---

# everystate gives an application the level of an operator argument that the operator ignores

## Summary

`Op(P(_)) == FALSE` ignores its operator argument, so `Op(L)` is the constant `FALSE` even when `L`
reads a variable, and TLC accepts `Op(L) ~> []<><<x' # x>>_x`. everystate gives `Op(L)` the level of
`L`, a state-level formula, and rejects the property as a temporal formula of a form it cannot
check: "TLC cannot handle the temporal formula: an action appears outside of" a box or diamond, exit
255. With a constant left side, `FALSE ~> []<><<x' # x>>_x`, or with an operator argument that
does not read a variable, it checks the property as TLC does.

This is the defect of [`manyan-015`](../manyan/manyan-015.md), fixed in Manyan v0.20.3.

Observed with everystate 0.4.13 (mattzcarey/everystate `dd2f6fb87f67991d9ce7bbaa52d88c33b7273b4e`,
2026-12-17, the head of `main`), built natively on aarch64 Linux by `make everystate-build`. The
reference is TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools
2026-12-16) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`b5e72e3a`. No mattzcarey/everystate issue covers it on 2026-12-18.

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
```

```sh
everystate -workers 1 -deadlock -config LevelArg.cfg LevelArg.tla
```

everystate exits 255:

```text
: TLC cannot handle the temporal formula: an action appears outside of a []<> or <>[] context.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config LevelArg.cfg LevelArg` exits 0:

```text
Model checking completed. No error has been found.
```

### Variants

Each row replaces `Prop`; `LC(p) == 1` does not read a variable. The reproduction is the first.

| `Prop` | TLC | everystate |
| --- | --- | --- |
| `Op(L) ~> []<><<x' # x>>_x` | 0 | 255 |
| `Op(LAMBDA p : x) ~> []<><<x' # x>>_x` | 0 | 255 |
| `Op(L) ~> WF_x(x' = x)` | 0 | 255 |
| `Op(LC) ~> []<><<x' # x>>_x` | 0 | 0 |
| `FALSE ~> []<><<x' # x>>_x` | 0 | 0 |
| `Op(L) ~> []<>(x = 1)` | 0 | 0 |

### Rows at `v0.4.14`

Checked on 2026-12-23 with `v0.4.14` (mattzcarey/everystate
`2ac4793c49a5c90adf77b3951b0ef61733040488`), built by `make everystate-build` on aarch64 Linux,
against TLC `7c00e6c`; FuzzTLA `53997db1`. `v0.4.14` fixes the rows above in
[`b0a4442c`](https://github.com/mattzcarey/everystate/commit/b0a4442c2a1cfc7f985b10fb4ee913abb42f393e).
An operator that passes the ignored argument to another operator, or mentions it in an unused `LET`
definition, still takes the level of the argument. These rows remain:

| Definitions | TLC | everystate |
| --- | --- | --- |
| `L(p) == x`, `Op(P(_)) == FALSE`, `Op2(P(_)) == Op(P)`, `Prop == Op2(L) ~> []<><<x' # x>>_x` | 0 | 255 |
| `L(p) == x`, `Op(P(_)) == LET Q(z) == P(z) IN FALSE`, `Prop == Op(L) ~> []<><<x' # x>>_x` | 0 | 255 |
| `L(p) == x`, `Op(P(_)) == LET Q == P(1) IN FALSE`, `Prop == Op(L) ~> []<><<x' # x>>_x` | 0 | 255 |
| `L(p) == x`, `Op(P(_)) == FALSE`, `Op2(P(_)) == Op(P)`, `Prop == Op2(L) ~> WF_x(x' = x)` | 0 | 255 |
| `L(p) == x`, `Op(P(_)) == FALSE`, `Op2(P(_)) == Op(LAMBDA p : P(p))`, `Prop == Op2(L) ~> []<><<x' # x>>_x` | 0 | 255 |

The rows are the regression tests `everystate-012-v7` to `everystate-012-v11`. They use `EXTENDS
Integers, Sequences, FiniteSets`, and `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` and `Spec ==
Init /\ [][Next]_x` where a row does not define them.

## Expected behavior

everystate should compute the level of an application from the operator body, as TLC does, and check
the property.

## Impact

Found by running the reproductions of the other generic checkers' findings on everystate
([cross-check report](../../docs/reports/cross-check-generic-checkers.md)). The reproduction of
`manyan-015` fails on everystate.
