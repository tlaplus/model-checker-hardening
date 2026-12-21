---
state: open
labels: [tla-rs]
---

# tla-rs builds a set of values that TLC cannot compare

## Summary

TLC normalizes a set when it builds it, which compares the elements, so a set of values of
different kinds cannot be built: `{1, "a"}` stops TLC with "Attempted to compare string "a" with
non-string", exit 75. tla-rs builds the set and passes. The same holds for `{TRUE, 1}`, for a set
that mixes a record with an integer or a Boolean or a tuple, for `{1} \cup {"a"}` and for
`Cardinality({1, "a"})`. Comparing two such values directly, as in `1 # [A |-> x]` or
`1 \in {"a"}`, is an error in tla-rs as in TLC since fabracht/tla-rs
[#481](https://github.com/fabracht/tla-rs/issues/481).

[#491](https://github.com/fabracht/tla-rs/issues/491) keeps, on purpose, the comparisons where
TLC's error depends on the order in which it visits the parts of two values. Building `{1, "a"}`
does not depend on that order: every pair of elements is incomparable, and TLC always stops.

Observed with tla-rs `07c9ed2` (fabracht/tla-rs `07c9ed2e76a5f6bd2ab1a191d24473fc423176d7`, the
head of `main` on 2026-12-21), built with `make tla-rs-build` on aarch64 Linux, and with
`74717cf`, the revision the regression tests record. No fabracht/tla-rs issue covers it on
2026-12-21; #481, #491 and #581 are about comparisons, not about building a set. The reference is
TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16)
on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `cdcbc467`.

## Reproduction

`MixedSet.tla`:

```tla
---- MODULE MixedSet ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == {1, "a"} # {}
====
```

`MixedSet.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
tla-rs --allow-deadlock --config MixedSet.cfg MixedSet.tla
```

tla-rs exits 0: "Model checking complete. No errors found."

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config MixedSet.cfg MixedSet` exits 75:

```text
Computing initial states...
Error: Attempted to compare string "a" with non-string:
1
While working on the initial state:
x = 0

Error: TLC was unable to fingerprint.
```

### Variants

Each row replaces `Inv`.

| `Inv` | TLC | tla-rs |
| --- | --- | --- |
| `{1, "a"} # {}` | 75 | 0 |
| `{TRUE, 1} # {}` | 75 | 0 |
| `{[A \|-> x], 1} # {}` | 75 | 0 |
| `{TRUE, [B \|-> x]} # {}` | 75 | 0 |
| `{<<1>>, [A \|-> 1]} # {}` | 75 | 0 |
| `({1} \cup {"a"}) # {}` | 75 | 0 |
| `Cardinality({1, "a"}) = 2`, with `FiniteSets` | 75 | 0 |
| `1 # [A \|-> x]` | 75 | 75 |
| `1 \in {"a"}` | 75 | 75 |

## Expected behavior

tla-rs should report the comparison error and exit 75 when it builds the set, as TLC does.

## Impact

Found by running the regression tests of `manyan-032` on tla-rs, in the second pass of the
[cross-check](../../docs/reports/cross-check-generic-checkers.md#5-second-pass-manyan-030-to-manyan-036):
`manyan-032-v9`, `<>(IF {e \in {[A |-> x], 1} : TRUE} = {} THEN TRUE ELSE TRUE)`, passes in
tla-rs where TLC exits 255.
