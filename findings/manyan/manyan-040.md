---
state: closed
labels: [manyan]
---

# Manyan exits 255 where TLC exits 75 for a standard-module error in a function-valued argument of a chained application

## Summary

In `f[g][1]`, `f` is a function constructor written in place and `g` a function whose body fails in a
standard-module operator, as `[i \in {1} |-> Head(<<>>)]`. TLC fails while it fingerprints `g`,
prints "TLC was unable to fingerprint." with the positions, and exits 75. Manyan prints the error
without that part and exits 255.

A single application `f[g]` and `Head(f[g])` exit 75 in both, and so does a tuple-index error in
`g`. When `f` is a named definition both exit 255.

[`manyan-019`](manyan-019.md), closed, is the same difference for a function assigned to a variable;
its fix does not cover this form. In corpus116-irontla the entry is `06129ad3`.

Observed with Manyan `v0.30.1` (soasme/manyan `2b31769dbc86ae6edd67c404c53195c6cbb8441a`), the
version that corpus116-irontla runs as an x86-64 build, and rerun on aarch64 builds.
It reproduces on `v0.31.0` (`0d4916a`) and on `8f16d2d` (0.33.0, the head of `main` on
2026-12-21). The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `2fed2430`.

Fixed in [Manyan v0.33.1](https://github.com/soasme/manyan/releases/tag/v0.33.1), by
[`04467f77`](https://github.com/soasme/manyan/commit/04467f773a7e44d5156def470ae602e69e4597f1) (soasme/manyan#676): the same change as manyan-033, which `662fea16` covers with a test in v0.35.0.
Rechecked on 2026-12-24 with Manyan [v0.35.0](https://github.com/soasme/manyan/releases/tag/v0.35.0)
(`64f3b834`, the linux x86_64 release): every row of the regression tests of this finding gives
TLC's exit status.

## Reproduction

`ChainedApplication.tla`:

```tla
---- MODULE ChainedApplication ----
EXTENDS Integers, Sequences
VARIABLE x
F == [j \in {<<1>>} |-> <<1>>]
H == [i \in {1} |-> Head(<<>>)]
Init == x = 0
Next == x' = [j \in {<<1>>} |-> <<1>>][[i \in {1} |-> Head(<<>>)]][1]
Spec == Init /\ [][Next]_x
====
```

`ChainedApplication.cfg`:

```text
SPECIFICATION Spec
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config ChainedApplication.cfg ChainedApplication` exits 75:

```text
Error: Attempted to apply Head to the empty sequence.
Error: The behavior up to this point is:
State 1: <Initial predicate>
x = 0

Error: TLC was unable to fingerprint.

Fingerprint Stack Trace:
0. Line 7, column 9 to line 7, column 69 in ChainedApplication
1. Line 7, column 14 to line 7, column 69 in ChainedApplication
2. Line 7, column 14 to line 7, column 66 in ChainedApplication
3. Line 7, column 55 to line 7, column 64 in ChainedApplication


Reason:
Attempted to apply Head to the empty sequence.
1 states generated, 1 distinct states found, 0 states left on queue.
The depth of the complete state graph search is 1.
```

`manyan -workers 1 -deadlock -config ChainedApplication.cfg ChainedApplication.tla` exits 255:

```text
Error: Attempted to apply Head to the empty sequence.
Error: The behavior up to this point is:
State 1: <Initial predicate>
x = 0


1 states generated, 1 distinct states found, 0 states left on queue.
The depth of the complete state graph search is 1.
```

### Variants

| `Next`; `f` and `g` are the constructors written in place, `F` and `H` their definitions | TLC | Manyan |
| --- | ---: | ---: |
| `x' = f[g][1]` | 75 | 255 |
| `x' = f[H][1]` | 75 | 255 |
| `x' = f[g][1]`, body of `g`: `2 ^ (x - 1)` | 75 | 255 |
| `f[g][1] = 1 /\ x' = x` | 75 | 255 |
| `x' = f[g][1]`, body of `g`: `<<1, 2>>[x]` | 75 | 75 |
| `x' = f[g]` | 75 | 75 |
| `x' = Head(f[g])` | 75 | 75 |
| `x' = F[g][1]` | 255 | 255 |
| `x' = F[H][1]` | 255 | 255 |

The rows are the regression tests `manyan-040-*`; the Manyan column is `v0.31.0`,
`v0.30.1` and `8f16d2d` give the same.

## Expected behavior

Manyan exits 75 and says that it could not fingerprint the value, as for `f[g]`.

## Impact

Exit status 255 marks a crash, so the evaluation error looks like a failure of Manyan. The error
message is the same.

## Resolution

Manyan fixed this in
[`04467f77`](https://github.com/soasme/manyan/commit/04467f773a7e44d5156def470ae602e69e4597f1),
"Lazy functions applied to Nat, Int or SUBSET S skip the memo, which hashed the argument", released
in `v0.33.1`. Its parent `d89f3d3` exits 255 on the reproduction. `checkers/manyan` pins `v0.34.0`
(soasme/manyan `81f8aeaf296bb0081879da60eaa384fcaee1913e`).

Rechecked on 2026-12-23 with `v0.34.0`, built by `make manyan-build` on aarch64 Linux, against TLC
`7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16): the
reproduction and every variant row give TLC's exit status. So do eight further arguments, such as
`Tail(<<>>)`, `1 \div 0` and a record as the result. FuzzTLA `53997db1`.
