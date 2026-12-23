---
state: closed
labels: [everystate]
---

# everystate gives a verdict without reporting an evaluation error in a fairness condition

## Summary

TLC evaluates the fairness conditions of the specification and of the property on every state and
step it adds to the liveness graph. An error there stops it, exit 255
([`tlc-010`](../TLC/tlc-010.md) is about this status). everystate misses the error if it can decide
the property without the failing state: it reports `WF_x(A)` as violated, exit 13, if `A` is
enabled in `x = 0` and fails to evaluate in `x = 1`; and it passes, exit 0, if the property holds
in the initial state, whatever the fairness condition of the specification is.

If the failing evaluation is needed for the result, everystate reports it with TLC's status. The
tests of [`irontla-034`](../irontla/irontla-034.md) showed the difference.
[`everystate-005`](everystate-005.md) is the order of errors in state predicates.

Observed with everystate `06b376b` (mattzcarey/everystate
`06b376ba87b4ccd73447d396be4a7e992dc52296`, after `v0.4.13`, the head of `main` on 2026-12-21) and
`101535b` (`101535b901ed10a521bbadef647498b77acd9d95`), built with `make everystate-build` on
aarch64 Linux. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `e7a6da78`.

## Reproduction

`FairnessError.tla`:

```tla
---- MODULE FairnessError ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == WF_x(<<1>>[x + 1] = 1 /\ x' = x + 1)
====
```

`FairnessError.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
everystate -workers 1 -deadlock -config FairnessError.cfg FairnessError.tla
```

everystate exits 13:

```text
Error: Temporal property Prop was violated.
Error: The following behavior constitutes a counter-example:
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config FairnessError.cfg FairnessError`
exits 255:

```text
Error: The behavior up to this point is:
```

### Variants

Each row gives the definitions that differ from the module above. The rows are the regression tests
`everystate-016-*`.

| Definitions | TLC | everystate `101535b` | everystate `06b376b` |
| --- | --- | --- | --- |
| `Prop == WF_x(<<1>>[x + 1] = 1 /\ x' = x + 1)` | 255 | 13, violated | 13, violated |
| `Prop == SF_x(<<1>>[x + 1] = 1 /\ x' = x + 1)` | 255 | 13, violated | 13, violated |
| `Prop == WF_x(x < 5 /\ <<1>>[x + 1] = 1 /\ x' = x + 1)` | 255 | 13, violated | 13, violated |
| `Prop == <>(x = 0)`, `Spec == Init /\ [][Next]_x /\ WF_x(<<1>>[2] = 1 /\ x' = x + 1)` | 255 | 0 | 0 |
| `Prop == <>(x = 0) \/ []<>(x = 5)`, `Spec == Init /\ [][Next]_x /\ WF_x(<<1>>[2] = 1 /\ x' = x + 1)` | 255 | 0 | 0 |
| `Prop == <>(x = 0)`, `Spec == Init /\ [][Next]_x /\ WF_x(<<1>>[x + 1] = 1 /\ x' = x + 1)` | 255 | 0 | 0 |
| `Prop == WF_x(<<1>>[2] = 1 /\ x' = x + 1)` | 255 | 255 | 255 |
| `Prop == <>(x = 1)`, `Spec == Init /\ [][Next]_x /\ WF_x(<<1>>[2] = 1 /\ x' = x + 1)` | 255 | 255 | 255 |

## Expected behavior

everystate should evaluate the fairness conditions on every state and step of the liveness graph
and report an error.

## Impact

everystate reports success, or a violation, for a specification with an undefined fairness
condition.

## Resolution

everystate fixed this in
[`b0a4442c`](https://github.com/mattzcarey/everystate/commit/b0a4442c2a1cfc7f985b10fb4ee913abb42f393e),
"Evaluate temporal properties, function constructors and UNION as TLC does", released in `v0.4.14`.
Its parent `06b376b` fails tests of this finding. `checkers/everystate` pins `v0.4.14`
(mattzcarey/everystate `2ac4793c49a5c90adf77b3951b0ef61733040488`).

Rechecked on 2026-12-23 with `v0.4.14`, built by `make everystate-build` on aarch64 Linux, against
TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16):
the reproduction and every variant row give TLC's exit status. So do 12 further conditions, such as
`<>[][A]_v` and `SF_v(A)` in the specification. FuzzTLA `53997db1`.
