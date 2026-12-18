---
state: open
labels: [tla-rs]
---

# tla-rs builds `SUBSET S` in an action's `\E` bound as a whole set and refuses more than 20 elements

## Summary

For `\E s \in SUBSET S : P` in a next-state action, TLC enumerates the subsets of `S` one at a
time and checks each successor as it is generated, so it reports an invariant violated by the first
successor after it has seen one subset. tla-rs builds the power set first and refuses it for more
than 20 elements, with "SUBSET of set with 27 elements is too large (max 20)", exit 75,
where TLC reports the violation, exit 12, or passes.

This is the shape of [`ttla-017`](../ttla/ttla-017.md), and of [`manyan-029`](../manyan/manyan-029.md) and
[`tlx-022`](../tlx/tlx-022.md).

Observed with tla-rs `ddadc76` (fabracht/tla-rs `ddadc76ad31db8bb522819be0ab6a232f83c281a`,
2026-12-17, the head of `main`), built natively on aarch64 Linux by `make tla-rs-build`, with the
arguments of `generic/tla-rs.toml`. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `b5e72e3a`. No fabracht/tla-rs issue covers it on
2026-12-18.

## Reproduction

`SubsetBound.tla`:

```tla
---- MODULE SubsetBound ----
EXTENDS Integers
VARIABLE x
Init == x = TRUE
Next == \E s \in SUBSET (IF x THEN 1..27 ELSE {}) : s = {} /\ x' = FALSE
Inv == x
====
```

`SubsetBound.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
tla --allow-deadlock --config SubsetBound.cfg SubsetBound.tla
```

tla-rs exits 75:

```text
error: SUBSET of set with 27 elements is too large (max 20)
   |
   = note: error occurred while evaluating Next

State when error occurred:
State 0
  x = true
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config SubsetBound.cfg SubsetBound` exits 12:

```text
Error: Invariant Inv is violated.
Error: The behavior up to this point is:
State 1: <Initial predicate>
x = TRUE

State 2: <Next line 5, col 9 to line 5, col 72 of module SubsetBound>
x = FALSE
```

### Variants

Each row replaces `Next`, or `Inv` where stated; the reproduction is the first.

| `Next`, or `Inv` where stated | TLC | tla-rs |
| --- | --- | --- |
| `Next == \E s \in SUBSET (IF x THEN 1..27 ELSE {}) : s = {} /\ x' = FALSE` | 12 | 75 |
| `Next == \E s \in SUBSET (IF x THEN 1..21 ELSE {}) : s = {} /\ x' = FALSE` | 12 | 75 |
| `Next == \E s \in SUBSET (IF x THEN 1..20 ELSE {}) : s = {} /\ x' = FALSE` | 12 | 12 |
| `Inv == TRUE` | 0 | 75 |
| `Next == \E s \in SUBSET (IF x THEN 1..27 ELSE {}) : x' = FALSE` | 12 | 75 |
| `Next == x' = FALSE /\ \E s \in SUBSET (IF x THEN 1..27 ELSE {}) : s = {}` | 12 | 75 |

## Expected behavior

tla-rs should enumerate the subsets of an `\E` bound one at a time, as TLC does.

## Impact

Found by running the reproductions of the other generic checkers' findings on tla-rs ([cross-check
report](../../docs/reports/cross-check-generic-checkers.md)).
