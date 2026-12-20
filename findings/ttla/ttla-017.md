---
state: closed
labels: [ttla]
---

# ttla enumerates `SUBSET S` in an action's `\E` bound as a whole set, where TLC enumerates it lazily

## Summary

For `\E s \in SUBSET S : P` in a next-state action, TLC enumerates the subsets of `S` one at a
time and checks each successor as it is generated, so it reports an invariant violated by the
first successor after it has seen one subset. When `P` tests `s`, ttla builds the whole power set
first. For `S` of more than 26 elements, ttla stops with "Attempted to enumerate SUBSET of a set
with 27 elements; this is too large." and exit 75, after about 15 s and 12 GB of memory, where
TLC reports the violation, exit 12, or passes. When `P` does not mention `s`, ttla reaches TLC's
verdict, slower. TLC builds a set of functions `[S -> T]` as a whole too, so both tools fail on
one with 2^27 elements.

Observed with ttla 0.12.1 (voiys/tiger-tla `21b9ac6f0030e3a14edbbe885f3fce9e6a54294b`,
2026-12-14) in corpus109-ttla, run with `-workers 1 -deadlock`, as the x86-64 binary of the
campaign, and with ttla 0.12.2 (`a8d4568695e5cc1724dac46e5e6aa925f9d0c05e`, 2026-12-16) and
0.13.0 (`e0814a683c617a0d7f7c9d556de31c0dd276b685`, 2026-12-17), as their
aarch64 Linux release binaries. The reference is TLC `308bdb6` (tlaplus/tlaplus
`308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) in the campaign and TLC `7c00e6c`
(`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) for the reproduction, on
OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `f70b4006`.

It reproduces on ttla 0.14.0 (`9185c1454ba6e29b47790460faca85bc01e139a1`, 2026-12-17), the latest
release on 2026-12-18, whose `main` adds only documentation and packaging: every variant row gives
the exit status below. No issue of voiys/tiger-tla covers it on 2026-12-18.

Fixed in [ttla v0.15.0](https://github.com/voiys/tiger-tla/releases/tag/v0.15.0) (`0af9205e`), by
[`8ab1d10b`](https://github.com/voiys/tiger-tla/commit/8ab1d10bf67bd318d47cdd089461cd03f2c00f8c):
`SUBSET S` in an action's `\E` bound is enumerated lazily with LIFO cursor unwinding across
assertion errors, matching TLC `7c00e6c`.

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
ttla -workers 1 -deadlock -config SubsetBound.cfg SubsetBound.tla
```

ttla 0.12.2, 0.13.0 and 0.14.0 exit 75 after about 15 s, with a peak resident set of 12 GB:

```text
Error: Attempted to enumerate SUBSET of a set with 27 elements; this is too large.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config SubsetBound.cfg SubsetBound` exits 12
with "Invariant Inv is violated." and the behavior `x = TRUE`, `x = FALSE`. The bound depends on
`x`, so TLC does not evaluate it before the search.

### Variants

Each row replaces `Next`, or `Inv` where stated. ttla is 0.14.0; 0.12.2 and 0.13.0 give the same
exit status on every row.

| Change | TLC | ttla |
| --- | --- | --- |
| none | 12 | 75, "too large" |
| `Inv == TRUE` | 0, after 10 s | 75, "too large" |
| `1..20` instead of `1..27` | 12 | 12 |
| `Next == \E s \in SUBSET (IF x THEN 1..27 ELSE {}) : x' = FALSE` | 12 | 12, after 15 s with 14 GB |
| `Next == x' = FALSE /\ \E s \in SUBSET (IF x THEN 1..27 ELSE {}) : s = {}` | 12 | 12 |
| `Next == \E s \in [(IF x THEN 1..27 ELSE {}) -> BOOLEAN] : x' = FALSE` | 75, "too many elements" | 75, "too large" |

## Expected behavior

ttla should enumerate `SUBSET S` in an action's `\E` lazily, as TLC does, or check each successor
before it builds the next subset, so that it reports what TLC reports.

## Impact

In corpus109-ttla, 1 of the 401 aggregator deviations, unchanged in ttla 0.14.0: `9025807d`,
whose action is `\E actionParam4 \in SUBSET ([D -> {1, 2, 3}]) : ...` with `D` an `IF` over a
fold of the state that equals `{1, 2, 3}`, a set of 27 functions. TLC reports the invariant
violated by the first successor; ttla stops with "too large".
