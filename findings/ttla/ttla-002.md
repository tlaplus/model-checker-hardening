---
state: open
labels: [ttla]
---

# ttla evaluates a state-level property before the search and rejects it as constant when it is `FALSE`

## Summary

TLC decides whether a property is constant from its level, which SANY computes from the
syntax: a property that mentions a variable is state-level, even where the variable does not
affect its value, such as `IF 1 = 1 THEN FALSE ELSE x`. TLC evaluates such a property on each
initial state and reports "Property Prop is violated by the initial state" with exit 13. ttla
evaluates the property before it computes any state, and when the value does not depend on the
variables it treats the property as constant: a `FALSE` value stops it with "The property of
Prop is equal to FALSE" and exit 151, the message and status TLC gives for a constant property.
An evaluation error in that early evaluation stops ttla with exit 75 before any state, where TLC
first reports an invariant violated by an initial state. With no initial state, TLC passes and
ttla still exits 151. Invariants are not affected: `Inv == IF 1 = 1 THEN FALSE ELSE x` is
reported violated by both tools.

The opposite also occurs where SANY's level is too high: an invariant that is constant but
applies an operator of an instantiated module with `RECURSIVE` and `LET`, such as
`SetSum` of FuzzTLA's `RecursionTLC`, is checked on the initial states by TLC and rejected with
exit 151 by ttla.

Observed with ttla `a4fd43b` (voiys/tiger-tla `a4fd43b011305afabdc19df20d3a16766910273b`,
v0.10.1, 2026-12-10) in corpus105-ttla, run with `-workers 1 -deadlock`, as the x86-64 binary of
the campaign and as the aarch64 build of `make ttla-build`. The head of `main`, `402143f`
(2026-12-10), changes only documentation, benchmarks, packaging and the agent skill text. The
reference is TLC `308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`,
tla2tools 2026-12-11) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved.
FuzzTLA `af44a4bc`. No issue of voiys/tiger-tla covers it on 2026-12-11.

## Reproduction

`FoldedProperty.tla`:

```tla
---- MODULE FoldedProperty ----
EXTENDS Integers
VARIABLE x
Init == x \in BOOLEAN
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Prop == IF 1 = 1 THEN FALSE ELSE x
====
```

`FoldedProperty.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
ttla -workers 1 -deadlock -config FoldedProperty.cfg FoldedProperty.tla
```

ttla exits 151 before computing any state:

```text
Error: The property of Prop is equal to FALSE
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config FoldedProperty.cfg FoldedProperty`
exits 13:

```text
Error: Property Prop is violated by the initial state:
x = FALSE
```

### Variants

The module above with `EXTENDS Integers, Variants` (FuzzTLA's `Variants.tla` for TLC), and the
rows' changes. "Inv" adds `INVARIANT Inv` to the configuration.

| Change | TLC | ttla |
| --- | --- | --- |
| `Prop == IF 1 = 1 THEN FALSE ELSE x` | 13, violated by the initial state | 151, "equal to `FALSE`" |
| `Prop == VariantGetOrElse("A", Variant("A", FALSE), x)` | 13, violated by the initial state | 151, "The property of VariantGetOrElse is equal to FALSE" |
| `Prop == FALSE /\ x` | 151, "The spec is trivially false" | 151, "equal to `FALSE`" |
| `Init == x \in {}`, `Prop == IF 1 = 1 THEN FALSE ELSE x` | 0, no initial state | 151, "equal to `FALSE`" |
| `Init == x = FALSE`, `Inv == x`, `Prop == IF (CHOOSE b \in BOOLEAN : FALSE) THEN FALSE ELSE x` | 12, `Inv` violated by the initial state | 75, `CHOOSE` without a witness, 0 states |
| `Inv == IF 1 = 1 THEN FALSE ELSE x`, no `PROPERTY` | 12, violated by the initial state | 12, violated by the initial state |
| `R == INSTANCE RecursionTLC`, `Inv == R!SetSum({1}) = 5`, no `PROPERTY` | 12, violated by the initial state | 151, "The invariant of Inv is equal to FALSE" |

## Expected behavior

ttla should decide whether a property or invariant is constant from its level, as TLC does,
and evaluate a state-level formula on the states.

## Impact

In corpus105-ttla, this explains 135 of the 437 aggregator deviations: on 96 ttla exits 151 for
a property, on 86 of them where TLC reports a violation and on 10 where TLC passes because there
is no initial state; on 36 ttla stops with an evaluation error in the property before computing
any state, where TLC reports a violation (31) or passes (5); and on 3 ttla rejects a constant
invariant that TLC checks. An example is `fa7943ef`, `Prop == VariantGetOrElse("Tag0",
Variant("Tag0", FALSE), var0)`, on which TLC reports the invariant violated by an initial state
and ttla stops with exit 151. A user sees a configuration error where TLC shows a
counterexample.
