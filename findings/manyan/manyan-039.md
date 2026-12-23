---
state: closed
labels: [manyan]
---

# Manyan passes an invariant whose evaluation fails in TLC when the result of a recursive operator is applied at once

## Summary

`Fold(v, S)` removes the elements of `S` one by one and returns `v`. In `Fold(<<TRUE>>, {{F}})[1]`
the element `{F}` holds a function `F` whose body fails: a `CASE` without a true arm. TLC evaluates
`F` when it computes the set difference, reports the error and exits 75. Manyan returns `TRUE`, and
the model passes, exit 0. Without the application `[1]`, as in `Fold(TRUE, {{F}})`, Manyan reports the
error too.

The deviation needs the application by an index, and `F` at least two sets deep: with `{F}`, with
`Head(...)` and with a record field `.a` Manyan agrees. `ApaFoldSet` shows it as well. There, with a
`FALSE` accumulator, Manyan takes the invariant for a constant `FALSE` and exits 151. All five
entries of corpus116-irontla have this form: `65cceafd`, `de47ef73`, `86c30e9b`, `ba900783` and
`2d4f3cc5`.

The likely cause is that Manyan evaluates the body lazily for an application and never needs the
elements of `S`; this was not traced in its source. [`manyan-022`](manyan-022.md), closed, is the
opposite case, an error in a lazy value that TLC does not evaluate.

Observed with Manyan `v0.30.1` (soasme/manyan `2b31769dbc86ae6edd67c404c53195c6cbb8441a`), the
version that corpus116-irontla runs as an x86-64 build, and rerun on aarch64 builds.
It reproduces on `v0.31.0` (`0d4916a`) and on `8f16d2d` (0.33.0, the head of `main` on
2026-12-21). The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `2fed2430`.

Fixed in [Manyan v0.35.0](https://github.com/soasme/manyan/releases/tag/v0.35.0), by
[`51ddec17`](https://github.com/soasme/manyan/commit/51ddec175c8369627042bc70560d555310906773) (soasme/manyan#675): a lazy function compared with itself is computed, as TLC computes it.
Rechecked on 2026-12-24 with Manyan [v0.35.0](https://github.com/soasme/manyan/releases/tag/v0.35.0)
(`64f3b834`, the linux x86_64 release): every row of the regression tests of this finding gives
TLC's exit status.

## Reproduction

`FoldApplied.tla`:

```tla
---- MODULE FoldApplied ----
EXTENDS Integers, Sequences
VARIABLE x
RECURSIVE Fold(_, _)
Fold(v, S) == IF S = {} THEN v ELSE Fold(v, S \ {CHOOSE y \in S : TRUE})
F == [i \in {1} |-> CASE 1 > 2 -> 1]
Init == x = 0
Next == x' = x
Spec == Init /\ [][Next]_x
Inv == Fold(<<TRUE>>, {{F}})[1]
====
```

`FoldApplied.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config FoldApplied.cfg FoldApplied` exits 75:

```text
Error: Attempted to evaluate a CASE with no conditions true.
line 6, col 21 to line 6, col 35 of module FoldApplied
While working on the initial state:
x = 0

Error: TLC was unable to fingerprint.

Fingerprint Stack Trace:
0. Line 7, column 9 to line 7, column 13 in FoldApplied
1. Line 10, column 8 to line 10, column 31 in FoldApplied
2. Line 10, column 8 to line 10, column 28 in FoldApplied
3. Line 5, column 15 to line 5, column 72 in FoldApplied
4. Line 5, column 37 to line 5, column 72 in FoldApplied
5. Line 5, column 15 to line 5, column 72 in FoldApplied
6. Line 5, column 18 to line 5, column 23 in FoldApplied
7. Line 5, column 18 to line 5, column 18 in FoldApplied
8. Line 5, column 45 to line 5, column 71 in FoldApplied
9. Line 6, column 21 to line 6, column 35 in FoldApplied


Reason:
Attempted to evaluate a CASE with no conditions true.
line 6, col 21 to line 6, col 35 of module FoldApplied
1 states generated, 1 distinct states found, 1 states left on queue.
The depth of the complete state graph search is 1.
```

`manyan -workers 1 -deadlock -config FoldApplied.cfg FoldApplied.tla` prints no error and exits 0.

### Variants

| `Inv` | TLC | Manyan |
| --- | ---: | ---: |
| `Fold(<<TRUE>>, {{F}})[1]` | 75 | 0 |
| `Fold(<<x = 0>>, {{F}})[1]` | 75 | 0 |
| `Fold([i \in {1} \|-> TRUE], {{F}})[1]` | 75 | 0 |
| `Fold(<<TRUE>>, {{F}})[1]`, body of `F`: `CASE x > 2 -> 1` | 75 | 0 |
| `Fold(<<TRUE>>, {{<<F>>}})[1]` | 75 | 0 |
| `ApaFoldSet(K, <<FALSE>>, {{F}})[1]`, `K(p, q) == p` | 75 | 151 |
| `Fold(<<TRUE>>, {F})[1]` | 75 | 75 |
| `Fold(TRUE, {{F}})` | 75 | 75 |
| `Head(Fold(<<TRUE>>, {{F}}))` | 75 | 75 |
| `Fold([a \|-> TRUE], {{F}}).a` | 75 | 75 |

The rows are the regression tests `manyan-039-*`; the Manyan column is `v0.31.0`,
`v0.30.1` and `8f16d2d` give the same.

## Expected behavior

Manyan reports the evaluation error and exits 75, as it does without the application.

## Impact

Manyan reports success for a model that TLC cannot evaluate, so an error in the specification stays
hidden. The value it returns is not wrong under a semantics that leaves `F` unevaluated, but it
differs from TLC and from Manyan's own result for the same fold without `[1]`.
