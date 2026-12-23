---
state: closed
labels: [warpspec]
---

# WarpSpec checks a property that TLC rejects as constant after expanding operators

## Summary

Before computing any state, TLC splits each `PROPERTY` into parts, expanding applications of
user-defined operators, `LET` definitions and a bounded `\A` whose domain it can evaluate without a
state. A part that is the constant `FALSE`, such as `Never(x)` with `Never(v) == FALSE`, makes TLC
stop with "The spec is trivially false because FALSE is false.", exit 151. WarpSpec checks such a
property and reports a violation in the initial state, exit 13. It rejects a constant `FALSE`
written in the property itself, as TLC does.

This is the defect of [`tlx-011`](../tlx/tlx-011.md). [`warpspec-010`](warpspec-010.md) is the
invariant counterpart, a constant `FALSE` invariant over a set of functions.

Observed with WarpSpec 0.5.0 (praveenperera/warpspec `22207ce566c6d890d528d105a4d1439d75a6cd39`,
2026-12-14, the head of `master`), run as `warpspec check --cpu`, built natively on aarch64 Linux by
`make warpspec-build`. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `b5e72e3a`. No praveenperera/warpspec issue covers
it on 2026-12-18.

## Reproduction

`FalseOperator.tla`:

```tla
---- MODULE FalseOperator ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Never(v) == FALSE
Pick(a, b) == b
Prop == Never(x)
====
```

`FalseOperator.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
CHECK_DEADLOCK FALSE
```

```sh
warpspec check --cpu --threads 1 FalseOperator.tla FalseOperator.cfg
```

WarpSpec exits 13:

```text
Error: Property Never is violated by the initial state:
x = 0
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config FalseOperator.cfg FalseOperator` exits
151:

```text
Error: The spec is trivially false because FALSE is false.
```

### Variants

The rows of `tlx-011`; each replaces `Prop`, the reproduction is the first.

| `Prop` | TLC | WarpSpec |
| --- | --- | --- |
| `Never(x)` | 151 | 13 |
| `[](x >= 0) /\ Never(x)` | 151 | 13 |
| `LET N(v) == FALSE IN N(x)` | 151 | 13 |
| `Pick(x, FALSE)` | 151 | 13 |
| `\A q \in {IF FALSE THEN x ELSE 1} : FALSE` | 151 | 13 |
| `Never(1)` | 151 | 151 |
| `[](x >= 0) /\ FALSE` | 151 | 151 |
| `\A q \in {x} : FALSE` | 13 | 13 |

## Expected behavior

WarpSpec should split a property as TLC does and reject a constant `FALSE` part.

## Impact

Found by running the reproductions of the other generic checkers' findings on WarpSpec ([cross-check
report](../../docs/reports/cross-check-generic-checkers.md)). The reproduction of `tlx-011` fails on
WarpSpec.

## Resolution

WarpSpec fixed this between `22207ce` and `c10fd51`; the commit was not determined.
`checkers/warpspec` pins `fef03c7` (praveenperera/warpspec
`fef03c780c096c6319190effdb05e58911f00e65`).

Rechecked on 2026-12-23 with `fef03c7`, built by `make warpspec-build` on aarch64 Linux, against
TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16):
the reproduction and every variant row give TLC's exit status. So do five further operators, also
in a conjunction, a `LET` and under `\A`. FuzzTLA `53997db1`.
