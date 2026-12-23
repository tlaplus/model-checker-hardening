---
state: closed
labels: [manyan]
---

# Manyan skips the later bounds of a quantifier or set map when an earlier bound is empty

## Summary

TLC evaluates every bound of `\A x \in S, y \in T : P`, `\E x \in S, y \in T : P` and
`{e : x \in S, y \in T}` before it enumerates them, so an error in `T` stops TLC even when `S`
is empty. In the versions originally tested, Manyan evaluated `T` only for an element of `S`.
When `S` was empty, Manyan passed without evaluating `T`, where TLC stopped with an evaluation
error, exit 75. This affected invariants and action quantifiers.

The nested forms are the definitions of these expressions in TLA+, and for a defined `T` both
tools agree. The difference is the evaluation order of an undefined `T`, which Manyan, as a
checker that follows TLC, should share. This is [`tla-rs-009`](../tla-rs/tla-rs-009.md); the
versions originally tested gave tla-rs's result on every row of that finding.

Observed with Manyan `v0.27.0` (soasme/manyan `faa057ba01223cb2b23511bc136f6e598b12036e`,
2026-12-14), the version that corpus114-manyan runs as an x86-64 build, and rerun on aarch64
builds of `make manyan-build`. It reproduces on soasme/manyan
`5d72daf440032b6fea2c8f77c6d95f052051da62` (version 0.30.0, the head of `main` on 2026-12-18).
corpus89-, corpus94- and corpus95-manyan saw the same difference, on Manyan `v0.19.1` and
earlier, and did not file it. No soasme/manyan issue covers it on 2026-12-18. The reference is
TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools
2026-12-16) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`b5e72e3a`.

Through [Manyan v0.30.1](https://github.com/soasme/manyan/releases/tag/v0.30.1), this difference
was intentional: `\A a \in {}, b \in S : P` is `TRUE` whatever `S` is under Manyan's reference
semantics (`manyan-sem`).

Manyan v0.31.0 (`0d4916a69612`) defaults to TLC compatibility and matches TLC `7c00e6c` on the
reproduction and the other set-map variants (rows 2 and 5). It still exits 0 where TLC exits 75
on the quantified invariant and action variants in rows 3, 4 and 6. With `-strict`, the
reproduction still exits 0 by design. This finding tracks the remaining differences in default
mode. FuzzTLA `dc9eaed8d`; Apalache 0.63.0 (`67b8ec69`) was not run.

Fixed in [Manyan v0.33.1](https://github.com/soasme/manyan/releases/tag/v0.33.1), by
[`30db473f`](https://github.com/soasme/manyan/commit/30db473ff6ec62ba5ee3459834377421670ed2e1) (soasme/manyan#595): an action's `\E` and `\A`, compiled, evaluate every bound's set before binding.
Rechecked on 2026-12-24 with Manyan [v0.35.0](https://github.com/soasme/manyan/releases/tag/v0.35.0)
(`64f3b834`, the linux x86_64 release): every row of the regression tests of this finding gives
TLC's exit status.

## Reproduction

`EmptyBound.tla`, the reproduction of `tla-rs-009`:

```tla
---- MODULE EmptyBound ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == { a + b : a \in {}, b \in <<1, 2>>[x + 3] } = {}
====
```

`EmptyBound.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
manyan -workers 1 -deadlock -config EmptyBound.cfg EmptyBound.tla
```

Manyan exits 0:

```text
Model checking completed. No error has been found.
3 states generated, 3 distinct states found, 0 states left on queue.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config EmptyBound.cfg EmptyBound` exits
75:

```text
Error: Attempted to access index 3 of tuple
<<1, 2>>
which is out of bounds.
While working on the initial state:
x = 0
```

### Variants

Each row replaces `Inv`, or `Next` where stated. "Error" is TLC's evaluation error, exit 75; the
result is the same on `v0.27.0` and `5d72daf`.

| `Inv` | TLC | Manyan |
| --- | --- | --- |
| `{ a + b : a \in {}, b \in <<1, 2>>[x + 3] } = {}` | error | 0 |
| `{ a + b : a \in {}, b \in (CASE x > 5 -> {1}) } = {}` | error, CASE with no conditions true | 0 |
| `\A a \in {}, b \in <<1, 2>>[x + 3] : FALSE` | error | 0 |
| `~\E a \in {}, b \in <<1, 2>>[x + 3] : TRUE` | error | 0 |
| `{ a + b : a \in UNION {{}}, b \in <<1, 2>>[x + 3] } = {}` | error | 0 |
| `Next == (x < 2 /\ x' = x + 1) \/ (\E a \in {}, b \in <<1, 2>>[x + 3] : x' = a + b)`, no `Inv` | error | 0 |
| `{ a + b : b \in <<1, 2>>[x + 3], a \in {} } = {}` | error | error |
| `{ a + b : a \in {1}, b \in <<1, 2>>[x + 3] } = {}` | error | error |
| `[a \in {}, b \in <<1, 2>>[x + 3] \|-> 0] = <<>>` | error | error |
| `\A a \in {} : \A b \in <<1, 2>>[x + 3] : FALSE` | 0 | 0 |

The function constructor builds its domain `S \X T` and agrees. The last row writes the nesting
explicitly, and there TLC does not evaluate `T` either.

## Expected behavior

Manyan should evaluate every bound before it enumerates any, as TLC does, and report the error
of `T`.

## Impact

In corpus114-manyan, 24 of the 71 aggregator deviations at 374,550 entries, a third of them: TLC
failed with an evaluation error in a later bound, and Manyan passed (19) or reported an invariant
violation (5). The empty first bound is `{}` in 23 and `UNION (label :: {})` in `9a7028c8`; the
later bound fails on `CHOOSE` without a witness, a `CASE` without a true arm, a function
application outside the domain or `Head` of `<<>>`. Replacing the empty bound with `{0}` gives
TLC's error in Manyan on all 23 with `{}`. An example is `2315d3c7`, whose initial predicate is
`var0 \in {} \ { mapped21 : mapped21 \in {}, mapped22 \in (UNION {}) \ ... }` with a `CHOOSE`
without a witness in the second bound. corpus94-manyan counted 5 such entries and
corpus95-manyan 65.

In the finished campaign, 1,001,101 entries, 41 more entries have this shape, 65 in all: 39 of
the 103 aggregator deviations added after the interim snapshot, and 2 Manyan crashes, exit 255,
where the configuration also checks a property (`57de79c5`, `92fa2dce`). Besides `{}`, the empty
first bound is written `label :: {}` (`8d28406e`, `2746b696`), `UNION ({})` (`0eb34ed4`),
`DOMAIN (<<>>)` (`ce9ab9c8`) and `SeqToSet(<<>>)` (`f4069b76`). Replacing it with `{0}` gives
TLC's error in Manyan `29cd986` on all 41, on the two crashes with the `PROPERTY` removed.

## Resolution

Manyan fixed this in
[`30db473f`](https://github.com/soasme/manyan/commit/30db473ff6ec62ba5ee3459834377421670ed2e1), "An
action's \E and \A, compiled, evaluate every bound's set before binding", released in `v0.33.1`.
The earlier `8ce615e` already passes the tests of this finding. `checkers/manyan` pins `v0.34.0`
(soasme/manyan `81f8aeaf296bb0081879da60eaa384fcaee1913e`).

Rechecked on 2026-12-23 with `v0.34.0`, built by `make manyan-build` on aarch64 Linux, against TLC
`7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16): the
reproduction and every variant row give TLC's exit status. So do 11 further empty bounds, such as
`DOMAIN <<>>`, `UNION {}`, `1..0`, a label and a `LET`. FuzzTLA `53997db1`.
