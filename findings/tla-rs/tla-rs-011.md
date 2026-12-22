---
state: open
labels: [tla-rs]
---

# tla-rs evaluates the consequent of `[]P ~> Q` and `[]P => <>Q` when `P` never holds

## Summary

TLC checks `[]P ~> Q` and `[]P => <>Q` through a tableau whose nodes pair the literal `P` with
the literals of `Q`. It evaluates the literals of a node in order and stops at the first false
one, so when `P` is false in every reachable state it never evaluates `Q`: no behavior satisfies
`[]P`, the property holds, and TLC passes even when `Q` fails to evaluate. tla-rs evaluates
every state predicate of the property in every state before it checks the property, and stops
with the evaluation error of `Q`, exit 255 (1 on `74717cf`).

When `P` holds in some state, or the antecedent is not an always formula, as in `b ~> Q`,
`<>b ~> Q` or `[](b => <>Q)`, TLC evaluates `Q` too, and both tools report the error.

Observed with tla-rs `74717cf` (fabracht/tla-rs `74717cf6fdcd69e668714b6643a955a58cc54eac`,
2026-12-11, version 0.24.13) in corpus113-manyan. It reproduces on `cf09881` (fabracht/tla-rs
`cf09881e79ba2df871f4263b78f3b4c713acb858`, 2026-12-16) and on `ddadc76` (fabracht/tla-rs
`ddadc76ad31db8bb522819be0ab6a232f83c281a`, 2026-12-17, the head of `main` on 2026-12-18); all
three were built with cargo 1.99.1 by `make tla-rs-build` on aarch64 Linux. The reference is TLC
`7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on
OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `67286969`. No issue
of fabracht/tla-rs covers it on 2026-12-18.

## Reproduction

`BoxLeads.tla`:

```tla
---- MODULE BoxLeads ----
EXTENDS Integers, Sequences
VARIABLES x, b
Init == x = 0 /\ b = FALSE
Next == x < 2 /\ x' = x + 1 /\ b' = FALSE
Spec == Init /\ [][Next]_<<x, b>>
Prop == []b ~> (<<TRUE>>[x + 2] = TRUE)
====
```

`BoxLeads.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
tla --allow-deadlock --config BoxLeads.cfg BoxLeads.tla
```

tla-rs exits 255 (1 on `74717cf`):

```text
error: sequence index 2 out of bounds (sequence has 1 elements)
   |
   = note: error occurred while checking liveness property Prop
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config BoxLeads.cfg BoxLeads` reports
"Model checking completed. No error has been found." and exits 0.

### Variants

Each row replaces `Prop`. "Error" is the sequence index error above; all three tla-rs revisions
report it, and the exit status is that of `ddadc76`.

| `Prop` | TLC | tla-rs |
| --- | --- | --- |
| `[]b ~> (<<TRUE>>[x + 2] = TRUE)` | 0 | 255, error |
| `[]b ~> [](<<TRUE>>[x + 2] = TRUE)` | 0 | 255, error |
| `[]b ~> <>(<<TRUE>>[x + 2] = TRUE)` | 0 | 255, error |
| `[]b => <>(<<TRUE>>[x + 2] = TRUE)` | 0 | 255, error |
| `[]b => [](<<TRUE>>[x + 2] = TRUE)` | 0 | 255, error |
| `[](b => <>(<<TRUE>>[x + 2] = TRUE))` | 255, error | 255, error |
| `b ~> (<<TRUE>>[x + 2] = TRUE)` | 255, error | 255, error |
| `<>b ~> (<<TRUE>>[x + 2] = TRUE)` | 255, error | 255, error |
| `[](x >= 0) ~> (<<TRUE>>[x + 2] = TRUE)` | 255, error | 255, error |
| `[](x < 1) ~> (<<TRUE>>[x + 2] = TRUE)` | 255, error | 255, error |
| `(P ~> FALSE) ~> Q`, `P == Head(<<>>) = x`, `Q == x >= 0` | 0 | 255, error |
| `<>P ~> Q`, with the same `P` and `Q` | 0 | 255, error |

TLC's exit 255 is [`tlc-010`](../TLC/tlc-010.md). In the tenth row `x < 1` holds in the initial
state, and the behavior that stutters there satisfies `[](x < 1)`, so TLC evaluates `Q`.

The last two rows, from [`tlx-028`](../tlx/tlx-028.md), show the same for a predicate on the left: `Q` holds in
every state, so TLC never evaluates `P`. They were run on `ae43c25` (fabracht/tla-rs
`ae43c253f1e5db85a0e327b89434fb2a1429ac00`, the head of `main` on 2026-12-22) against the same TLC, FuzzTLA
`f5dff289`; the reproduction still fails there.

## Cause

`AtomTruth::evaluate` in `src/ltl_check.rs` of tla-rs `ddadc76` computes the truth of every
state atom of the property in every state of the graph, through `liveness::truth`, before it
builds the product with the tableau, and returns the first evaluation error. An atom that no
reachable product node needs, such as `Q` when `P` never holds, is evaluated all the same.
[`tla-rs-006`](tla-rs-006.md), `Q` of `FALSE ~> Q`, has the same cause.

## Expected behavior

tla-rs should evaluate `Q` only in states that a product node with `Q` reaches, as TLC does, and
pass the rows that TLC passes.

## Impact

In corpus113-manyan, 11 entries where TLC passed fail in tla-rs on the consequent of such a
property. Nine are `[]var1 ~> Q` with `var1` `FALSE` in every reachable state, which TLC
confirms with `~var1` as an invariant, such as `71234012`,
`[]var1 ~> (CHOOSE bound13 \in {(IsFiniteSet({ [field1 |-> TRUE], [field1 |-> FALSE] }))}: var1)`,
where the `CHOOSE` has no witness, and `4efed032`, a sequence index out of bounds. The other two
have a constant antecedent: `628759bb`, `[]([field7 |-> FALSE]["field7"]) ~> <<TRUE, FALSE>>[step]`,
and `f364ab07`, `[]FALSE ~> (IF step >= 1 THEN <<TRUE, FALSE>> ELSE <<TRUE, FALSE>>)[step]`.
[`manyan-017`](../manyan/manyan-017.md) was the same defect in Manyan.
