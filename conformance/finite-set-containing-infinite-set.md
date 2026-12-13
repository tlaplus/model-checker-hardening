# Finite set containing an infinite set

Observed once in corpus4 (0.02% of its 4,282 aggregator deviations) and 37
times in corpus3 (<0.01% of its 435,265 deviations); TLC failed and Apalache
passed. Corpus3 also compares `Int`, `STRING`, and `Seq(S)` representations with
materialized finite sets.

While materializing the finite set `{Nat, {}}`, TLC compares its elements and
rejects the comparison between the finite empty set and `Nat`. Both values have
the same TLA+ set type, so this is a finite-value representation limit rather
than a type error.

The corpus input is
[`26e22b5e...0479.cbor`](../corpus4/03aggregator-fail/26e22b5ef7a4cd4d13dd9d2dd1b29e7dd8b0438ceb4d0f7fdf0bf386fb8b0479.cbor).

## Representative MWE

```tla
---- MODULE CompareNatWithEmpty ----
EXTENDS Naturals
VARIABLE value
Init == value = (CHOOSE s \in {Nat, {}} : FALSE)
Next == UNCHANGED value
Inv == TRUE
====
```

TLC exits with status 75 and reports: `Attempted to compare the set {} with the
value: Nat`.

The MWE isolates TLC's limitation. The observed Apalache result applies to the
complete generated expression and does not claim that every operation on a
finite set containing `Nat` is supported.

## everystate

everystate compares the elements of a set literal when it builds the set, and fails on
`Int`, `Nat` or `STRING` next to a finite set with `Attempted to compare overridden value Int
with non-overridden value: {0}`. TLC does not compare them for `IsFiniteSet` or for
membership, so the difference runs both ways. In corpus96-everystate, TLC passed and
everystate failed on 3 aggregator deviations (`67059e32`, `ae92451c`, `4cf95c36`, the last
with `STRING`). On 9 more, TLC failed with a comparison error and everystate passed.

Each row is an invariant in a module with `VARIABLE x`, `Init == x = 0`,
`Next == UNCHANGED x` and `EXTENDS Integers, FiniteSets`. everystate `v0.4.6` (mattzcarey/everystate
`d29a5f40b0c0`) and `d3cbb45b5521` exit 76 where they fail; TLC `faafd17` exits 75.

| Invariant | TLC | everystate |
| --- | --- | --- |
| `IsFiniteSet({Int, {1}})` | no error | error |
| `IsFiniteSet({Nat, {1, 2}})` | no error | error |
| `IsFiniteSet({STRING, {"1"}})` | no error | error |
| `Int \in {Int, {0}}` | no error | error |
| `{Int, {0}} # {}` | error | error |
| `(CHOOSE s \in {Nat, {}} : FALSE) = {}` | error | error |

everystate `v0.4.7` (mattzcarey/everystate `bebe03c3ca59`) gives TLC's result on every row, exit
0 or 75, since `443794a0`, "Give TLC's result where values of several kinds meet". Rechecked on
2026-12-09 against TLC `ee917f6`.

`v0.4.7` still compares an infinite set with a finite set outside a set literal. In
corpus102-everystate, TLC failed and everystate passed on 3 entries (`c8bd734d` and `d4dd3d2b`,
`Int # {1, 2, 3}`; `d0d28ded`, a union with `Nat`, the shape of
[union-containing-infinite-set](union-containing-infinite-set.md)), and reported a violation on 1
(`d613f90e`). With the module above, TLC `ee917f6` exits 75 on every row:

| Invariant | everystate `v0.4.7` | everystate `2376fbf` |
| --- | ---: | ---: |
| `Int # {1, 2, 3}` | 0 | 75 |
| `Int # {x}` | 0 | 75 |
| `Nat \in {{1}, {2}}` | 12 | 75 |
| `(Nat \cup {x}) # {1}` | 0 | 75 |

everystate `2376fbf` (mattzcarey/everystate `2376fbfe59b7dad52d3787abcff788569ce81c72`, "Count,
compare and test [D -> R] over an infinite D as TLC does", #170) gives TLC's status on every row;
its parent `3e5ba2b` does not. `e25c2a6`, the head of `main` on 2026-12-10, keeps it. FuzzTLA
`68911d65`.

`UNION` of a set that mixes `Int` or `Nat` with finite sets still differs on `v0.4.11`
(`7c0442b`): `<<1, UNION {Int, {1}}>>[1] = 1` fails in everystate and passes in TLC `308bdb6`, and
`<<1, UNION {{Int, {1}}}>>[1] = 1` the other way round. It is filed as
[`everystate-009`](../findings/everystate/everystate-009.md), found in corpus107-everystate
(`4c8713b9`). FuzzTLA `b8386c43`.

## WarpSpec

WarpSpec evaluates these comparisons and gives a verdict where TLC stops with exit 75; this is
the WarpSpec defect [`warpspec-004`](../findings/warpspec/warpspec-004.md).
