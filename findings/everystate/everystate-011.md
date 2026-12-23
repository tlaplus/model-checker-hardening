---
state: closed
labels: [everystate]
---

# everystate folds an `IF` in a temporal property without evaluating its condition

## Summary

In `(IF c THEN <>FALSE ELSE FALSE) ~> FALSE` both branches are false, so the property holds whatever
`c` is. TLC still evaluates `c` while it builds the tableau and stops when `c` fails, as `1 = x % x`
does with `x = 0`, exit 255 ([`tlc-009`](../TLC/tlc-009.md)). everystate simplifies the `IF` without
evaluating `c` and passes, or reports a violation where the folded formula is violated.

This is the defect of [`warpspec-008`](../warpspec/warpspec-008.md).

Observed with everystate 0.4.13 (mattzcarey/everystate `dd2f6fb87f67991d9ce7bbaa52d88c33b7273b4e`,
2026-12-17, the head of `main`), built natively on aarch64 Linux by `make everystate-build`. The
reference is TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools
2026-12-16) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`b5e72e3a`. No mattzcarey/everystate issue covers it on 2026-12-18.

## Reproduction

`FoldedIf.tla`:

```tla
---- MODULE FoldedIf ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' = x
Spec == Init /\ [][Next]_x
Prop == (IF 1 = x % x THEN <>FALSE ELSE FALSE) ~> FALSE
====
```

`FoldedIf.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
everystate -workers 1 -deadlock -config FoldedIf.cfg FoldedIf.tla
```

everystate exits 0:

```text
Model checking completed. No error has been found.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config FoldedIf.cfg FoldedIf` exits 255:

```text
Error: The second argument of % should be a positive number, but instead it is:
0
```

### Variants

The rows of `warpspec-008`; each replaces `Prop`, the reproduction is the first.

| `Prop` | TLC | everystate |
| --- | --- | --- |
| `(IF 1 = x % x THEN <>FALSE ELSE FALSE) ~> FALSE` | 255 | 0 |
| `~(IF 1 = x % x THEN <>FALSE ELSE FALSE)` | 255 | 0 |
| `~(IF 1 = x % x THEN []FALSE ELSE <>FALSE)` | 255 | 0 |
| `<>(IF 1 = x % x THEN <>FALSE ELSE FALSE)` | 255 | 13 |
| `(IF 1 = x % x THEN []<>(x = 1) ELSE FALSE) ~> FALSE` | 255 | 255 |
| `(x % x = 0) ~> FALSE` | 255 | 255 |
| `~(IF 1 = x % x THEN FALSE ELSE FALSE)` | 75 | 75 |

TLC's 255 is `tlc-009`, an evaluation error in a constant eventuality; everystate should report the
error, with TLC's or the more accurate exit 75, not pass.

## Expected behavior

everystate should evaluate the condition of an `IF` in a temporal property, as TLC does.

## Impact

Found by running the reproductions of the other generic checkers' findings on everystate
([cross-check report](../../docs/reports/cross-check-generic-checkers.md)). The reproduction of
`warpspec-008` passes on everystate.

## Resolution

everystate fixed this in
[`b0a4442c`](https://github.com/mattzcarey/everystate/commit/b0a4442c2a1cfc7f985b10fb4ee913abb42f393e),
"Evaluate temporal properties, function constructors and UNION as TLC does", released in `v0.4.14`.
Its parent `06b376b` fails tests of this finding. `checkers/everystate` pins `v0.4.14`
(mattzcarey/everystate `2ac4793c49a5c90adf77b3951b0ef61733040488`).

Rechecked on 2026-12-23 with `v0.4.14`, built by `make everystate-build` on aarch64 Linux, against
TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16):
the reproduction and every variant row give TLC's exit status. So do ten further conditions, also
under `[]`, `<>` and in a `LET`. FuzzTLA `53997db1`.
