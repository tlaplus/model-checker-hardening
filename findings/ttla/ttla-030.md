---
state: closed
labels: [ttla]
---

# ttla accepts a primed operator application that TLC cannot use as an assignment

## Summary

With `I(a) == a`, TLC does not take `I(x)' = x + 1` as an assignment: it evaluates the parameter in
the next state, where `x` has no value yet, and exits 75. ttla assigns `x'` and checks the model.
The same holds for `\in`, `UNCHANGED I(x)`, `I(x') = x`, a `LET` operator and `ENABLED`.

If an earlier conjunct assigns `x'`, both agree. ttla reports the error if the body of `I` is more
than its parameter. The case of `UNCHANGED` in tla-rs is a known upstream issue,
fabracht/tla-rs#556. The other checkers give TLC's result.

Observed with ttla `v0.15.0` (voiys/tiger-tla `0af9205e88dd87715ff86aa307853bd237204952`), the
version that `checkers/ttla` then pinned, built with `make ttla-build` on aarch64 Linux. It also
reproduces on `v0.17.0` (`a88c51798672a8cd686c47cfecefb45d43195422`), which is now pinned. No voiys/tiger-tla issue found on 2026-12-23 covers it. The reference is TLC
`7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on
OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `53997db1`.

## Reproduction

`PrimedParameter.tla`:

```tla
---- MODULE PrimedParameter ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
I(a) == a
Init == x = 0
Next == x < 2 /\ I(x)' = x + 1
Spec == Init /\ [][Next]_x
====
```

`PrimedParameter.cfg`:

```text
SPECIFICATION Spec
```

```sh
ttla -workers 1 -deadlock -config PrimedParameter.cfg PrimedParameter.tla
```

ttla exits 0.

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config PrimedParameter.cfg PrimedParameter` exits 75:

```text
Error: TLC threw an unexpected exception.
```

### Variants

Each row gives the definitions that replace those of the reproduction. A definition that a row does
not give is `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` or `Spec == Init /\ [][Next]_x`. The
rows are the regression tests `ttla-030-*`.

| Definitions | TLC | ttla |
| --- | --- | --- |
| `I(a) == a`, `Next == x < 2 /\ I(x)' = x + 1` | 75 | 0 |
| `I(a) == a`, `Next == x < 2 /\ I(x)' \in {x + 1}` | 75 | 0 |
| `I(a) == a`, `J(b) == I(b)`, `Next == x < 2 /\ J(x)' = x + 1` | 75 | 0 |
| `Next == x < 2 /\ LET I(a) == a IN I(x)' = x + 1` | 75 | 0 |
| `I(a, b) == b`, `Next == I(1, x)' = x` | 75 | 0 |
| `I(a) == a`, `Next == I(x') = x` | 75 | 0 |
| `I(a) == a`, `Next == UNCHANGED I(x)` | 75 | 0 |
| `I(a) == a`, `Inv == ENABLED (I(x)' = x)` | 75 | 0 |
| `I(a) == a + 0`, `Next == x < 2 /\ I(x)' = x + 1` | 75 | 75 |
| `I(a) == a`, `Next == x < 2 /\ x' = x + 1 /\ I(x)' = x + 1` | 0 | 0 |

## Expected behavior

ttla should report that `x'` has no value, as TLC does.

## Impact

ttla checks a specification that TLC cannot. The meaning that ttla gives it is the one of TLA+, so
the verdict is right, but the specification does not run on TLC.

## Resolution

ttla fixed this in [`c686f9a`](https://github.com/voiys/tiger-tla/commit/c686f9ae1997fd94c9600013b909bb7b8f3e6875),
"fix(eval,liveness,ir): resolve all 8 open fuzztla ttla issues (#686, #715-#718, #720-#722)".
`checkers/ttla` now pins `9071acfd7767e59868e933b07d96bef6188b4393`.

Rechecked on 2026-12-25 with `make ttla-build` (Zig 0.17.1 on aarch64 macOS) via
`script/regression.py` against TLC `7c00e6c` recorded in FuzzTLA `b7b4710c`: the reproduction and
all 10 variant rows (`ttla-030-*`) give TLC's exit status.
