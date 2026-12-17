---
state: open
labels: [tla-rs]
---

# tla-rs skips the later bounds of a quantifier or set map when an earlier bound is empty

## Summary

TLC evaluates every bound of `\A x \in S, y \in T : P`, `\E x \in S, y \in T : P` and
`{e : x \in S, y \in T}` before it enumerates them, so an error in `T` stops TLC even when `S`
is empty. tla-rs evaluates them as the nested forms `\A x \in S : \A y \in T : P` and
`UNION {{e : y \in T} : x \in S}`, which evaluate `T` once per element of `S`. When `S` is empty,
tla-rs never evaluates `T` and passes, where TLC stops with an evaluation error, exit 75.

The nested forms are the definitions of these expressions in TLA+, and for a defined `T` both
tools agree. The difference is the evaluation order of an undefined `T`, which tla-rs, as a
checker that follows TLC, should share.

Observed with tla-rs `74717cf` (fabracht/tla-rs `74717cf6fdcd69e668714b6643a955a58cc54eac`,
2026-12-11, version 0.24.13) in corpus112-tla-rs. It reproduces on `cf09881` (fabracht/tla-rs
`cf09881e79ba2df871f4263b78f3b4c713acb858`, 2026-12-16, the head of `main`); both were built with
cargo 1.99.1 by `make tla-rs-build` on aarch64 Linux. The reference is TLC `7c00e6c`
(tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `67286969`. No issue of
fabracht/tla-rs covers it on 2026-12-17.

## Reproduction

`EmptyBound.tla`:

```tla
---- MODULE EmptyBound ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == { a + b : a \in {}, b \in <<1, 2>>[x + 3] } = {}
====
```

`EmptyBound.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
tla --allow-deadlock --config EmptyBound.cfg EmptyBound.tla
```

tla-rs reports "Model checking complete. No errors found." with 3 reachable states, and exits 0.

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config EmptyBound.cfg EmptyBound` exits
75:

```text
Error: Attempted to access index 3 of tuple
<<1, 2>>
which is out of bounds.
```

### Variants

Each row replaces `Inv`. Both tla-rs revisions give the same result; the exit status is that of
`cf09881`.

| `Inv` | TLC | tla-rs |
| --- | --- | --- |
| `{ a + b : a \in {}, b \in <<1, 2>>[x + 3] } = {}` | 75 | 0 |
| `{ a + b : a \in {}, b \in (CASE x > 5 -> {1}) } = {}` | 75, CASE with no conditions true | 0 |
| `\A a \in {}, b \in <<1, 2>>[x + 3] : FALSE` | 75 | 0 |
| `~\E a \in {}, b \in <<1, 2>>[x + 3] : TRUE` | 75 | 0 |
| `{ a + b : b \in <<1, 2>>[x + 3], a \in {} } = {}` | 75 | 75, sequence index 3 out of bounds |
| `[a \in {}, b \in <<1, 2>>[x + 3] \|-> 0] = <<>>` | 75 | 75, sequence index 3 out of bounds |
| `\A a \in {} : \A b \in <<1, 2>>[x + 3] : FALSE` | 0 | 0 |

The function constructor builds its domain `S \X T` and agrees. The last row writes the nesting
explicitly, and there TLC does not evaluate `T` either.

## Cause

The parser of tla-rs `cf09881` rewrites the bounds: `build_set_map` in `src/parser/primary.rs`
turns `{e : x \in S, y \in T}` into `UNION {{e : y \in T} : x \in S}`, and the bounded
quantifiers with several bounds become nested `Expr::Forall` and `Expr::Exists` of one bound
each. Evaluation then reaches `T` only inside the iteration over `S`.

## Expected behavior

tla-rs should evaluate every bound of a quantifier or set map with several bounds before it
iterates, as TLC does, and report an error in a later bound when an earlier one is empty.

## Impact

In corpus112-tla-rs, 3 entries where TLC failed pass in tla-rs, all in an existential parameter
of `Next` whose domain is a set map with an empty first bound and a `CASE` without a true arm in
the second: `95762ab7`,
`{ ({ {{TRUE}}, {{FALSE}} }): mapped5 \in {}, mapped6 \in (CASE FALSE -> { TRUE, FALSE }), mapped7 \in ... }`,
`bb8e42dc` and `6bd7b77e`. TLC reports the `CASE` as "TLC threw an unexpected exception" and
exits 75; the triager matched them to
[`case-without-matching-arm`](../../conformance/case-without-matching-arm.md).
