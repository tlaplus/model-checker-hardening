---
state: closed
labels: [ttla]
---

# ttla does not evaluate a function constructor in a record field that is not selected

## Summary

TLC evaluates all fields of a record when it selects one, including function constructors, so `[a
|-> [i \in {1} |-> <<1>>[2]], b |-> 5].b` stops with the error in field `a`, exit 75. ttla returns
5. The same holds for the `DOMAIN` of the function constructor and for a set that contains it.

TLC keeps a function constructor in a tuple unevaluated (last row), and ttla agrees. ttla reports
an error that is not in a function constructor (row 7). IronTLA has the same defect,
[`irontla-030`](../irontla/irontla-030.md).

Observed with ttla `v0.15.0` (voiys/tiger-tla `0af9205e88dd87715ff86aa307853bd237204952`), the
version that `checkers/ttla` then pinned, built with `make ttla-build` on aarch64 Linux. It also
reproduces on `v0.17.0` (`a88c51798672a8cd686c47cfecefb45d43195422`), which is now pinned. No voiys/tiger-tla issue found on 2026-12-23 covers it. The reference is TLC
`7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on
OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `53997db1`.

## Reproduction

`RecordField.tla`:

```tla
---- MODULE RecordField ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == [a |-> [i \in {1} |-> <<1>>[2]], b |-> 5].b = 5
====
```

`RecordField.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
ttla -workers 1 -deadlock -config RecordField.cfg RecordField.tla
```

ttla exits 0.

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config RecordField.cfg RecordField` exits 75:

```text
Error: Attempted to access index 2 of tuple
```

### Variants

Each row gives the definitions that replace those of the reproduction. A definition that a row does
not give is `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` or `Spec == Init /\ [][Next]_x`. The
rows are the regression tests `ttla-032-*`.

| Definitions | TLC | ttla |
| --- | --- | --- |
| `Inv == [a \|-> [i \in {1} \|-> <<1>>[2]], b \|-> 5].b = 5` | 75 | 0 |
| `Inv == [b \|-> 5, a \|-> [i \in {1} \|-> <<1>>[2]]].b = 5` | 75 | 0 |
| `Inv == [a \|-> DOMAIN [i \in {1} \|-> <<1>>[2]], b \|-> 5].b = 5` | 75 | 0 |
| `Inv == [a \|-> {[i \in {1} \|-> <<1>>[2]]}, b \|-> 5].b = 5` | 75 | 0 |
| `G(r) == r.b`, `Inv == G([a \|-> [i \in {1} \|-> <<1>>[2]], b \|-> 5]) = 5` | 75 | 0 |
| `Next == x < 2 /\ x' = x + [a \|-> [i \in {1} \|-> <<1>>[2]], b \|-> 1].b` | 75 | 0 |
| `Inv == [a \|-> <<1>>[2], b \|-> 5].b = 5` | 75 | 75 |
| `Inv == [a \|-> [i \in {1, 2} \|-> <<1>>[i]], b \|-> 5].a[1] = 1` | 0 | 0 |
| `Inv == <<[i \in {1} \|-> <<1>>[2]], 5>>[2] = 5` | 0 | 0 |

## Expected behavior

ttla should evaluate the fields of a record as TLC does, and exit 75.

## Impact

ttla passes an invariant that TLC cannot evaluate, so an error in the specification stays hidden.

## Resolution

ttla fixed this in [`c686f9a`](https://github.com/voiys/tiger-tla/commit/c686f9ae1997fd94c9600013b909bb7b8f3e6875),
"fix(eval,liveness,ir): resolve all 8 open fuzztla ttla issues (#686, #715-#718, #720-#722)".
`checkers/ttla` now pins `9071acfd7767e59868e933b07d96bef6188b4393`.

Rechecked on 2026-12-25 with `make ttla-build` (Zig 0.17.1 on aarch64 macOS) via
`script/regression.py` against TLC `7c00e6c` recorded in FuzzTLA `b7b4710c`: the reproduction and
all 9 variant rows (`ttla-032-*`) give TLC's exit status.
