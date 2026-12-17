---
state: open
labels: [tla-rs]
---

# tla-rs evaluates the body of a function constructor where TLC defers it, and defers it where TLC evaluates it

## Summary

TLC keeps a function constructor `[i \in S |-> e]` unevaluated while it is an element of a tuple
and only the tuple, the other elements or the constructor's domain are needed. It evaluates `e`
when the constructor is the direct operand of `DOMAIN`, or the body of a `LET` definition whose
`DOMAIN` is taken. tla-rs does the opposite in both places: it evaluates `e` when the tuple is
built, and computes `DOMAIN [i \in S |-> e]` from `S` alone. An undefined `e` then stops one tool
and not the other. Under `WF_v(A)`, tla-rs also reports that `v` depends on a variable that `A`
leaves unassigned, where TLC never evaluates that part of `v`.

The value of an undefined `e` is not specified, and each result follows from the tool's
evaluation order. tla-rs, as a checker that follows TLC, should share TLC's order, as for
[`everystate-007`](../everystate/everystate-007.md) and
[lazy-function-constructor](../../conformance/lazy-function-constructor.md).

Observed with tla-rs `74717cf` (fabracht/tla-rs `74717cf6fdcd69e668714b6643a955a58cc54eac`,
2026-12-11, version 0.24.13) in corpus112-tla-rs. It reproduces on `cf09881` (fabracht/tla-rs
`cf09881e79ba2df871f4263b78f3b4c713acb858`, 2026-12-16, the head of `main`); both were built with
cargo 1.99.1 by `make tla-rs-build` on aarch64 Linux. The reference is TLC `7c00e6c`
(tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `67286969`. No issue of
fabracht/tla-rs covers it on 2026-12-17.

## Reproduction

`LazyFcn.tla`:

```tla
---- MODULE LazyFcn ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == <<1, [i \in {1} |-> <<>>[x]]>>[1] = 1
====
```

`LazyFcn.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
tla --allow-deadlock --config LazyFcn.cfg LazyFcn.tla
```

tla-rs exits 75 (1 on `74717cf`):

```text
error: sequence index 0 out of bounds (sequence has 0 elements)
   |
   = note: error occurred while evaluating invariant
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config LazyFcn.cfg LazyFcn` reports "Model
checking completed. No error has been found." with 3 distinct states, and exits 0.

### Variants

Each row replaces `Inv`, or, in the last row, `Spec` and `Prop` of a module with a second
variable `b`. Both tla-rs revisions give the same result; the exit status is that of `cf09881`.

| Formula | TLC | tla-rs |
| --- | --- | --- |
| `Inv == <<1, [i \in {1} \|-> <<>>[x]]>>[1] = 1` | 0 | 75, sequence index 0 out of bounds |
| `Inv == DOMAIN <<1, [i \in {1} \|-> <<>>[x]]>>[2] = {1}` | 0 | 75, sequence index 0 out of bounds |
| `Inv == DOMAIN [i \in {1} \|-> <<>>[x]] = {1}` | 75 | 0 |
| `Inv == LET f == [i \in {1} \|-> <<>>[x]] IN DOMAIN f = {1}` | 75 | 0 |
| `Inv == <<1, [i \in {1} \|-> <<>>[x]]>>[2][1] = 1` | 75 | 75, sequence index 0 out of bounds |
| `Inv == Len(<<1, [i \in {1} \|-> <<>>[x]]>>) = 2` | 75 | 75, sequence index 0 out of bounds |
| `Spec == ... /\ WF_(<<1, [i \in {1} \|-> x]>>[1])(b)`, `Prop == <>(x = 2)` | 13, `Prop` violated | 255, `ENABLED <<A>>_v` leaves `x`, `b` unassigned |

In the last row, `Init == x = 0 /\ b = FALSE`, `Next == x < 2 /\ x' = x + 1 /\ b' = TRUE` and
`Spec == Init /\ [][Next]_<<x, b>> /\ WF_(<<1, [i \in {1} |-> x]>>[1])(b)`. TLC evaluates the
subscript on the successors of `b` without evaluating `x'` in the deferred constructor and finds
the violation; tla-rs evaluates the constructor and stops.

## Expected behavior

tla-rs should defer and evaluate the body of a function constructor where TLC does.

## Impact

In corpus112-tla-rs, 1 entry where TLC passed fails in tla-rs: `70d6a12a`, with the fairness
`WF_(Head(Head(<< <<<<[i \in {"value1_OF_MODEL"} |-> TRUE]>>, <<[i \in {"value2_OF_MODEL"} |-> FALSE]>>>>, [t \in { TRUE, FALSE } |-> var1] >>[1])))(var1)`
and the property `[]var1 ~> var1`. tla-rs reports "the action of ENABLED <<A>>_v (or of
WF_v(A) / SF_v(A)) leaves var0, var1, step unassigned, but the subscript v depends on it".
