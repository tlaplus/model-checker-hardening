---
state: closed
labels: [ttla]
---

# ttla compares a tuple with a record as unequal, where TLC stops

## Summary

TLC cannot compare the integer domain of a tuple with the string domain of a record and exits 75.
ttla evaluates `<<1>> # [a |-> 1]` to `TRUE` and passes the invariant, in `Next` as well. For `=`,
it rejects the invariant as equal to `FALSE`, exit 151. The same holds for function constructors
with such domains.

If the two are elements of one set, ttla reports the error. [`tlx-025`](../tlx/tlx-025.md) was the
same defect of tlx.

Observed with ttla `v0.15.0` (voiys/tiger-tla `0af9205e88dd87715ff86aa307853bd237204952`), the
version that `checkers/ttla` then pinned, built with `make ttla-build` on aarch64 Linux. It also
reproduces on `v0.17.0` (`a88c51798672a8cd686c47cfecefb45d43195422`), which is now pinned. No voiys/tiger-tla issue found on 2026-12-23 covers it. The reference is TLC
`7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on
OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `53997db1`.

## Reproduction

`TupleAndRecord.tla`:

```tla
---- MODULE TupleAndRecord ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == <<1>> # [a |-> 1]
====
```

`TupleAndRecord.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
ttla -workers 1 -deadlock -config TupleAndRecord.cfg TupleAndRecord.tla
```

ttla exits 0.

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config TupleAndRecord.cfg TupleAndRecord` exits 75:

```text
Error: Attempted to compare an integer with non-integer: "a".
```

### Variants

Each row gives the definitions that replace those of the reproduction. A definition that a row does
not give is `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` or `Spec == Init /\ [][Next]_x`. The
rows are the regression tests `ttla-031-*`.

| Definitions | TLC | ttla |
| --- | --- | --- |
| `Inv == <<1>> # [a \|-> 1]` | 75 | 0 |
| `Inv == <<1>> = [a \|-> 1]` | 75 | 151 |
| `Inv == <<1>> # [i \in {"a"} \|-> 1]` | 75 | 0 |
| `Inv == [i \in {2} \|-> 1] # [a \|-> 1]` | 75 | 0 |
| `Next == x < 2 /\ <<1>> # [a \|-> 1] /\ x' = x + 1` | 75 | 0 |
| `Inv == {<<1>>, [a \|-> 1]} # {}` | 75 | 75 |
| `Inv == <<1>> # [i \in {2} \|-> 1]` | 0 | 0 |

## Expected behavior

ttla should report that the values cannot be compared, exit 75.

## Impact

ttla gives a verdict on a type error in the specification that TLC reports.

## Resolution

ttla fixed this in [`c686f9a`](https://github.com/voiys/tiger-tla/commit/c686f9ae1997fd94c9600013b909bb7b8f3e6875),
"fix(eval,liveness,ir): resolve all 8 open fuzztla ttla issues (#686, #715-#718, #720-#722)".
`checkers/ttla` now pins `9071acfd7767e59868e933b07d96bef6188b4393`.

Rechecked on 2026-12-25 with `make ttla-build` (Zig 0.17.1 on aarch64 macOS) via
`script/regression.py` against TLC `7c00e6c` recorded in FuzzTLA `b7b4710c`: the reproduction and
all 7 variant rows (`ttla-031-*`) give TLC's exit status.
