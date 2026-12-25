---
state: closed
labels: [ttla]
---

# ttla evaluates an `ASSUME` that is not constant-level instead of rejecting it

## Summary

TLA+ requires the formula of an `ASSUME` to be constant-level. SANY rejects one that mentions a
variable, a primed variable or a temporal operator, and TLC exits 150 before it checks anything.
ttla evaluates the assumption instead. If the evaluation needs no variable, as in `TRUE \/ x = 0`,
the model is checked and passes, exit 0. Otherwise ttla reports that the assumption fails or cannot
be evaluated, exit 10.

The same defect in tla-rs is a known upstream issue, fabracht/tla-rs#328. Manyan, tlx and WarpSpec
reject the module as TLC does. [`everystate-017`](../everystate/everystate-017.md) and
[`irontla-041`](../irontla/irontla-041.md) are the same defect.

Conversely, `ASSUME A(x)` with `A(v) == TRUE` is constant-level, because `A` ignores its parameter.
TLC accepts it; ttla evaluates the argument and exits 10 (last row).

Observed with ttla `v0.15.0` (voiys/tiger-tla `0af9205e88dd87715ff86aa307853bd237204952`), the
version that `checkers/ttla` then pinned, built with `make ttla-build` on aarch64 Linux. It also
reproduces on `v0.17.0` (`a88c51798672a8cd686c47cfecefb45d43195422`), which is now pinned. No voiys/tiger-tla issue found on 2026-12-23 covers it. The reference is TLC
`7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on
OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `53997db1`.

## Reproduction

`NonconstantAssume.tla`:

```tla
---- MODULE NonconstantAssume ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
ASSUME TRUE \/ x = 0
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
====
```

`NonconstantAssume.cfg`:

```text
SPECIFICATION Spec
```

```sh
ttla -workers 1 -deadlock -config NonconstantAssume.cfg NonconstantAssume.tla
```

ttla exits 0.

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config NonconstantAssume.cfg NonconstantAssume` exits 150:

```text
Semantic errors: *** Errors: 1
```

### Variants

Each row gives the definitions that replace those of the reproduction. A definition that a row does
not give is `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` or `Spec == Init /\ [][Next]_x`. The
rows are the regression tests `ttla-029-*`.

| Definitions | TLC | ttla |
| --- | --- | --- |
| `ASSUME TRUE \/ x = 0` | 150 | 0 |
| `ASSUME x = 0 \/ TRUE` | 150 | 10 |
| `ASSUME x = 0` | 150 | 10 |
| `ASSUME x' = x' \/ TRUE` | 150 | 10 |
| `ASSUME []TRUE` | 150 | 10 |
| `Q == x >= 0`, `ASSUME TRUE \/ Q` | 150 | 0 |
| `ASSUME \A q \in {} : x = q` | 150 | 0 |
| `ASSUME ENABLED Next` | 150 | 10 |
| `A(v) == TRUE`, `ASSUME A(x)` | 0 | 10 |

## Expected behavior

ttla should check the level of each assumption and reject a module whose assumption is not
constant-level, exit 150.

## Impact

ttla accepts a specification that SANY rejects. An assumption about a variable is a mistake of the
author, which stays hidden when the evaluation happens to need no variable.

## Resolution

ttla fixed this in [`c686f9a`](https://github.com/voiys/tiger-tla/commit/c686f9ae1997fd94c9600013b909bb7b8f3e6875),
"fix(eval,liveness,ir): resolve all 8 open fuzztla ttla issues (#686, #715-#718, #720-#722)".
`checkers/ttla` now pins `9071acfd7767e59868e933b07d96bef6188b4393`.

Rechecked on 2026-12-25 with `make ttla-build` (Zig 0.17.1 on aarch64 macOS) via
`script/regression.py` against TLC `7c00e6c` recorded in FuzzTLA `b7b4710c`: the reproduction and
all 9 variant rows (`ttla-029-*`) give TLC's exit status.
