---
state: closed
labels: [manyan]
---

# Manyan crashes on a product with an applied function constructor of a variable

## Summary

`Naturals` defines `a * b` with no state, so Manyan gives `2 * [b \in {1} |-> x][1]` the constant
level and evaluates it when the model starts, before any state exists. The fast form of the
function constructor then reads the missing state, and Manyan ends with a segmentation fault,
exit 139, where TLC evaluates the expression in each state. TLC reports the invariant's violation
and exits 12.

The constructor must be applied and multiplied by a constant: `x * [b \in {1} |-> x][1]`,
`2 + [b \in {1} |-> x][1]`, `2 * <<x>>[1]` and `2 * x` all give TLC's exit status.

Observed with Manyan `v0.27.0` (soasme/manyan `faa057ba01223cb2b23511bc136f6e598b12036e`,
2026-12-14), the version that corpus114-manyan runs as an x86-64 build, and rerun on aarch64
builds of `make manyan-build`. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1.
Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `b5e72e3a`.

Fixed in [Manyan v0.29.3](https://github.com/soasme/manyan/releases/tag/v0.29.3), by
`38a1d5c`, before this finding was recorded.

## Reproduction

`ConstProduct.tla`:

```tla
---- MODULE ConstProduct ----
EXTENDS Integers
VARIABLE x
Init == x = 1
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == 2 * [b \in {1} |-> x][1] = 0
====
```

`ConstProduct.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
manyan -workers 1 -deadlock -config ConstProduct.cfg ConstProduct.tla
```

Manyan `v0.27.0` ends with a segmentation fault, exit 139, in `fr_var`, called from
`lambda_fast`. `java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config ConstProduct.cfg
ConstProduct` exits 12:

```text
Error: Invariant Inv is violated by the initial state:
x = 1
```

### Variants

Each row is the body of `Inv ==` in the module above.

| `Inv` | TLC | Manyan `v0.27.0` | Manyan `5d72daf` |
| --- | --- | --- | --- |
| `2 * [b \in {1} \|-> x][1] = 0` | 12 | 139 | 12 |
| `[b \in {1} \|-> x][1] * 2 = 0` | 12 | 139 | 12 |
| `x * [b \in {1} \|-> x][1] = 0` | 12 | 12 | 12 |
| `2 + [b \in {1} \|-> x][1] = 0` | 12 | 12 | 12 |
| `2 * <<x>>[1] = 0` | 12 | 12 | 12 |
| `2 * x = 0` | 12 | 12 | 12 |

## Expected behavior

Manyan should evaluate an expression that reads a variable only in a state, and report the
invariant's violation.

## Impact

In corpus114-manyan, 5 of the 15 entries on which Manyan crashed and TLC did not, at 374,550
entries. TLC reported a counterexample on 4 and an evaluation error on 1. In `0b5f3126` and
`5d1d646b`, the recursion library's `IntIsEvenFun` or `IntIsEven` is applied, in the invariant or
the property, to arithmetic over `[t \in {TRUE, FALSE} |-> v][FALSE]` for a variable `v`;
`0b5f3126` reduces to `Inv == IntIsEvenFun((-27) * [t \in {TRUE, FALSE} |-> var0][FALSE])`. The
other three, not reduced to that form, go through `IntBinomialFun`, `IntIsEvenFun` and the
sequence operators of the library. `38a1d5c` fixes all 5.

The finished campaign, 1,001,101 entries, has 9 more, 14 in all, for example `04e780ae`. All 9
crash on `fafce5f` and give TLC's exit status on `38a1d5c`.

## Resolution

Manyan fixed this in
[`38a1d5c`](https://github.com/soasme/manyan/commit/38a1d5cff0a5d02702a47c50f619d00b4626ed96),
"No fast form of a lazy function or filter without a state" (2026-12-17), first released in
[v0.29.3](https://github.com/soasme/manyan/releases/tag/v0.29.3): `lambda_fast` and
`filter_fast` leave a stateless evaluation to the interpreter. Its message credits a FuzzTLA
pbt finding; this document records it after the fix.

Rechecked on 2026-12-18: `git bisect` between `v0.27.0` and soasme/manyan `5d72daf` (version
0.30.0, the head of `main`) on the reproduction names `38a1d5c`. Its parent `fafce5f` crashes on
the reproduction and on all 5 corpus entries; `38a1d5c` and `5d72daf` give TLC's exit status on
all of them and on every variant row.
