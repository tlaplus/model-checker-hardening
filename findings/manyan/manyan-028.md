---
state: closed
labels: [manyan]
---

# Manyan checks `[][]P` only after the search, so an evaluation error in a later state hides its violation

## Summary

TLC checks `[]P` with a state predicate `P` as an invariant. A property that nests the box, such
as `[][]P` or `[]~<>~P`, goes to TLC's tableau, and TLC reports a violation as soon as the search
meets a state where `P` is false. Manyan also treats `[]P` as an invariant, but checks `[][]P`
only in its liveness phase. When the search meets an evaluation error first, in a successor of
the violating state, Manyan reports the error and exits 75 where TLC reports the violation and
exits 12. Without the error, both report the violation.

This is [`ttla-014`](../ttla/ttla-014.md); Manyan gives ttla's result on every row of that
finding.

Observed with Manyan `v0.27.0` (soasme/manyan `faa057ba01223cb2b23511bc136f6e598b12036e`,
2026-12-14), the version that corpus114-manyan runs, rerun on aarch64 builds of `make
manyan-build`. It reproduces on soasme/manyan `5d72daf440032b6fea2c8f77c6d95f052051da62`
(version 0.30.0, the head of `main` on 2026-12-18). No soasme/manyan issue covers it on
2026-12-18. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1.
Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `b5e72e3a`.

Fixed in [Manyan v0.30.1](https://github.com/soasme/manyan/releases/tag/v0.30.1), by
`771b357`.

## Reproduction

`BoxBox.tla`, the reproduction of `ttla-014`:

```tla
---- MODULE BoxBox ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' = <<1, 2>>[x + 1]
Spec == Init /\ [][Next]_x
Prop == [][](x < 1)
====
```

`BoxBox.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
manyan -workers 1 -deadlock -config BoxBox.cfg BoxBox.tla
```

Manyan exits 75 on the successor of `x = 1`:

```text
Error: TLC threw an unexpected exception.
...
: Attempted to access index 3 of tuple
<<1, 2>>
which is out of bounds.
Error: The behavior up to this point is:
State 1: <Initial predicate>
x = 0

State 2: <Next line 5, col 9 to line 5, col 28 of module BoxBox>
x = 1
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config BoxBox.cfg BoxBox` exits 12:

```text
Error: Temporal property Prop was violated.
Error: The following behavior constitutes a counter-example:
State 1: <Initial predicate>
x = 0
State 2: <Next line 5, col 9 to line 5, col 28 of module BoxBox>
x = 1
```

### Variants

Each row replaces `Prop`, or `Next` where stated. The result is the same on `v0.27.0` and
`5d72daf`.

| `Prop` | TLC | Manyan |
| --- | --- | --- |
| `[][](x < 1)` | 12, "Temporal property Prop was violated." | 75 |
| `[]~<>(x >= 1)` | 12, "Temporal property Prop was violated." | 75 |
| `[][](LET y == 1 IN FALSE)` | 12, "Temporal property Prop was violated." | 75 |
| `[][][](x < 1)` | 12, "Temporal property Prop was violated." | 75 |
| `<>[](x < 1) /\ [][](x < 1)` | 12, "Temporal property Prop was violated." | 75 |
| `[](x < 1)` | 12, "Invariant Prop is violated." | 12, "Invariant Prop is violated." |
| `[](x < 1) /\ <>(x >= 0)` | 12, invariant violated | 12, invariant violated |
| `[][](x < 1)`, `Next == x < 2 /\ x' = x + 1` | 12 | 12 |

## Expected behavior

Manyan should report the violation of `[][]P` when the search meets a state where `P` is false,
as TLC does, before it reaches an error in a later state.

## Impact

No entry of corpus114-manyan at 374,550 entries has this shape; it was found by running the
reproductions of the other checkers' findings on Manyan. corpus109-ttla had 9 such deviations
for ttla.

The finished campaign, 1,001,101 entries, has 2 such entries: the aggregator deviation
`eff65d25` and the Manyan crash `02165836`. TLC reports the violation, exit 12; Manyan `v0.27.0`
stops on the later error. Both give TLC's exit status from `771b357` on.

## Resolution

Manyan fixed this in
[`771b357`](https://github.com/soasme/manyan/commit/771b357f90b25d7a3c88b3beaef3e5fdfbd5460a),
"[][]P: violated where TLC's tableau stops, before a later error" (2026-12-19), first released in
[v0.30.1](https://github.com/soasme/manyan/releases/tag/v0.30.1): Manyan now reports a property
that TLC checks with its tableau as violated where TLC's search stops, before an error in a later
state. The `v0.30.1` changelog names this finding.

Rechecked on 2026-12-19 by building every code commit between soasme/manyan `5d72daf` and `2b31769`
(`v0.30.1`): the reproduction gives TLC's exit status from `771b357` on and Manyan's earlier result
on its parent, and soasme/manyan `29cd986` gives TLC's exit status on the variant rows rerun.
