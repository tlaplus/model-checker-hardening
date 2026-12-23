---
state: closed
labels: [irontla]
---

# IronTLA omits evaluation errors in the parts of a set that a membership test does not need

## Summary

TLC evaluates the operands of `\cup`, `\cap`, `\`, `UNION`, `SUBSET` and `\X`, and all elements of
a finite filter, before it tests `e \in S`, so an error in any of them stops it, exit 75. IronTLA
tests the parts one by one and stops when the result is known. It passes `x \in {x} \cup
{<<1>>[2]}`, and `x \notin {y \in {5} : P}` without evaluating `P`.

A set written as an enumeration, a map or an interval is evaluated completely, and so is a filter
outside of a membership test. Manyan, everystate and WarpSpec report the error on every row.
[`irontla-014`](irontla-014.md) is the same omission in `{} \subseteq S`, and
[`irontla-030`](irontla-030.md) in tuples.

Observed with IronTLA `v1.0.11` (miolini/irontla `7895464e6f9dfe5fe926a0d4d2037859cd41e2f2`, the
head of `main` on 2026-12-21 and the version that `checkers/irontla` pins) and `v1.0.1`
(`99ab9899513f99fb6b4868e0c9e349e5951b3c3d`, the version of corpus117-irontla), as static x86-64
builds of `make irontla-build` (LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers
1 -deadlock`. No miolini/irontla issue covers it on 2026-12-22. The reference is TLC `7c00e6c`
(tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `cfccf7a4`.

## Reproduction

`MembershipError.tla`:

```tla
---- MODULE MembershipError ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == x \in {x} \cup {<<1>>[2]}
====
```

`MembershipError.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config MembershipError.cfg MembershipError.tla
```

IronTLA exits 0:

```text
Model checking completed. No error has been found.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config MembershipError.cfg MembershipError`
exits 75:

```text
Error: Attempted to access index 2 of tuple
```

### Variants

Each row gives the definitions that differ from the module above. The rows are the regression tests
`irontla-037-*`.

| Definitions | TLC | IronTLA `v1.0.1` | IronTLA `v1.0.11` |
| --- | --- | --- | --- |
| `Inv == x \in {x} \cup {<<1>>[2]}` | 75, error | 0 | 0 |
| `Inv == x \notin {5} \ {<<1>>[2]}` | 75, error | 0 | 0 |
| `Inv == x \notin {5} \cap {<<1>>[2]}` | 75, error | 0 | 0 |
| `Inv == x \in UNION {{x}, {<<1>>[2]}}` | 75, error | 0 | 0 |
| `Inv == x \notin {y \in {5} : <<1>>[2] = y}` | 75, error | 0 | 0 |
| `Inv == x \in {y \in {0, 1, 2, 5} : y < 3 \/ <<1>>[2] = y}` | 75, error | 0 | 0 |
| `Inv == {} \in SUBSET {<<1>>[2]}` | 75, error | 0 | 0 |
| `Inv == <<9, 1>> \notin {1} \X {<<1>>[2]}` | 75, error | 0 | 0 |
| `Inv == [a \|-> 9, b \|-> 1] \notin [a : {1}, b : {<<1>>[2]}]` | 75, error | 0 | 0 |
| `Inv == <<>> \notin [{1} -> {<<1>>[2]}]` | 75, error | 0 | 0 |
| `Inv == x \in {x, <<1>>[2]}` | 75, error | 76, error | 75, error |
| `Inv == x \notin {<<1>>[2] + y : y \in {5}}` | 75, error | 76, error | 75, error |
| `Inv == {y \in {5} : <<1>>[2] = y} = {}` | 75, error | 76, error | 75, error |
| `Inv == x \notin 5..<<1>>[2]` | 75, error | 76, error | 75, error |
| `Next == x < 2 /\ x \in {x} \cup {<<1>>[2]} /\ x' = x + 1` | 75, error | 0 | 0 |

## Expected behavior

IronTLA should evaluate the set as TLC does and report the error.

## Impact

IronTLA passes a model, or reports a violation, where TLC stops on an undefined expression. A type
invariant over a wrong union or filter passes unnoticed. The reduction of the entry `0b903ce3` of
corpus117-irontla showed it.

## Resolution

IronTLA fixed this in
[`0716ce1e`](https://github.com/miolini/irontla/commit/0716ce1ec873aeba45a3f3e9fe0b286ecebd6146),
released as `v1.1.1`. `v1.1.0` still fails tests of this finding and `v1.1.1` passes them.
`checkers/irontla` pins `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`).

Rechecked on 2026-12-23 with `v1.1.1`, the static x86-64 build of `make irontla-build` run on
aarch64 Linux, against TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`,
tla2tools 2026-12-16): the reproduction and every variant row give TLC's exit status. So do six
further membership tests, such as `x \in UNION {{0, 1, 2}, {<<1>>[2]}}`. FuzzTLA `53997db1`.
