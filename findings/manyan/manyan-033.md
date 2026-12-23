---
state: closed
labels: [manyan]
---

# Manyan cannot apply a function to `Nat` or `Int` as its argument, which TLC evaluates

## Summary

A function whose domain contains `Nat`, such as `[e \in {Nat} |-> x = 0]`, is a legal TLC value,
and TLC applies it to `Nat`: `[e \in {Nat} |-> x = 0][Nat]` is `x = 0`. TLC finds the argument in
the domain by comparing values, and an overridden value compares equal to itself. Manyan stops
with its fingerprint error, "TLC has found a state in which the value of a variable contains
Nat", and exits 75, although no state holds `Nat`. TLC passes. In a property, the same error
exits 75 under `[]` and 255 under `<>`.

The argument can be `Nat`, `Int` or a set built from them, such as `SUBSET Int`, for which
Manyan prints "Attempted to compute the number of elements in the overridden value Int."
instead. The function can come from a constructor, from `EXCEPT`, from a tuple or from `CHOOSE`.
Applied through a `LET` name, `LET f == [e \in {Nat} |-> x = 0] IN f[Nat]`, Manyan gives TLC's
result. Manyan prints the message from `value_hash`, its routine that hashes values for
fingerprints, which refuses a set that TLC cannot fingerprint. That suggests Manyan hashes the
argument to look it up in the domain. soasme/manyan
[#34](https://github.com/soasme/manyan/issues/34) (closed) was the same refusal for the value
of `Append(s, Nat)`.

FuzzTLA meets it through metamorphic rules whose fresh operand is `Nat` or `Int`:
`FunApplyConst`, `x = [e \in {y} |-> x][y]`, and `FunApplyCtor`, `x = [e \in {x} |-> e][x]`,
are equalities that TLC evaluates for every `x` and `y` TLC can compare.

Observed with Manyan `v0.30.1` (soasme/manyan `2b31769dbc86ae6edd67c404c53195c6cbb8441a`,
2026-12-19), the version that corpus115-manyan runs as an x86-64 build, and rerun on aarch64
builds of `make manyan-build`. It reproduces on `v0.27.0` (`faa057b`), on `v0.31.0`
(`0d4916a`), the version that `checkers/manyan` pins, and on soasme/manyan
`7f00845164cbf26ad6257133ddcd0467dd48853f` (0.32.3), the head of `main` on 2026-12-21. No
soasme/manyan issue covers it on 2026-12-21. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `1c287b17`.

Fixed in [Manyan v0.33.1](https://github.com/soasme/manyan/releases/tag/v0.33.1), by
[`04467f77`](https://github.com/soasme/manyan/commit/04467f773a7e44d5156def470ae602e69e4597f1) (soasme/manyan#641): a lazy function applied to `Nat`, `Int` or `SUBSET S` skips the memo.
Rechecked on 2026-12-24 with Manyan [v0.35.0](https://github.com/soasme/manyan/releases/tag/v0.35.0)
(`64f3b834`, the linux x86_64 release): every row of the regression tests of this finding gives
TLC's exit status.

## Reproduction

`NatArgument.tla`:

```tla
---- MODULE NatArgument ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Inv == [e \in {Nat} |-> x = 0][Nat]
====
```

`NatArgument.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
manyan -workers 1 -deadlock -config NatArgument.cfg NatArgument.tla
```

Manyan exits 75:

```text
Error: TLC has found a state in which the value of a variable contains Nat
While working on the initial state:
x = 0

1 states generated, 1 distinct states found, 1 states left on queue.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config NatArgument.cfg NatArgument`
exits 0:

```text
Computing initial states...
Finished computing initial states: 1 distinct state generated at 2026-12-21 19:08:10.
Model checking completed. No error has been found.
2 states generated, 1 distinct states found, 0 states left on queue.
```

### Variants

Each row replaces `Inv`; the property rows name it with `PROPERTY` under `SPECIFICATION Init /\
[][Next]_x` instead. The result is the same on `v0.27.0`, `v0.30.1` and `7f00845`.

| `Inv` | TLC | Manyan |
| --- | --- | --- |
| `[e \in {Nat} \|-> x = 0][Nat]` | 0 | 75, a variable contains `Nat` |
| `[e \in {Int} \|-> x = 0][Int]` | 0 | 75, a variable contains `Int` |
| `[e \in {Nat, {1}} \|-> x = 0][Nat]` | 0 | 75 |
| `[e \in {SUBSET Int} \|-> x = 0][SUBSET Int]` | 0 | 75, the number of elements in `Int` |
| `[[e \in {Nat} \|-> x] EXCEPT ![Nat] = 0][Nat] = 0` | 0 | 75 |
| `<<[e \in {Nat} \|-> x = 0]>>[1][Nat]` | 0 | 75 |
| `[e \in {Nat} \|-> x = 0][CHOOSE s \in {Nat} : TRUE]` | 0 | 75 |
| `(CHOOSE f \in {[e \in {Nat} \|-> 0]} : TRUE)[Nat] = 0` | 0 | 75 |
| `LET f == [e \in {Nat} \|-> x = 0] IN f[Nat]` | 0 | 0 |
| `Nat \in DOMAIN [e \in {Nat} \|-> x = 0]` | 0 | 0 |
| `[e \in {Nat, {1}} \|-> x = 0][{1}]` | 75, compare `Nat` with `{1}` | 75, the same |
| `PROPERTY`: `[]([e \in {Nat} \|-> x = 0][Nat])` | 0 | 75 |
| `PROPERTY`: `<>([e \in {Nat} \|-> x = 0][Nat])` | 0 | 255 |

### Rows at `v0.34.0`

Checked on 2026-12-23 with `v0.34.0` (soasme/manyan `81f8aeaf296bb0081879da60eaa384fcaee1913e`),
built by `make manyan-build` on aarch64 Linux, against TLC `7c00e6c`; FuzzTLA `53997db1`. `v0.33.1`
fixes the rows above in
[`04467f77`](https://github.com/soasme/manyan/commit/04467f773a7e44d5156def470ae602e69e4597f1).
Asking for the domain of such a function still fails, with an attempt to count the elements of
`Int`:

| Definitions | TLC | Manyan |
| --- | --- | --- |
| `Inv == SUBSET Int \in DOMAIN [e \in {SUBSET Int} \|-> TRUE]` | 0 | 75 |

The rows are the regression tests `manyan-033-v14`. They use `EXTENDS Integers, Sequences,
FiniteSets`, and `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` and `Spec == Init /\ [][Next]_x`
where a row does not define them.

## Expected behavior

Manyan should apply the function as TLC does: find `Nat` in the domain by equality and return
the value of the body.

## Impact

In corpus115-manyan, an `mt` campaign of 1,001,103 entries that runs Manyan alone, 5 Manyan
crashes: `b3a123e3`, `881c6b37` and `42c4bff2`, on which TLC passes, and `c05a9655` and
`a0f47924`, on which TLC reports a violation of the property. Each rewrites the property with
`FunApplyConst` and `Nat` or `Int` as `y`. Where the rewrite reaches an invariant or a property
under `[]`, Manyan exits 75, which a corpus with one checker counts as an agreeing failure:
of 100 sampled `04quality-fail` entries with Manyan's message, 8 pass or report a violation in
TLC, so about 40 of the 528 such entries are this defect, and 1 of 30 sampled entries with the
`SUBSET Int` message. In 7 of the 9, the rule is `FunApplyConst`; in the other 2,
`FunApplyCtor` or `ExceptGetHit`.
