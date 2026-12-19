---
state: closed
labels: [manyan]
---

# Manyan evaluates a temporal property in later states after an initial state has violated it

## Summary

A property such as `IF x = 1 THEN [](...) ELSE FALSE`, or `(x = 1 /\ []P) \/ FALSE`, is not a
conjunction of state predicates and `[]`-formulas, so TLC checks it with its tableau. When an
initial state already makes the property false, TLC stops after the successors of that state and
reports "Temporal property Prop was violated." with a one-state counterexample, exit 12. It never
evaluates the property's subformulas in the later states. Manyan keeps exploring and evaluates
them there. When one of them fails, Manyan stops on that error with exit 255, TLC's status for an
error while checking liveness ([`tlc-010`](../TLC/tlc-010.md)), and does not print the error
itself. Without the error, both tools report the violation.

[`manyan-028`](manyan-028.md) is the same order for an error in `Next`. Its fix, `771b357` in
Manyan `v0.30.1`, makes Manyan report the violation first when the error is in a step, but not
when the error is in the property.

Observed with Manyan `v0.27.0` (soasme/manyan `faa057ba01223cb2b23511bc136f6e598b12036e`,
2026-12-14), the version that corpus114-manyan runs as an x86-64 build, and rerun on aarch64
builds of `make manyan-build`. It reproduces on soasme/manyan
`29cd986ca668d40356ae45b575b981aaa72a2da6` (after `v0.30.1`, the head of `main` on 2026-12-19),
and on `v0.30.1` (`2b31769`), the version that `checkers/manyan` pins.
No soasme/manyan issue covers it on 2026-12-19. The reference is TLC `7c00e6c`
(tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `b5e72e3a`.

Fixed in [Manyan v0.31.0](https://github.com/soasme/manyan/releases/tag/v0.31.0), by
[`cc0a3a00`](https://github.com/soasme/manyan/commit/cc0a3a00) and
[`0d4916a6`](https://github.com/soasme/manyan/commit/0d4916a6): before reporting an error in a
temporal property, Manyan looks for the finite counterexample TLC's tableau stops at once the state
is expanded, as an initial state that falsifies the property. Every row of the variants table gives
TLC's exit status.

## Reproduction

`IfProp.tla`:

```tla
---- MODULE IfProp ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 3 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == IF x = 1 THEN [](x = 0 \/ <<1>>[x] = 1) ELSE FALSE
====
```

`IfProp.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
manyan -workers 1 -deadlock -config IfProp.cfg IfProp.tla
```

Manyan exits 255 after evaluating `<<1>>[2]` in the third state:

```text
Finished computing initial states: 1 distinct state generated.
Error: The behavior up to this point is:
State 1: <Initial predicate>
x = 0

State 2: <Next line 5, col 9 to line 5, col 27 of module IfProp>
x = 1

3 states generated, 3 distinct states found, 1 states left on queue.
The depth of the complete state graph search is 3.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config IfProp.cfg IfProp` exits 12:

```text
Implied-temporal checking--satisfiability problem has 2 branches.
Computing initial states...
Finished computing initial states: 1 distinct state generated at 2026-12-19 09:41:56.
Error: Temporal property Prop was violated.

Error: The following behavior constitutes a counter-example:

State 1: <Initial predicate>
x = 0

2 states generated, 2 distinct states found, 1 states left on queue.
The depth of the complete state graph search is 2.
```

`x = 0` makes `Prop` false, whatever the later states are.

### Variants

Each row replaces `Prop`, or `Next` where stated. "Error" is an evaluation error in a state after
the first, exit 255; the result is the same on `v0.27.0` and `29cd986`.

| `Prop` | TLC | Manyan |
| --- | --- | --- |
| `IF x = 1 THEN [](x = 0 \/ <<1>>[x] = 1) ELSE FALSE` | 12, violated | error |
| `(x = 1 /\ [](x = 0 \/ <<1>>[x] = 1)) \/ FALSE` | 12, violated | error |
| `IF x = 1 THEN <>(x > 0 /\ <<>>[x] = 1) ELSE FALSE` | 12, violated | error |
| `IF x = 1 THEN []<>(x > 0 /\ <<>>[x] = 1) ELSE FALSE` | 12, violated | error |
| `IF x = 1 THEN <>[](x < 2 \/ <<>>[x] = 1) ELSE FALSE` | 12, violated | error |
| `IF x = 1 THEN <>(x = 5) ELSE FALSE` | 12, violated | 12, violated |
| `IF x = 1 THEN <>(x = 5) ELSE FALSE`, `Next == x < 3 /\ x' = <<1, 2>>[x + 1]` | 12, violated | 12 (75 on `v0.27.0`, fixed by `771b357`) |
| `x = 1 /\ [](x = 0 \/ <<1>>[x] = 1)` | 13, violated by the initial state | 13 |
| `IF x = 0 THEN <>(x = 9) /\ [](x < 2 \/ <<1>>[x] = 1) ELSE FALSE` | 255, error | 255, error |

The conjunction in the eighth row is split into an initial-state check, so neither tool reaches
the tableau. In the last row the initial state does not decide the property, and both tools meet
the error.

## Expected behavior

When an initial state violates a property that TLC checks with its tableau, Manyan should report
the violation before it evaluates the property in later states, as TLC does.

## Impact

In corpus114-manyan, 2 of the Manyan crashes where TLC did not crash, at 1,001,101 entries:
`0762c419`, with `Prop == IF var0 THEN [](var0 ~> Head(...)) ELSE FALSE`, and `cbe75b54`, with
`IF var0 THEN <><>[][]SeqIsSorted(...) ELSE var0`. `var0` is `FALSE` in the initial state of
both. TLC reports the violation, exit 12; Manyan stops with exit 255 on an error inside the property,
a `CHOOSE` without a witness in `cbe75b54`, and on `0762c419` without a message, as in the
reproduction. Without the `PROPERTY` both tools pass.
