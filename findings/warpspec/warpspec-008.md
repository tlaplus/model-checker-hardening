---
state: closed
labels: [warpspec]
---

# WarpSpec folds an `IF` in a temporal property without evaluating its condition

## Summary

In a temporal `PROPERTY`, WarpSpec folds `IF c THEN A ELSE B` to `A` when `A` and `B` fold to
the same constant, such as `<>FALSE`, `[]FALSE` and `FALSE`, which are all `FALSE`. It does not
evaluate `c`. TLC evaluates `c` on every state its liveness checker reaches; when `c` is
undefined, for example `x % x` with `x = 0`, TLC stops with an evaluation error and exit 255.
WarpSpec instead passes the property or reports its violation. So it gives a verdict for a
property that is undefined.

The fold is in both tiers of the CPU backend. In the reproduction, the interpreter declines the
property because it folds to `TRUE` ("which TLC may refuse as a tautology"), and the Cranelift
JIT passes it; with `<>` around the `IF`, the interpreter checks the folded formula and reports
a violation. When the branches differ, or the `IF` is a state predicate outside temporal
operators, WarpSpec evaluates `c` and stops as TLC does.

Observed with WarpSpec `e9becb8b` (praveenperera/warpspec
`e9becb8b3eddc1b08e9b7204644ec5216f7d6720`, 2026-12-09, the head of `master` after v0.3.2),
built with cargo 1.99.1 by `make warpspec-build` on aarch64 Linux, with the CPU preset
(`check --cpu`, `--cpu-backend auto`) and with `--cpu-backend jit`. WarpSpec `3ba4f18`
(`3ba4f184237c3b3e96182acbe61adf54e111a912`) gives the same exit statuses. Reduced from
corpus98-warpspec entry `4c70017f`, found while rechecking [`warpspec-005`](warpspec-005.md).
The reference is TLC `ee917f6` (tlaplus/tlaplus `ee917f66ce5cd75fe18845f5fdd9aa0dbdf41e9c`,
tla2tools 2026-12-06) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved.
FuzzTLA `918a990f`.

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
CHECK_DEADLOCK FALSE
```

```sh
warpspec check --cpu --threads 1 FoldedIf.tla FoldedIf.cfg
```

WarpSpec exits 0:

```text
warpspec: interpreter declined: liveness: PROPERTYs whose temporal formulas fold to TRUE, which TLC may refuse as a tautology
warpspec 0.3.1: checking FoldedIf.tla with FoldedIf.cfg on the CPU (1 thread) with the Cranelift JIT
Model checking completed. No error has been found.
2 states generated, 1 distinct states found, 0 states left on queue.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -config FoldedIf.cfg FoldedIf` exits 255:

```text
Error: The second argument of % should be a positive number, but instead it is:
0
```

### Variants

Each row replaces `Prop` in the module above. `3ba4f18` gives the same exit status as
`e9becb8b` on every row.

| `Prop` | TLC | WarpSpec |
| --- | --- | --- |
| `(IF 1 = x % x THEN <>FALSE ELSE FALSE) ~> FALSE` | exit 255 | exit 0 |
| `~(IF 1 = x % x THEN <>FALSE ELSE FALSE)` | exit 255 | exit 0 |
| `~(IF 1 = x % x THEN []FALSE ELSE <>FALSE)` | exit 255 | exit 0 |
| `<>(IF 1 = x % x THEN <>FALSE ELSE FALSE)` | exit 255 | exit 13, `Prop` violated |
| `((IF FALSE = (1 /= x % x) THEN [](TRUE ~> FALSE) ELSE FALSE) ~> FALSE) ~> FALSE` | exit 255 | exit 13, `Prop` violated |
| `(IF 1 = x % x THEN []<>(x = 1) ELSE FALSE) ~> FALSE` | exit 255 | exit 255 |
| `(x % x = 0) ~> FALSE` | exit 255 | exit 255 |
| `~(IF 1 = x % x THEN FALSE ELSE FALSE)` | exit 75 | exit 75 |

The fifth row is the shape of `4c70017f`. In the last three rows WarpSpec evaluates the
condition: the branches differ, the operand is not an `IF`, or the property is a state
predicate.

## Expected behavior

WarpSpec should evaluate the condition of an `IF` wherever TLC does, and fold the `IF` only
where the condition is constant, so that an undefined condition stops the check with TLC's
error and exit status.

## Impact

In corpus98-warpspec, rerun with `e9becb8b`, one entry, `4c70017f`, is of this kind: TLC stops
on `step % step` with `step = 0` in the condition, with exit 75, and WarpSpec reports a
liveness violation, exit 13. The pattern needs an
`IF` whose branches are equal constant temporal formulas, which generated properties reach by
nesting `~>` and `[]` over constants and hand-written ones rarely contain.

## Resolution

WarpSpec v0.4.0 (`67b6b00dcc2d`) reports the condition's evaluation error in the reproduction and
all variants, with both the `auto` and `jit` CPU backends. The reproduction and the first seven
rows exit 255; the last row exits 75, matching TLC `7c00e6c`.
[WarpSpec #237](https://github.com/praveenperera/warpspec/pull/237) (`840d5869`) keeps `[]` and
`<>` over Boolean constants from being folded away during temporal translation. FuzzTLA
`dc9eaed8d`; Apalache 0.63.0 (`67b8ec69`) was not run.
