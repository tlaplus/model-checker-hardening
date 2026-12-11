---
state: open
labels: [tla-rs]
---

# tla-rs compares `Int` and `Nat` with finite sets and keeps them in states, where TLC stops

## Summary

TLC cannot compare `Int` or `Nat` with a finite set, and cannot store either in a state. It stops
with "Attempted to check equality of the set {1, 2, 3} with the value: Int", "Attempted to compare
overridden value Nat with non-overridden value", or "TLC has found a state in which the value of a
variable contains Int", and exits 75. tla-rs evaluates such comparisons and keeps such states, so
it passes or finds a counterexample where TLC reports an error.

By default tla-rs reads `Nat` as `0..100` and `Int` as `-100..100`, as its `TLA_SUPPORT.md`
documents. The defect is also in its TLC-compatible mode, `--symbolic-integers` (cfg
`SYMBOLIC_INTEGERS TRUE`), which makes `Nat` and `Int` infinite and rejects their enumeration as
TLC does: it still compares them with finite sets and stores them in states.

Observed with tla-rs `3d9db21` (fabracht/tla-rs `3d9db21cd3fb171e175f7ca89f7e4cacd15c782b`,
2026-12-10, version 0.24.13) in corpus104-tls-rs. It reproduces on `8713e0b` (fabracht/tla-rs
`8713e0bb4c279739202bd38192a4367ed904118c`, 2026-12-10, the head of `main`), with and without
`--symbolic-integers`; both were built with cargo 1.99.1 by `make tla-rs-build` on aarch64 Linux.
The reference is TLC `308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`,
tla2tools 2026-12-11) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved.
FuzzTLA `84debf75`. fabracht/tla-rs#430 covers the enumeration of `Int` in the default mode, not
these comparisons and states.

## Reproduction

`IntValue.tla`:

```tla
---- MODULE IntValue ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == {1, 2, 3} # Int
====
```

`IntValue.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
tla --allow-deadlock --symbolic-integers --config IntValue.cfg IntValue.tla
```

tla-rs reports "Model checking complete. No errors found." with 3 reachable states, and exits 0;
without `--symbolic-integers` it does the same.

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config IntValue.cfg IntValue` exits 75:

```text
Error: Attempted to check equality of the set {1, 2, 3} with the value:
Int
While working on the initial state:
x = 0
```

### Variants

Each row replaces `Inv`, or `Init` and `Inv` in the last row, which adds `VARIABLE s` and
`UNCHANGED s` to `Next`. Both tla-rs revisions give the same result, with and without
`--symbolic-integers`.

| Change | TLC | tla-rs |
| --- | --- | --- |
| `Inv == {1, 2, 3} # Int` | 75, equality of a set with `Int` | 0 |
| `Inv == Nat # {1, 2}` | 75, overridden value `Nat` | 0 |
| `Inv == {1} \in {Nat, {1}}` | 75, overridden value `Nat` | 0 |
| `Init == x = 0 /\ s = Nat`, `Inv == 5 \in s` | 75, a variable contains `Nat` | 0 |

## Expected behavior

With `--symbolic-integers`, the mode documented as matching TLC, tla-rs should report an error
where TLC compares `Int` or `Nat` with a finite set or finds one in a state.
[`warpspec-004`](../warpspec/warpspec-004.md) is the same deviation in WarpSpec.

## Impact

In corpus104-tls-rs, which ran without `--symbolic-integers`, 79 entries failed in TLC and passed
in tla-rs, and 11 crashed TLC and passed tla-rs. Of these, 22 hold `Int` or `Nat` in a state,
such as `1dd0dd19`, `Init == var0 = {Int} /\ step = 0`, and 18 compare `Int` or `Nat` with a
finite set, such as `2fb398cd` and `43d8db7e`. Rerun with `--symbolic-integers`, all 40 still
pass in tla-rs but one, while 19 other entries that enumerate `Int` or `Nat` then fail as in TLC.
