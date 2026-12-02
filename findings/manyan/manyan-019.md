---
state: closed
labels: [manyan]
---

# Manyan exits 255 for a standard-module error in a function value of the next state where TLC exits 75

## Summary

When the next-state relation assigns a function whose body fails in a standard-module
operator, such as `x' = [r \in {1} |-> Head(<<>>)]`, both tools report the error while they
fingerprint the new state. TLC exits 75; Manyan prints the same diagnostic and exits 255. Exit
status 255 marks a crash in TLC's conventions, so the error looks like a Manyan crash.

Applied directly, `x' = Head(<<>>)`, the error exits 255 in both tools: it is the
standard-module error of [`tlc-002`](../TLC/tlc-002.md). Errors that are not standard-module
errors, such as `CHOOSE` without a witness, exit 75 in both tools in either position. The
function-constructor case of [`manyan-005`](manyan-005.md) is fixed.

Observed with Manyan `v0.19.1` (soasme/manyan `5a9b46a24045f397216034a3a4fb24a0e73a46d0`,
2026-11-29), built with GCC 13.3.0 by `make manyan-build` on aarch64 Linux; corpus94-manyan
ran an x86-64 build of the same revision. It reproduces on soasme/manyan
`8b29a2a8feb9608f38a816d3bc81a8c88e48c3b7` (after `v0.20.2`, 2026-12-01). The reference is
TLC `40a7882` (tlaplus/tlaplus `40a7882d69f4d99c29b431d53345417a17812625`, tla2tools
2026-11-28) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`eac7b85c`.

Fixed in [Manyan v0.20.3](https://github.com/soasme/manyan/releases/tag/v0.20.3), by
`f62184c`.

## Reproduction

`NextLazy.tla`:

```tla
---- MODULE NextLazy ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x' = [r \in {1} |-> Head(<<>>)]
Spec == Init /\ [][Next]_x
====
```

`NextLazy.cfg`:

```text
SPECIFICATION Spec
```

```sh
manyan -workers 1 -deadlock -config NextLazy.cfg NextLazy.tla
```

Manyan exits 255, and
`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config NextLazy.cfg NextLazy` exits
75. Both print:

```text
Error: Attempted to apply Head to the empty sequence.
Error: The behavior up to this point is:
State 1: <Initial predicate>
x = 0

Error: TLC was unable to fingerprint.
Fingerprint Stack Trace:
0. Line 5, column 9 to line 5, column 39 in NextLazy
1. Line 5, column 14 to line 5, column 39 in NextLazy
2. Line 5, column 29 to line 5, column 38 in NextLazy

Reason:
Attempted to apply Head to the empty sequence.
```

### Variants

Each row is the body of `Next ==` in the module above, unless it says otherwise.

| Expression | TLC | Manyan |
| --- | --- | --- |
| `x' = [r \in {1} \|-> Head(<<>>)]` | 75 | 255 |
| `x' = [r \in {1} \|-> Tail(<<>>)]` | 75 | 255 |
| `x' = [r \in {1} \|-> 1 \div 0]` | 75 | 255 |
| `x' = [r \in {1} \|-> 7^343]` | 75 | 255 |
| `x' = [r \in {1} \|-> CHOOSE v \in {1} : FALSE]` | 75 | 75 |
| `x' = [r \in {1} \|-> CASE x = 7 -> 1]` | 75 | 75 |
| `x' = [r \in {1} \|-> <<1>>[2]]` | 75 | 75 |
| `x' = Head(<<>>)` | 255 | 255 |
| `Init == x = [r \in {1} \|-> Tail(<<>>)]`, `Next == UNCHANGED x` | 75 | 75 |

## Expected behavior

Manyan should exit 75 for this error, as TLC does.

## Impact

In corpus94-manyan, a 250,000-entry pbt campaign, 6 of the 33 entries on which Manyan
crashed and TLC did not are this error, such as `3744e779` (`Tail`), `8d761890` (`Head`) and
`fdfcba42` (an overflow of `7^343`). The function values come from the `Variants` module
operators that the generator uses. The generic stage records these entries as Manyan
crashes, so they look like new Manyan defects.

## Resolution

Manyan fixed this in
[`f62184c`](https://github.com/soasme/manyan/commit/f62184c78dbecb42309ff33686c3a6c1f2c5d845),
"Fix model-checker-hardening issues manyan-015 through manyan-019", released in
[Manyan v0.20.3](https://github.com/soasme/manyan/releases/tag/v0.20.3) (soasme/manyan
`928f503ae8beb2b25ea358d7ba9e70a8fcf62954`, 2026-12-02), which `main` pins. Its parent
`8b29a2a` fails the reproduction and `f62184c` passes it; both were built with `make
manyan-build`.

Rechecked on 2026-12-02 with `v0.20.3` against TLC `40a7882`: the reproduction and every
variant row give TLC's exit status. FuzzTLA `faacb462`.

corpus95-manyan holds 5 entries that still exit 255 on `v0.20.3` where TLC exits 75 with the
same error: 3 with "unable to fingerprint" (`059d5d80`, `dd870b5e`, `e0f99af1`) and 2 that
exit 255 only when the configuration checks a `PROPERTY` (`707bee93`, `888ee826`). None
reduced to a module of the shapes above, all of which `v0.20.3` passes; see
[the corpus95-manyan report](../../docs/reports/corpus95-manyan-pbt.md), §1.2.
