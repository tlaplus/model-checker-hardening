---
state: closed
labels: [irontla]
---

# IronTLA loses the next state when an operator argument is applied to a primed expression

## Summary

With `Ap(Op(_), v) == Op(v)`, `Next == Ap(Id, x' = 1 - x)` passes the action `x' = 1 - x` through a
higher-order operator. TLC evaluates it as the action itself. IronTLA stops with "Undefined
identifier", exit 75, at the definition of `Id`, where TLC passes. The same action applied through
`Id` directly gives TLC's result.

This is the defect of [`manyan-011`](../manyan/manyan-011.md), fixed in Manyan v0.18.0.

Observed with IronTLA 1.0.6 (miolini/irontla `84fb49aaed28d91351c79fed0c5fe3c4c016cb4a`, 2026-12-18,
the head of `main`), run with `--no-aot --no-gpu` as the static x86-64 build of `make
irontla-build`; the pinned v0.17.1 (`5b91dac`) gives the same exit status on the reproduction. The
reference is TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools
2026-12-16) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`b5e72e3a`. No miolini/irontla issue covers it on 2026-12-18.

Fixed in [IronTLA v1.0.7](https://github.com/miolini/irontla/releases/tag/v1.0.7), by
[`d7fed0a3`](https://github.com/miolini/irontla/commit/d7fed0a30dc8d93a03100dc023888d405c40a62d),
and verified on [`v1.0.11`](https://github.com/miolini/irontla/releases/tag/v1.0.11) (`7895464e`)
on 2026-12-22: every reproduction and variant gives the exit status of TLC `7c00e6c`.

## Reproduction

`OpArgPrime.tla`:

```tla
---- MODULE OpArgPrime ----
EXTENDS Naturals
VARIABLE x
Id(a) == a
Ap(Op(_), v) == Op(v)
Init == x = 0
Next == Ap(Id, x' = 1 - x)
Spec == Init /\ [][Next]_x
P == x \in {0, 1}
====
```

`OpArgPrime.cfg`:

```text
SPECIFICATION Spec
INVARIANT P
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config OpArgPrime.cfg OpArgPrime.tla
```

IronTLA exits 75:

```text
Error: Undefined identifier (line 4)
Error: Failed to evaluate next states.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config OpArgPrime.cfg OpArgPrime` exits 0:

```text
Model checking completed. No error has been found.
```

### Variants

The rows of `manyan-011` without folds; each replaces `Next` and the invariant `P`. The reproduction
is the first.

| `Next`, `P` | TLC | IronTLA |
| --- | --- | --- |
| `Ap(Id, x' = 1 - x)`, `x \in {0, 1}` | 0 | 75 |
| `Id(x' = 1 - x)`, `x \in {0, 1}` | 0 | 0 |
| `x' = 1 - x`, `ENABLED Ap(Id, x' = x)` | 0 | 76 |
| `x' = 1 - x`, `ENABLED Id(x' = x)` | 0 | 0 |

## Expected behavior

IronTLA should evaluate an action passed through an operator argument as the action itself, as TLC
does.

## Impact

Found by running the reproductions of the other generic checkers' findings on IronTLA ([cross-check
report](../../docs/reports/cross-check-generic-checkers.md)). The reproduction of `manyan-011` fails
on IronTLA.
