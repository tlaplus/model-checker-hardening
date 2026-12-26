---
state: closed
labels: [irontla]
---

# IronTLA builds `SUBSET S` in an action's `\E` bound as a whole set and refuses it beyond `maxSetSize`

## Summary

For `\E s \in SUBSET S : P` in a next-state action, TLC enumerates the subsets of `S` one at a
time and checks each successor as it is generated, so it reports an invariant violated by the first
successor after it has seen one subset. IronTLA builds the power set first and refuses it with
"Attempted to enumerate a set of size exceeding maxSetSize", exit 75,
where TLC reports the violation, exit 12, or passes.

This is the shape of [`ttla-017`](../ttla/ttla-017.md), and of [`manyan-029`](../manyan/manyan-029.md) and
[`tlx-022`](../tlx/tlx-022.md).

Observed with IronTLA 1.0.6 (miolini/irontla `84fb49aaed28d91351c79fed0c5fe3c4c016cb4a`, 2026-12-18,
the head of `main`), run with `--no-aot --no-gpu` as the static x86-64 build of `make
irontla-build`; the pinned v0.17.1 (`5b91dac`) gives the same exit status on the reproduction. The
reference is TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools
2026-12-16) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`b5e72e3a`. No miolini/irontla issue covers it on 2026-12-18.

Partly fixed in [`v1.0.11`](https://github.com/miolini/irontla/releases/tag/v1.0.11) (`7895464e`),
checked against TLC `7c00e6c` on 2026-12-22. `SUBSET S` is enumerated lazily if it is the only
bound of `\E`. With a second bound, as in `\E T \in SUBSET (1..20), q \in {1} : P`, IronTLA still
refuses it, exit 75. With `Inv == TRUE` it enumerates `SUBSET (1..27)` and runs out of the 8 GB of
the regression test, where TLC passes.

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
irontla --no-aot --no-gpu -workers 1 -deadlock -config SubsetBound.cfg SubsetBound.tla
```

IronTLA exits 75:

```text
Error: Attempted to enumerate a set of size exceeding maxSetSize
Error: Failed to evaluate next states.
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

| `Next`, or `Inv` where stated | TLC | IronTLA |
| --- | --- | --- |
| `Next == \E s \in SUBSET (IF x THEN 1..27 ELSE {}) : s = {} /\ x' = FALSE` | 12 | 75 |
| `Next == \E s \in SUBSET (IF x THEN 1..20 ELSE {}) : s = {} /\ x' = FALSE` | 12 | 75 |
| `Next == \E s \in SUBSET (IF x THEN 1..19 ELSE {}) : s = {} /\ x' = FALSE` | 12 | 12 |
| `Inv == TRUE` | 0 | 75 |
| `Next == \E s \in SUBSET (IF x THEN 1..27 ELSE {}) : x' = FALSE` | 12 | 75 |
| `Next == x' = FALSE /\ \E s \in SUBSET (IF x THEN 1..27 ELSE {}) : s = {}` | 12 | 75 |

IronTLA's limit is `maxSetSize`, by default TLC's 1,000,000, which the 2^20 subsets of 20 elements
exceed. TLC applies it to the sets it builds, not to an `\E` bound it enumerates.

### Left on v1.0.11

These variants still differ on `7895464e`; both columns give the exit status.

| Definitions | TLC | IronTLA |
| --- | --- | --- |
| `Next == \E s \in SUBSET (IF x THEN 1..20 ELSE {}), q \in {1} : s = {} /\ x' = FALSE` | 12 | 75 |
| `Next == \E q \in {1}, s \in SUBSET (IF x THEN 1..20 ELSE {}) : s = {} /\ x' = FALSE` | 12 | 75 |

### Rows at `v1.1.1`

Checked on 2026-12-23 with `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`),
the static x86-64 build of `make irontla-build` run on aarch64 Linux, against TLC `7c00e6c`;
FuzzTLA `53997db1`. `v1.1.0` gives TLC's result on the rows above. In an invariant, IronTLA still
refuses the set, with "Cannot enumerate infinite set":

| Definitions | TLC | IronTLA `v1.0.11` | IronTLA `v1.1.1` |
| --- | --- | --- | --- |
| `Next == x' = 0`, `Inv == \E s \in SUBSET (1..24) : s = {}` | 0 | 75 | 75 |

The rows are the regression tests `irontla-020-v9`. They use `EXTENDS Integers, Sequences,
FiniteSets`, and `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` and `Spec == Init /\ [][Next]_x`
where a row does not define them.

## Expected behavior

IronTLA should enumerate the subsets of an `\E` bound one at a time, as TLC does, whose `maxSetSize`
applies to sets it must build.

## Impact

Found by running the reproductions of the other generic checkers' findings on IronTLA ([cross-check
report](../../docs/reports/cross-check-generic-checkers.md)).

## Resolution

IronTLA fixed this in
[`d40b1de8`](https://github.com/miolini/irontla/commit/d40b1de87aa0e52a0635c88d6cf5744df8da72de),
released as `v1.1.3`. `v1.1.2` still fails tests of this finding and `v1.1.3` passes them.
`checkers/irontla` pins `v1.3.1` (miolini/irontla `53fe8412fc72f93b763bebebd84693fbb347cb7e`).

Rechecked on 2026-12-25 with `v1.3.1`, the static x86-64 build of `make irontla-build` run on
x86_64 Linux, against TLC `cc8aa01` (tlaplus/tlaplus `cc8aa015febd8504d74f19b475da489848af9de9`,
tla2tools 2026-12-24): the reproduction and every variant row give TLC's exit status.
The reproduction, which has no test of its own, was run with `script/regression.py --probe`. FuzzTLA `b7b4710c`.
