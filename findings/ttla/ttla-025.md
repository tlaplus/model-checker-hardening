---
state: open
labels: [ttla]
---

# ttla does not check that a later bound can be enumerated when an earlier bound is empty

## Summary

TLC evaluates every bound of `\A a \in S, b \in T : P`, `\E a \in S, b \in T : P` and `{e : a \in
S, b \in T}` and prepares it for enumeration before it takes the first element. If `T` is infinite,
it stops with "TLC encountered the non-enumerable quantifier bound", exit 75, even when `S` is
empty. ttla enumerates `T` only for an element of `S`, so it passes if `S` is empty.

ttla does evaluate `T`: an error in the evaluation, a `T` that is not a set and a filter over `Int`
are reported. So is an infinite set as the first bound. [`irontla-016`](../irontla/irontla-016.md)
and [`tla-rs-009`](../tla-rs/tla-rs-009.md) are the same difference in other checkers.

Observed with ttla `b0292c2` (voiys/tiger-tla `b0292c241a3d16e2aad0083da78f7b712c27a5a7`, after
`v0.16.0`, the head of `main` on 2026-12-21) and `v0.15.0`
(`0af9205e88dd87715ff86aa307853bd237204952`), the version that `checkers/ttla` pins, built with
`make ttla-build` on aarch64 Linux. No voiys/tiger-tla issue found on 2026-12-22 covers it. The
reference is TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools
2026-12-16) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`014eea7d`.

## Reproduction

`InfiniteLaterBound.tla`:

```tla
---- MODULE InfiniteLaterBound ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == \A a \in {}, b \in Int : TRUE
====
```

`InfiniteLaterBound.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
ttla -workers 1 -deadlock -config InfiniteLaterBound.cfg InfiniteLaterBound.tla
```

ttla exits 0:

```text
Model checking completed. No error has been found.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config InfiniteLaterBound.cfg
InfiniteLaterBound` exits 75:

```text
Error: TLC encountered the non-enumerable quantifier bound
```

### Variants

Each row gives the definitions that differ from the module above. The rows are the regression tests
`ttla-025-*`.

| Definitions | TLC | ttla `0af9205` | ttla `b0292c2` |
| --- | --- | --- | --- |
| `Inv == \A a \in {}, b \in Int : TRUE` | 75, error | 0 | 0 |
| `Inv == ~\E a \in {}, b \in Nat : TRUE` | 75, error | 0 | 0 |
| `Inv == { a + b : a \in {}, b \in Int } = {}` | 75, error | 0 | 0 |
| `Inv == \A a \in {}, b \in SUBSET Int : TRUE` | 75, error | 0 | 0 |
| `Inv == \A a \in {}, b \in {1} \X Int : TRUE` | 75, error | 0 | 0 |
| `Inv == \A a \in {}, b \in Int \cup {1} : TRUE` | 75, error | 0 | 0 |
| `Next == x < 2 /\ (\A a \in {}, b \in Int : TRUE) /\ x' = x + 1` | 75, error | 0 | 0 |
| `Next == x < 2 /\ ((\E a \in {}, b \in Int : x' = b) \/ x' = x + 1)` | 75, error | 0 | 0 |
| `Inv == \A a \in {}, b \in 5 : TRUE` | 75, error | 75, error | 75, error |
| `Inv == \A b \in Int, a \in {} : TRUE` | 75, error | 75, error | 75, error |
| `Inv == \A a \in {1}, b \in Int : TRUE` | 75, error | 75, error | 75, error |
| `Inv == \A a \in {}, b \in {q \in Int : q > 0} : TRUE` | 75, error | 75, error | 75, error |
| `Inv == \A a \in {} : \A b \in Int : TRUE` | 0 | 0 | 0 |

## Expected behavior

ttla should report a bound that cannot be enumerated, whether or not an earlier bound is empty.

## Impact

ttla passes a model that TLC rejects. The defect is visible only while the earlier bound is empty,
so the same formula can fail later in the search. The tests of `irontla-016` that were added for
IronTLA `v1.0.11` showed it.
