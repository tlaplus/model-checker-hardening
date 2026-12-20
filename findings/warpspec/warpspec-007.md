---
state: closed
labels: [warpspec]
---

# WarpSpec checks a labeled `[]P` and `[]~<>P` in another phase than TLC

## Summary

TLC checks a `PROPERTY` of the form `[]P`, with `P` a state predicate, on every state during
the search, as an invariant, and reports "Invariant Prop is violated". It leaves other forms to
its liveness checker. WarpSpec makes the same split, but two forms land in a different phase,
so where the search also meets an evaluation error or another violation, the two tools report
different failures:

- A label on `[]P`, as in `L :: [](x = 1)`, makes TLC check the formula as a temporal property.
  WarpSpec strips the label and checks `[]P` as an invariant ("PROPERTY Prop: []P checked as an
  invariant"). When an action fails on a successor of a state that violates `P`, TLC stops on
  the evaluation error with exit 75, and WarpSpec reports the violation with exit 12.
- `[](~<>P)` is equivalent to `[]~P`. TLC reports its violation with exit 12 before the search
  ends. WarpSpec checks it over the state graph after the search ("temporal formula checked over
  the state graph") and exits 13; when an invariant fails to evaluate on a later state, it
  stops on that error with exit 76, a state that TLC never reaches.

In both cases the specification has the violation, but the exit status, and with it the
failure a user is shown, differs from TLC's.

Observed with WarpSpec `e9becb8b` (praveenperera/warpspec
`e9becb8b3eddc1b08e9b7204644ec5216f7d6720`, 2026-12-09, the head of `master` after v0.3.2),
built with cargo 1.99.1 by `make warpspec-build` on aarch64 Linux, with the CPU preset
(`check --cpu`, `--cpu-backend auto`) and with `--cpu-backend jit`. WarpSpec `3ba4f18`
(`3ba4f184237c3b3e96182acbe61adf54e111a912`) gives the same exit statuses. Found while
rechecking corpus98-warpspec for [`warpspec-002`](warpspec-002.md) and
[`warpspec-005`](warpspec-005.md). The reference is TLC `ee917f6` (tlaplus/tlaplus
`ee917f66ce5cd75fe18845f5fdd9aa0dbdf41e9c`, tla2tools 2026-12-06) with `-workers 1` on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `918a990f`.

## Reproduction

`LabeledBox.tla`:

```tla
---- MODULE LabeledBox ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' = CASE x = 1 -> 1
Spec == Init /\ [][Next]_x
Prop == L :: [](x = 1)
====
```

`LabeledBox.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
CHECK_DEADLOCK FALSE
```

```sh
warpspec check --cpu --threads 1 LabeledBox.tla LabeledBox.cfg
```

WarpSpec exits 12:

```text
warpspec: note: PROPERTY Prop: []P checked as an invariant
Error: Invariant Prop is violated by the initial state:
x = 0
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -config LabeledBox.cfg LabeledBox` exits 75. It
computes the successors of the initial state before it checks the property, and stops on the
`CASE`; its diagnostic replay then also prints the violation:

```text
Error: TLC threw an unexpected exception.
...
: Attempted to evaluate a CASE with no conditions true.
...
Error: Temporal property Prop was violated.
```

Without the label, TLC also checks `[](x = 1)` as an invariant, and both tools exit 12.

### Variants

Each row replaces `Next`, an added `INVARIANT Inv` and `Prop` in the module above; `Inv` is
`TRUE` where the row does not give it. `3ba4f18` gives the same exit status as `e9becb8b` on
every row.

| `Next` | `Inv` | `Prop` | TLC | WarpSpec |
| --- | --- | --- | --- | --- |
| `x' = CASE x = 1 -> 1` | `TRUE` | `L :: [](x = 1)` | exit 75, `CASE` error | exit 12, `Prop` as an invariant |
| `x < 3 /\ x' = x + 1` | `TRUE` | `[](~<>(x = 0))` | exit 12 | exit 13 |
| `x < 3 /\ x' = x + 1` | `IF x = 2 THEN <<1>>[2] = 1 ELSE TRUE` | `[](~<>(x = 0))` | exit 12, `Prop` violated | exit 76, evaluating `Inv` failed at `x = 2` |
| `x' = CASE x = 1 -> 1` | `TRUE` | `[](x = 1)` | exit 12 | exit 12 |
| `x < 3 /\ x' = x + 1` | `TRUE` | `L :: [](x = 0)` | exit 12 | exit 12 |
| `x < 3 /\ x' = x + 1` | `TRUE` | `[]~(x = 0)` | exit 12 | exit 12 |
| `x < 3 /\ x' = x + 1` | `IF x = 1 THEN <<1>>[2] = 1 ELSE TRUE` | `L :: [](x = 0)` | exit 76 | exit 76 |

The last four rows agree: the forms TLC checks as invariants, and a labeled `[]P` whose
violation is the only failure.

## Expected behavior

WarpSpec should check during the search exactly the properties that TLC checks as invariants,
and check the others in the phase TLC checks them, so that the failure it reports first and
its exit status are TLC's.

## Impact

In corpus98-warpspec, rerun with `e9becb8b`, six entries are of this kind. In five, such as
`4d6261fa` and `871cf3cf`, the generator labeled `[]var1` or `[](CASE ...)`, and an action or
the property fails to evaluate on a later state: TLC exits 75 and WarpSpec 12. In
`203058c9`, `Prop == [](~(<>(step <= 1)))`: TLC reports its violation, and WarpSpec fails to
evaluate an invariant on a state TLC does not reach, exit 76. FuzzTLA's generator emits labels
on temporal subformulas routinely; in hand-written specifications, a labeled `[]P` in a
`PROPERTY` and `[]~<>P` are both unusual.

## Resolution

Fixed by [WarpSpec #237](https://github.com/praveenperera/warpspec/pull/237) (`840d5869`),
released in v0.4.0 (`67b6b00dcc2d`). WarpSpec keeps labeled `[]P` in the liveness checker and
checks safety-temporal violations such as `[]~<>P` during the search. The reproduction and all
seven variants match TLC `7c00e6c` with both the `auto` and `jit` CPU backends. FuzzTLA
`dc9eaed8d`; Apalache 0.63.0 (`67b8ec69`) was not run.
