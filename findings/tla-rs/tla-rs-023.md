---
state: open
labels: [tla-rs]
---

# tla-rs does not evaluate the remaining parts of `[a : S]` and `[S -> T]` once a membership test has failed

## Summary

TLC evaluates all parts of a set of records or functions before it tests membership, so an error in
one of them stops it, exit 75. tla-rs compares the fields or the domain first and stops at the
first mismatch: it passes `[a |-> 9, b |-> 1] \notin [a : {1}, b : T]`, a record without the field
`a`, and a function with another domain, without evaluating `T`.

If the part with the error is tested first, tla-rs reports it, and it evaluates the parts of `\X`.
[`irontla-037`](../irontla/irontla-037.md) contains the same cases.

Observed with tla-rs `c225326` (fabracht/tla-rs `c22532661f5ab5025bdbb1b13cb27cf17d772336`, the
head of `main` on 2026-12-21) and `74717cf` (`74717cf6fdcd69e668714b6643a955a58cc54eac`), the
revision the regression tests record, built with `make tla-rs-build` on aarch64 Linux. No
fabracht/tla-rs issue found on 2026-12-22 covers it. The reference is TLC `7c00e6c`
(tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `cfccf7a4`.

## Reproduction

`RecordSetMembership.tla`:

```tla
---- MODULE RecordSetMembership ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == [a |-> 9, b |-> 1] \notin [a : {1}, b : {<<1>>[2]}]
====
```

`RecordSetMembership.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
tla-rs --allow-deadlock --config RecordSetMembership.cfg RecordSetMembership.tla
```

tla-rs exits 0:

```text
State 1: <Initial predicate>
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config RecordSetMembership.cfg
RecordSetMembership` exits 75:

```text
Error: Attempted to access index 2 of tuple
```

### Variants

Each row gives the definitions that differ from the module above. The rows are the regression tests
`tla-rs-023-*`.

| Definitions | TLC | tla-rs `74717cf` | tla-rs `c225326` |
| --- | --- | --- | --- |
| `Inv == [a \|-> 9, b \|-> 1] \notin [a : {1}, b : {<<1>>[2]}]` | 75, error | 0 | 0 |
| `Inv == [c \|-> 9] \notin [a : {<<1>>[2]}]` | 75, error | 0 | 0 |
| `Inv == <<>> \notin [{1} -> {<<1>>[2]}]` | 75, error | 0 | 0 |
| `Inv == <<1, 2>> \notin [{1} -> {<<1>>[2]}]` | 75, error | 0 | 0 |
| `Inv == [a \|-> 9, b \|-> 1] \notin [b : {<<1>>[2]}, a : {1}]` | 75, error | 1 | 75, error |
| `Inv == <<1>> \notin [{1} -> {<<1>>[2]}]` | 75, error | 1 | 75, error |
| `Inv == <<9, 1>> \notin {1} \X {<<1>>[2]}` | 75, error | 1 | 75, error |

## Expected behavior

tla-rs should report the error and exit with an error status.

## Impact

tla-rs passes a model that TLC rejects because of an undefined expression. For defined sets both
agree. The tests of `irontla-037` showed it.
