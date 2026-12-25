---
state: closed
labels: [ttla]
---

# ttla does not evaluate a later bound when an earlier bound is empty

## Summary

TLC evaluates every bound of `\A a \in S, b \in T : P`, `\E a \in S, b \in T : P` and `{e : a \in
S, b \in T}` and prepares it for enumeration before it takes the first element. If `T` is infinite,
it stops with "TLC encountered the non-enumerable quantifier bound", exit 75, even when `S` is
empty. ttla enumerates `T` only for an element of `S`, so it passes if `S` is empty.

On `v0.15.0` and `b0292c2`, ttla does evaluate `T` when its own evaluation fails: an error in the
evaluation, a `T` that is not a set and a filter over `Int` are reported. So is an infinite set as
the first bound. `v0.17.0` also skips evaluation errors in `T`, as the added rows below show.
[`irontla-016`](../irontla/irontla-016.md) and [`tla-rs-009`](../tla-rs/tla-rs-009.md) are related
differences in other checkers.

Observed with ttla `b0292c2` (voiys/tiger-tla `b0292c241a3d16e2aad0083da78f7b712c27a5a7`, after
`v0.16.0`, the head of `main` on 2026-12-21) and `v0.15.0`
(`0af9205e88dd87715ff86aa307853bd237204952`), the version that `checkers/ttla` then pinned, built with
`make ttla-build` on aarch64 Linux. No voiys/tiger-tla issue found on 2026-12-22 covers it. The
reference is TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools
2026-12-16) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`014eea7d`.

Rechecked with ttla `v0.17.0` (voiys/tiger-tla `a88c51798672a8cd686c47cfecefb45d43195422`, the
head of `main` on 2026-12-23), built with `make ttla-build` on aarch64 Linux. It fixes several
non-enumerable-bound rows but extends the defect to evaluation errors that the earlier versions
reported. No voiys/tiger-tla issue found on 2026-12-23 covers the added rows. FuzzTLA
`6c35221ec24cb6b6d1355b8535e6be4e82087d0c`; TLC and Apalache are the versions above.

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

ttla `v0.15.0` and `b0292c2` exit 0 (`v0.17.0` exits 75):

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

### Rows at `v0.17.0`

The head gives TLC's result on rows 1, 2 and 4 to 7 above. Rows 3 and 8 still pass, and row 9,
`\A a \in {}, b \in 5 : TRUE`, now passes too. The following rows are regression tests
`ttla-025-v14` to `ttla-025-v18`; each replaces `Inv`, except the last two, which replace `Next`.

| Definitions | TLC | ttla `v0.15.0` | ttla `v0.17.0` |
| --- | --- | --- | --- |
| `Inv == { a + b : a \in {}, b \in <<1, 2>>[x + 3] } = {}` | 75 | 75 | 0 |
| `Inv == { a + b : a \in {}, b \in (CASE x > 5 -> {1}) } = {}` | 75 | 75 | 0 |
| `Inv == { a + b : a \in UNION {{}}, b \in <<1, 2>>[x + 3] } = {}` | 75 | 75 | 0 |
| `Next == (x < 2 /\ x' = x + 1) \/ (\E a \in {}, b \in <<1>>[2] : x' = a)` | 75 | 75 | 0 |
| `Next == x < 2 /\ ((\E a \in {}, b \in [Int -> {1}] : x' = 5) \/ x' = x + 1)` | 75 | 134 | 0 |

## Expected behavior

ttla should evaluate every later bound and report both an evaluation error and a bound that cannot
be enumerated, whether or not an earlier bound is empty.

## Impact

ttla passes a model that TLC rejects. The defect is visible only while the earlier bound is empty,
so the same formula can fail later in the search. The tests of `irontla-016` that were added for
IronTLA `v1.0.11` showed it.

## Resolution

ttla fixed this in [`c686f9a`](https://github.com/voiys/tiger-tla/commit/c686f9ae1997fd94c9600013b909bb7b8f3e6875),
"fix(eval,liveness,ir): resolve all 8 open fuzztla ttla issues (#686, #715-#718, #720-#722)".
`checkers/ttla` now pins `9071acfd7767e59868e933b07d96bef6188b4393`.

Rechecked on 2026-12-25 with `make ttla-build` (Zig 0.17.1 on aarch64 macOS) via
`script/regression.py` against TLC `7c00e6c` recorded in FuzzTLA `b7b4710c`: the reproduction and
all 18 variant rows (`ttla-025-*`) give TLC's exit status.
