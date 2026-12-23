---
state: closed
labels: [ttla]
---

# ttla does not evaluate the predicate of a filter on the other elements in a membership test

## Summary

In `e \in {y \in S : P}` with a finite `S`, TLC builds the filtered set, so an error in `P` for any
element of `S` stops it, exit 75. ttla tests whether `e` is in `S` and evaluates `P` only for `e`.
It passes `x \notin {y \in {5} : P}` without evaluating `P`, in an invariant, in `Init` and in
`Next`, also if `LET` binds the set.

If the set is a value in another set, or in `\subseteq`, ttla evaluates it completely. For an
infinite `S`, TLC also evaluates `P` only for `e`, and both agree.
[`irontla-037`](../irontla/irontla-037.md) and [`tlx-027`](../tlx/tlx-027.md) contain the same
case.

Observed with ttla `b0292c2` (voiys/tiger-tla `b0292c241a3d16e2aad0083da78f7b712c27a5a7`, after
`v0.16.0`, the head of `main` on 2026-12-21) and `v0.15.0`
(`0af9205e88dd87715ff86aa307853bd237204952`), the version that `checkers/ttla` then pinned, built with
`make ttla-build` on aarch64 Linux. No voiys/tiger-tla issue found on 2026-12-22 covers it. The
reference is TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools
2026-12-16) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`cfccf7a4`.

## Reproduction

`FilterMembership.tla`:

```tla
---- MODULE FilterMembership ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == x \notin {y \in {5} : <<1>>[2] = y}
====
```

`FilterMembership.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
ttla -workers 1 -deadlock -config FilterMembership.cfg FilterMembership.tla
```

ttla exits 0:

```text
Model checking completed. No error has been found.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config FilterMembership.cfg
FilterMembership` exits 75:

```text
Error: Attempted to access index 2 of tuple
```

### Variants

Each row gives the definitions that differ from the module above. The rows are the regression tests
`ttla-028-*`.

| Definitions | TLC | ttla `0af9205` | ttla `b0292c2` |
| --- | --- | --- | --- |
| `Inv == x \notin {y \in {5} : <<1>>[2] = y}` | 75, error | 0 | 0 |
| `Inv == 5 \in {y \in {5, 6} : y = 5 \/ <<1>>[2] = y}` | 75, error | 0 | 0 |
| `Inv == x \notin {y \in {5} : CASE FALSE -> TRUE}` | 75, error | 0 | 0 |
| `Inv == LET S == {y \in {5} : <<1>>[2] = y} IN x \notin S` | 75, error | 0 | 0 |
| `Next == x < 2 /\ x \notin {y \in {5} : <<1>>[2] = y} /\ x' = x + 1` | 75, error | 0 | 0 |
| `Init == x \in {0} /\ x \notin {y \in {5} : <<1>>[2] = y}` | 75, error | 0 | 0 |
| `Inv == \A S \in {{y \in {5} : <<1>>[2] = y}} : x \notin S` | 75, error | 75, error | 75, error |
| `Inv == {y \in {5} : <<1>>[2] = y} \subseteq {5}` | 75, error | 75, error | 75, error |
| `Inv == x \notin {y \in Nat : y > 3 /\ <<1>>[2] = y}` | 0 | 0 | 0 |

## Expected behavior

ttla should report the error in `P` and exit 75, as TLC does.

## Impact

The checker passes a model that TLC rejects because of an undefined expression. For a defined `P`
both agree. The tests of `irontla-037` showed it.

## Resolution

ttla fixed this in [`7f8ce25`](https://github.com/voiys/tiger-tla/commit/7f8ce2546de512361d8ea470790918fdf609d9f5),
released in `v0.17.0` (`a88c51798672a8cd686c47cfecefb45d43195422`). Rechecked on 2026-12-23
against TLC `7c00e6c` with FuzzTLA `6c35221ec24cb6b6d1355b8535e6be4e82087d0c`: the reproduction
and every variant give TLC's exit status. The additional `irontla-037-v6` filter probe also exits
75. `checkers/ttla` now pins the fixed version.
