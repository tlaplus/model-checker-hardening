---
state: open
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
