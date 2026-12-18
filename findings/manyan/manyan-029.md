---
state: closed
labels: [manyan]
---

# Manyan builds `SUBSET S` in an action's `\E` bound as a whole set and refuses more than 24 elements, where TLC enumerates it lazily

## Summary

For `\E s \in SUBSET S : P` in a next-state action, TLC enumerates the subsets of `S` one at a
time and checks each successor as it is generated, so it reports an invariant violated by the
first successor after it has seen one subset, even for `S` of 40 elements. Manyan builds the whole
power set before it enumerates it. For `S` of more than 24 elements it stops at once with
"Attempted to enumerate SUBSET of a set with too many elements.", and from 31 elements with
"Overflow when computing the number of elements in: SUBSET (1..31)", both with exit 75, where
TLC reports the violation, exit 12, or passes. Unlike ttla, Manyan fails also when `P` does not
mention `s`, and when the bound follows the assignment.

ttla has the same defect for `S` of more than 26 elements ([`ttla-017`](../ttla/ttla-017.md)). A set of functions `[S ->
T]` is built as a whole in both tools, and both fail on one with 2^27 elements.

Observed with Manyan `v0.27.0` (soasme/manyan `faa057ba01223cb2b23511bc136f6e598b12036e`,
2026-12-14), the version that corpus114-manyan runs, rerun on aarch64 builds of `make
manyan-build`. It reproduces on soasme/manyan `5d72daf440032b6fea2c8f77c6d95f052051da62`
(version 0.30.0, the head of `main` on 2026-12-18), whose `enumerate_lazy` builds the power set
with `if (base->n > 24) fail(...)` (`manyan.c:2278`); only a filter over `SUBSET S` streams the
subsets, through `each_subset`. No soasme/manyan issue covers it on 2026-12-18. The reference is
TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools
2026-12-16) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`b5e72e3a`.

Fixed in [Manyan v0.30.1](https://github.com/soasme/manyan/releases/tag/v0.30.1), by
`215efa4`.

## Reproduction

`SubsetBound.tla`, the reproduction of
[`ttla-017`](../ttla/ttla-017.md):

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
manyan -workers 1 -deadlock -config SubsetBound.cfg SubsetBound.tla
```

Manyan exits 75:

```text
Error: TLC threw an unexpected exception.
...
: Attempted to enumerate SUBSET of a set with too many elements.
Error: The behavior up to this point is:
State 1: <Initial predicate>
x = TRUE
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config SubsetBound.cfg SubsetBound` exits
12:

```text
Error: Invariant Inv is violated.
Error: The behavior up to this point is:
State 1: <Initial predicate>
x = TRUE
State 2: <Next line 5, col 9 to line 5, col 72 of module SubsetBound>
x = FALSE
```

### Variants

Each row replaces `Next`, or `Inv` where stated. "Too many" is Manyan's message above, exit 75;
the result is the same on `v0.27.0` and `5d72daf`.

| Change | TLC | Manyan |
| --- | --- | --- |
| none | 12 | too many |
| `Inv == TRUE` | 0 | too many |
| `1..24` instead of `1..27`, `Next == x' = FALSE /\ \E s \in SUBSET (...) : s = {}` | 12 | 12 |
| `1..25` instead of `1..27`, the same `Next` | 12 | too many |
| `1..40` instead of `1..27`, the same `Next` | 12 | 75, "Overflow when computing the number of elements" |
| `Next == \E s \in SUBSET (IF x THEN 1..27 ELSE {}) : x' = FALSE` | 12 | too many |
| `Next == x' = FALSE /\ \E s \in SUBSET (IF x THEN 1..27 ELSE {}) : s = {}` | 12 | too many |
| `Next == \E s \in [(IF x THEN 1..27 ELSE {}) -> BOOLEAN] : x' = FALSE` | 75, "too many elements" | 75, "too many elements" |

## Expected behavior

Manyan should enumerate the subsets of an `\E` bound one at a time, as it already does for a
filter over `SUBSET S`, and check each successor as TLC does.

## Impact

No entry of corpus114-manyan at 374,550 entries has this shape; it was found by running the
reproductions of the other checkers' findings on Manyan. corpus109-ttla had one such deviation
for ttla, `9025807d`, whose action is `\E actionParam4 \in SUBSET ([D -> {1, 2, 3}]) : ...`,
a power set of 27 functions.

The finished campaign, 1,001,101 entries, has no entry with this shape either.

## Resolution

Manyan fixed this in
[`215efa4`](https://github.com/soasme/manyan/commit/215efa4bdc25f460a9346f3df70220c3ab1ea5d6), "\E
over a large SUBSET: each subset in turn, as TLC enumerates it" (2026-12-19), first released in
[v0.30.1](https://github.com/soasme/manyan/releases/tag/v0.30.1): Manyan now enumerates the subsets
of `SUBSET S` one at a time, in TLC's order. The `v0.30.1` changelog names this finding.

Rechecked on 2026-12-19 by building every code commit between soasme/manyan `5d72daf` and `2b31769`
(`v0.30.1`): the reproduction gives TLC's exit status from `215efa4` on and Manyan's earlier result
on its parent, and soasme/manyan `29cd986` gives TLC's exit status on the variant rows rerun.
