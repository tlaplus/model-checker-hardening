---
state: closed
labels: [irontla]
---

# IronTLA compares values that TLC cannot compare

## Summary

TLC stops with an error when it has to compare values of different kinds: an integer with a
string or a record, a Boolean with a record, `Nat` with a finite set. Building the set
`{1, "a"}` makes TLC compare its elements, and it exits 75 with "Attempted to compare string "a"
with non-string". IronTLA builds the set and passes. It passes the same way on sets that mix a
record with an integer or a Boolean, on `1 # [A |-> x]`, on `Nat # {1}` and on
`{1} \in {Nat, {1}}`, and it evaluates `1 \in {"a"}` to `FALSE`, reporting a violation of the
invariant, exit 12. Every other generic checker reports TLC's error on `{1, "a"}` except tla-rs
([`tla-rs-020`](../tla-rs/tla-rs-020.md)).

IronTLA `v0.17.1` reported `Nat` and `Int` used as values as undefined identifiers
([`irontla-008`](irontla-008.md)); the head of `main` evaluates them, and compares them as it
compares other values.

Observed with IronTLA `0f5c53f` (miolini/irontla `0f5c53fcce70cc42bc23f6c4ba0e1013b5ecd348`, after
`v1.0.8`, the head of `main` on 2026-12-21), the static x86-64 build of `make irontla-build`, and
with `v0.17.1` (`5b91dac`), the version the regression tests record. No miolini/irontla issue
covers it on 2026-12-21. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `cdcbc467`.

Partly fixed in [`v1.0.11`](https://github.com/miolini/irontla/releases/tag/v1.0.11) (`7895464e`),
checked against TLC `7c00e6c` on 2026-12-22. The variants above agree with TLC, but `1 \in UNION
{Int, {1}}` still passes, where TLC exits 75.

## Reproduction

`Incomparable.tla`:

```tla
---- MODULE Incomparable ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == {1, "a"} # {}
====
```

`Incomparable.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config Incomparable.cfg Incomparable.tla
```

IronTLA exits 0:

```text
IronTLA 1.0.8 (TLC2 Version 2.19 compatible)
Computing initial states...
Finished computing initial states: 1 distinct state generated.
Model checking completed. No error has been found.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config Incomparable.cfg Incomparable`
exits 75:

```text
Computing initial states...
Error: Attempted to compare string "a" with non-string:
1
While working on the initial state:
x = 0

Error: TLC was unable to fingerprint.
```

### Variants

Each row replaces `Inv`. IronTLA's result is that of `0f5c53f`.

| `Inv` | TLC | IronTLA |
| --- | --- | --- |
| `{1, "a"} # {}` | 75 | 0 |
| `{TRUE, 1} # {}` | 75 | 0 |
| `{[A \|-> x], 1} # {}` | 75 | 0 |
| `{TRUE, [B \|-> x]} # {}` | 75 | 0 |
| `{<<1>>, [A \|-> 1]} # {}` | 75 | 0 |
| `Cardinality({1, "a"}) = 2`, with `FiniteSets` | 75 | 0 |
| `1 # [A \|-> x]` | 75 | 0 |
| `1 \in {"a"}` | 75 | 12, the invariant is violated |
| `Nat # {1}` | 75 | 0 |
| `{1} \in {Nat, {1}}` | 75 | 0 |
| `[e \in {Nat, {1}} \|-> x = 0][{1}]` | 75 | 0 |

### Left on v1.0.11

These variants still differ on `7895464e`; both columns give the exit status.

| Definitions | TLC | IronTLA |
| --- | --- | --- |
| `Inv == 1 \in UNION {Int, {1}}` | 75 | 0 |

## Expected behavior

IronTLA should report the comparison error and exit 75, as TLC does.

## Impact

Found by running the regression tests of `manyan-032` to `manyan-034` on IronTLA, in the second
pass of the [cross-check](../../docs/reports/cross-check-generic-checkers.md#5-second-pass-manyan-030-to-manyan-036):
`manyan-032-v9`, `manyan-033-v11` and `manyan-034-v4`, each of which makes TLC compare values of
different kinds. Row v4 of `irontla-008`, `{n \in Nat : n < 0} = {}`, on which TLC exits 75, also
passes in IronTLA's head.

## Resolution

IronTLA fixed this in
[`0716ce1e`](https://github.com/miolini/irontla/commit/0716ce1ec873aeba45a3f3e9fe0b286ecebd6146),
released as `v1.1.1`. `v1.1.0` still fails tests of this finding and `v1.1.1` passes them.
`checkers/irontla` pins `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`).

Rechecked on 2026-12-23 with `v1.1.1`, the static x86-64 build of `make irontla-build` run on
aarch64 Linux, against TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`,
tla2tools 2026-12-16): the reproduction and every variant row give TLC's exit status. So do 15
further comparisons, such as `{<<1>>, 1}`, `STRING # {"a"}` and `"a" \notin {1}`. IronTLA now also
makes comparisons that TLC never needs, [`irontla-044`](irontla-044.md). FuzzTLA `53997db1`.
