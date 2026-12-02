---
state: closed
labels: [manyan]
---

# Manyan reports an evaluation error of the property instead of an invariant violation

## Summary

When an invariant is violated in the third state of a behavior or later, Manyan evaluates
state predicates under `[]` in the property, including those that a `WF_v` or `SF_v`
expands into. If such a predicate fails, Manyan reports that evaluation error instead of the
invariant violation. A complete check never evaluates these predicates: without the
invariant, TLC and Manyan both pass.

In the reproduction, the property `WF_(Head(<<>>))(FALSE)` holds whatever the value of its
subscript, because `<<FALSE>>_v` is `FALSE`. TLC reports that the invariant `x < 2` is
violated. Manyan reports `Attempted to apply Head to the empty sequence` with a one-state
trace and exits 255.

Observed with Manyan `v0.19.1` (soasme/manyan `5a9b46a24045f397216034a3a4fb24a0e73a46d0`,
2026-11-29), built with GCC 13.3.0 by `make manyan-build` on aarch64 Linux; corpus94-manyan
ran an x86-64 build of the same revision. It reproduces on soasme/manyan
`8b29a2a8feb9608f38a816d3bc81a8c88e48c3b7` (after `v0.20.2`, 2026-12-01). The reference is
TLC `40a7882` (tlaplus/tlaplus `40a7882d69f4d99c29b431d53345417a17812625`, tla2tools
2026-11-28) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`eac7b85c`.

Fixed in [Manyan v0.20.3](https://github.com/soasme/manyan/releases/tag/v0.20.3), by
`f62184c`.

## Reproduction

`InvFair.tla`:

```tla
---- MODULE InvFair ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x < 10 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == x < 2
Prop == WF_(Head(<<>>))(FALSE)
====
```

`InvFair.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
PROPERTY Prop
```

```sh
manyan -workers 1 -deadlock -config InvFair.cfg InvFair.tla
```

Manyan exits 255:

```text
Finished computing initial states: 1 distinct state generated.

Error: Attempted to apply Head to the empty sequence.
Error: The behavior up to this point is:
State 1: <Initial predicate>
x = 0

2 states generated, 2 distinct states found, 1 states left on queue.
The depth of the complete state graph search is 2.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config InvFair.cfg InvFair` exits 12:

```text
Error: Invariant Inv is violated.
Error: The behavior up to this point is:
State 1: <Initial predicate>
x = 0

State 2: <Next line 5, col 9 to line 5, col 28 of module InvFair>
x = 1

State 3: <Next line 5, col 9 to line 5, col 28 of module InvFair>
x = 2
```

### Variants

Each row changes `Inv` or `Prop` in the module above.

| `Inv` | `Prop` | TLC | Manyan |
| --- | --- | --- | --- |
| `x < 2` | `WF_(Head(<<>>))(FALSE)` | invariant violated | `Head` error, 255 |
| `x < 1` | `WF_(Head(<<>>))(FALSE)` | invariant violated | invariant violated |
| `x < 3`, `x < 5`, `x < 8` | `WF_(Head(<<>>))(FALSE)` | invariant violated | `Head` error, 255 |
| `x < 20` or none | `WF_(Head(<<>>))(FALSE)` | no error | no error |
| `x < 2` | `<>(FALSE /\ [](Head(<<>>) = x))` | invariant violated | `Head` error, 255 |
| `TRUE` | `<>(FALSE /\ [](Head(<<>>) = x))` | property violated | property violated |
| `x < 2` | `<>(FALSE /\ (Head(<<>>) = x))` | invariant violated | invariant violated |
| `x < 2` | `[](x < 0 => (Head(<<>>) = x))` | invariant violated | invariant violated |
| `x < 2` | `WF_x(FALSE)` | invariant violated | invariant violated |

A violation in the second state is reported correctly. The failing predicate must be under
`[]`; under `<>` alone, or guarded by an implication, it is not evaluated. With
`WF_(Head(<<>>))(FALSE)` moved into the `SPECIFICATION`, Manyan reports the violation when the
configuration has no `PROPERTY`, and the `Head` error when it checks `PROPERTY <>(x = 2)`.

## Expected behavior

Manyan should report the invariant violation, as TLC does, and evaluate the property only as
the complete check evaluates it.

## Impact

In corpus94-manyan, a 250,000-entry pbt campaign, Manyan reported a property's evaluation
error instead of TLC's invariant violation on 3 entries. In `64d8b482` the property is
`WF_v(FALSE)` with a subscript `v` that applies `ApaFoldSet` to a `CASE` without a true arm.
In `d2177f6c` and `d127c67c` it is `<>(FALSE /\ [](E))` and `<>(FALSE => <>[]<>(E))` with a
failing `E`. Without the invariant, TLC and Manyan agree on all three. The defect turns a
safety counterexample into an error, so a user loses the trace that explains the violation.

## Resolution

Manyan fixed this in
[`f62184c`](https://github.com/soasme/manyan/commit/f62184c78dbecb42309ff33686c3a6c1f2c5d845),
"Fix model-checker-hardening issues manyan-015 through manyan-019", released in
[Manyan v0.20.3](https://github.com/soasme/manyan/releases/tag/v0.20.3) (soasme/manyan
`928f503ae8beb2b25ea358d7ba9e70a8fcf62954`, 2026-12-02), which `main` pins. Its parent
`8b29a2a` fails the reproduction and `f62184c` passes it; both were built with `make
manyan-build`.

Rechecked on 2026-12-02 with `v0.20.3` against TLC `40a7882`: the reproduction and every
variant row give TLC's exit status. FuzzTLA `faacb462`.

The corpus95-manyan report records a related check-order case that this fix does not
change and that is not this defect: with `Prop == WF_x(1 \div x = 1) => b` and an invariant
violated by the initial state, Manyan reports the `\div` error and TLC the invariant. Without
the invariant both tools report the error.
