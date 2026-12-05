---
state: open
labels: [warpspec]
---

# WarpSpec compares `Nat`, `Int` and `Seq(S)` with finite sets where TLC stops

## Summary

TLC cannot compare an infinite set such as `Nat`, `Int` or `Seq(Nat)` with a finite set. When
it has to, for example to test membership in a set that has both as elements, it stops with
"Attempted to compare overridden value Nat with non-overridden value" or "Attempted to compare
the set {} with the value: Nat", an evaluation error with exit 75. WarpSpec evaluates these
comparisons. It passes such specifications, or reports a violation where TLC reports the
error. When the expression is constant, `3ba4f18` instead rejects the invariant as equal to
`FALSE`, with exit 151. Through a variable, `x \in {Nat, {0}}` and
`<<x>> \notin {Seq(Nat), {<<1>>}}` pass on `3ba4f18`, while `{x} \in {Nat, {0}}` is refused
with exit 1.

Observed with WarpSpec `6ba9097` (praveenperera/warpspec
`6ba9097e5be6f13ccf717d711c2acc7022a17bef`, 2026-12-03) in corpus98-warpspec (CPU) and
corpus99-warpspec-gpu (GPU), and reproduced on the CPU with `0fe8c52`
(`0fe8c526abf33be6f874c0d407ff142f2ca218fb`) and `3ba4f18`
(`3ba4f184237c3b3e96182acbe61adf54e111a912`, 2026-12-05, the head of the default branch),
including `warpspec tlc`, the TLC-compatible command line of `3ba4f18`. The reference is TLC
`5073dc5` (tlaplus/tlaplus `5073dc59fc5b1e90558b178f034f910a0d1aab2d`, tla2tools 2026-12-03) on
OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `d6ce11e4`.

## Reproduction

`NatMember.tla`:

```tla
---- MODULE NatMember ----
EXTENDS Naturals, Sequences
VARIABLE x
Init == x = {0}
Next == UNCHANGED x
Inv == x \in {Nat, {0}}
====
```

`NatMember.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
CHECK_DEADLOCK FALSE
```

```sh
warpspec check --cpu --threads 1 NatMember.tla NatMember.cfg
```

All three WarpSpec revisions, and `warpspec tlc -workers 1 NatMember` on `3ba4f18`, exit 0:

```text
Model checking completed. No error has been found.
2 states generated, 1 distinct states found, 0 states left on queue.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -config NatMember.cfg NatMember` exits 75:

```text
Error: Attempted to compare overridden value Nat with non-overridden value:
{0}
While working on the initial state:
x = {0}
```

### Variants

Each row replaces `Init` and `Inv` of the module above. TLC exits 75 on every row.

| `Init` | `Inv` | WarpSpec `6ba9097`, `0fe8c52` | WarpSpec `3ba4f18` |
| --- | --- | --- | --- |
| `x = {0}` | `x \in {Nat, {0}}` | exit 0 | exit 0 |
| `x = 0` | `{} \in {Nat, {1}}` | exit 12, violated in the initial state | exit 151, "The invariant of Inv is equal to FALSE" |
| `x = 0` | `{Nat, {}} = {{}}` | exit 12 | exit 151 |
| `x = 0` | `<<x>> \notin {Seq(Nat), {<<1>>}}` | `6ba9097` exit 1 (refused), `0fe8c52` exit 0 | exit 0 |
| `x = CHOOSE s \in {Nat, {}} : FALSE` | `TRUE` | exit 1 (refused) | exit 75, "CHOOSE with no element" |
| `x = 0` | `{x} \in {Nat, {0}}` | exit 1 (refused) | exit 1 (refused) |

The last two rows are as TLC requires: a refusal or an evaluation error.

## Expected behavior

WarpSpec should stop with TLC's evaluation error, exit 75 or 76, wherever TLC compares a
non-enumerable set (`Nat`, `Int`, `Seq(S)` and the like) with a finite set, as it does for
other comparisons that TLC cannot make
([finite-set-containing-infinite-set](../../conformance/finite-set-containing-infinite-set.md)
records TLC's side).

## Impact

In corpus99-warpspec-gpu, TLC stopped with this error on 9 aggregator deviations, on which
WarpSpec `6ba9097` passed 6, such as `48026b53`, and reported a counterexample on 3, such as
`c7b1c9db`. On `3ba4f18`, the 6 still pass, 2 report a counterexample and 1, `bf220d53`, is
rejected with exit 151. corpus98-warpspec had 2 more, such as `a884cbe1`. A user who relies on
WarpSpec's TLC compatibility gets a verdict for a specification that TLC cannot check. The
pattern is rare outside generated specifications, since a set holding `Nat` is unusual.
