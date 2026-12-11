---
state: closed
labels: [ttla]
---

# ttla fails on `IsFiniteSet` of an infinite set, which TLC evaluates to `FALSE`

## Summary

TLC's implementation of `IsFiniteSet` returns `FALSE` for the infinite sets it represents
symbolically, such as `Nat`, `Int`, `STRING`, `Seq(S)` and `SUBSET Nat`. ttla tries to count
their elements and stops with "Attempted to compute the number of elements in the overridden
value Nat." and exit 75. As a constant property, `IsFiniteSet(Int)` makes TLC exit 151 with "The
property of Prop is equal to FALSE"; ttla exits 75 with "Evaluating a property failed.".
`IsFiniteSet` of a finite set agrees.

Observed with ttla `a4fd43b` (voiys/tiger-tla `a4fd43b011305afabdc19df20d3a16766910273b`,
v0.10.1, 2026-12-10) in corpus105-ttla, run with `-workers 1 -deadlock`, as the x86-64 binary of
the campaign and as the aarch64 build of `make ttla-build`. The head of `main`, `402143f`
(2026-12-10), changes only documentation, benchmarks, packaging and the agent skill text. The
reference is TLC `308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`,
tla2tools 2026-12-11) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved.
FuzzTLA `af44a4bc`. No issue of voiys/tiger-tla covers it on 2026-12-11.

Fixed in ttla by `9970937`, released in `v0.11.0`, which gives TLC's exit status on the
reproduction, every variant row and the constant property `IsFiniteSet(Int)`.

## Reproduction

`InfiniteFinite.tla`:

```tla
---- MODULE InfiniteFinite ----
EXTENDS Integers, FiniteSets
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Inv == ~IsFiniteSet(Nat)
====
```

`InfiniteFinite.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
ttla -workers 1 -deadlock -config InfiniteFinite.cfg InfiniteFinite.tla
```

ttla exits 75:

```text
Error: Evaluating invariant Inv failed.
Attempted to compute the number of elements in the overridden value Nat.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config InfiniteFinite.cfg
InfiniteFinite` exits 0.

### Variants

Each row is the body of `Inv ==` in the module above, with `Sequences` added to `EXTENDS`.

| `Inv` | TLC | ttla |
| --- | --- | --- |
| `~IsFiniteSet(Nat)` | 0 | 75 |
| `~IsFiniteSet(Int)` | 0 | 75 |
| `~IsFiniteSet(STRING)` | 0 | 75 |
| `~IsFiniteSet(Seq({1}))` | 0 | 75 |
| `~IsFiniteSet(SUBSET Nat)` | 0 | 75 |
| `IsFiniteSet(Nat) => FALSE` | 0 | 75 |
| `IsFiniteSet(1..3)` | 0 | 0 |

## Expected behavior

ttla should evaluate `IsFiniteSet` of `Nat`, `Int`, `STRING`, `Seq(S)` and their power sets to
`FALSE`, as TLC does.

## Impact

In corpus105-ttla, 2 of the 437 aggregator deviations: `7b50f938`, whose invariant is
`IsFiniteSet(Nat) => (...)`, where TLC passes, and `6bff5042`, where TLC reports a liveness
violation. In 2 more, `IsFiniteSet(Int)` makes TLC reject a constant formula with exit 151, and
ttla reports a violation or passes: `c3e4c31a` has `Prop == IsFiniteSet(Int)`. The generator rarely
writes it; a hand-written specification may use `IsFiniteSet` in an assumption or type
invariant over a parameter set that a model sets to `Nat`.

## Resolution

ttla fixed this in
[`9970937`](https://github.com/voiys/tiger-tla/commit/99709379872860ddf7cacf0ee87f2f0f75638a28),
"fix(conformance): close all 7 FuzzTLA leaderboard misses and sibling bugs" (`6e23ca84` on the
author's branch in [PR #515](https://github.com/tlaplus/model-checker-hardening/pull/515)),
released in `v0.11.0`, which separates `IsFiniteSet` from `Cardinality` on infinite sets while
keeping `Cardinality(Nat)` an error. Its parent `1844d2b0` still exits 75 on the reproduction,
the five other infinite-set rows and `Prop == IsFiniteSet(Int)`, and `9970937` gives TLC's
exit status. Both were built with `make ttla-build` (`zig build -Doptimize=ReleaseSafe`, Zig
0.16.0) on aarch64 Linux.

Rechecked on 2026-12-11 with ttla `v0.11.0` (voiys/tiger-tla
`26669a81f0df46769bec3d304581ce70db44f7a8`), which
[PR #515](https://github.com/tlaplus/model-checker-hardening/pull/515) pins, against TLC
`308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on
OpenJDK 25.0.5.1, with `-workers 1 -deadlock`: the reproduction and every variant row exit 0,
as TLC does, and `Prop == IsFiniteSet(Int)` exits 151 with "The property of Prop is equal to
FALSE", as TLC does. In corpus105-ttla, `7b50f938`, `6bff5042` and `c3e4c31a` now give TLC's
exit status (0, 13 and 151). FuzzTLA `b255991e`.
