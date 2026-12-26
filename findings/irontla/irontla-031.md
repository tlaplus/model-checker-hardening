---
state: closed
labels: [irontla]
---

# IronTLA stops at the first true disjunct of a guard in `Next`, where TLC evaluates every disjunct

## Summary

In the next-state action, TLC treats a disjunction before the first primed conjunct as a branch
point: it evaluates the rest of the action once for every disjunct. An error in a disjunct after a
true one stops it with exit 75. After the variables are assigned, TLC evaluates the disjunction as
a Boolean formula and stops at the first true disjunct. IronTLA `v1.0.11` does the latter in both
places, and passes.

`v1.0.1` did the former in both places, which [`irontla-010`](irontla-010.md) reports. `4d4e59f`
fixes that finding for `Next` and causes this one. It did not change `Init`, where `irontla-010`
still reproduces. [`manyan-023`](../manyan/manyan-023.md) and [`ttla-004`](../ttla/ttla-004.md) are
related.

Observed with IronTLA `v1.0.11` (miolini/irontla `7895464e6f9dfe5fe926a0d4d2037859cd41e2f2`, the
head of `main` on 2026-12-21) and `v1.0.1` (`99ab9899513f99fb6b4868e0c9e349e5951b3c3d`, the version
that corpus117-irontla runs and `checkers/irontla` pinned then), as static x86-64 builds of `make
irontla-build` (LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1 -deadlock`. No
miolini/irontla issue covers it on 2026-12-22. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `e7a6da78`.

## Reproduction

`GuardDisjunction.tla`:

```tla
---- MODULE GuardDisjunction ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ (TRUE \/ <<1>>[2] = 1) /\ x' = x + 1
Spec == Init /\ [][Next]_x
====
```

`GuardDisjunction.cfg`:

```text
SPECIFICATION Spec
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config GuardDisjunction.cfg GuardDisjunction.tla
```

IronTLA exits 0:

```text
Model checking completed. No error has been found.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config GuardDisjunction.cfg
GuardDisjunction` exits 75:

```text
Error: TLC threw an unexpected exception.
Error: TLC was unable to fingerprint.
```

### Variants

Each row gives the definitions that differ from the module above. The rows are the regression tests
`irontla-031-*`.

| Definitions | TLC | IronTLA `v1.0.1` | IronTLA `v1.0.11` |
| --- | --- | --- | --- |
| `Next == x < 2 /\ (TRUE \/ <<1>>[2] = 1) /\ x' = x + 1` | 75, error | 75, error | 0 |
| `Next == (TRUE \/ <<1>>[2] = 1) /\ x < 2 /\ x' = x + 1` | 75, error | 75, error | 0 |
| `Next == x < 2 /\ (x = 0 \/ <<1>>[2] = 1) /\ x' = x + 1` | 75, error | 75, error | 75, error |
| `Next == (TRUE \/ <<1>>[2] = 1) /\ FALSE /\ x' = x + 1` | 75, error | 75, error | 0 |
| `Next == (x = 0 \/ <<1>>[2] = 1) /\ x' = x + 1 /\ x = 7` | 75, error | 75, error | 0 |
| `Next == x < 2 /\ (TRUE => (TRUE \/ <<1>>[2] = 1)) /\ x' = x + 1` | 75, error | 0 | 0 |
| `Next == x < 2 /\ x' = x + 1 /\ (TRUE \/ <<1>>[2] = 1)` | 0 | 75, error | 0 |
| `Next == x < 2 /\ (\E q \in {1, 2} : <<1>>[q] = 1) /\ x' = x + 1` | 75, error | 75, error | 75, error |
| `Next == x < 2 /\ (IF TRUE \/ <<1>>[2] = 1 THEN x' = x + 1 ELSE FALSE)` | 0 | 0 | 0 |

### Rows at `v1.1.1`

Checked on 2026-12-23 with `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`),
the static x86-64 build of `make irontla-build` run on aarch64 Linux, against TLC `7c00e6c`;
FuzzTLA `53997db1`. `v1.1.0` gives TLC's result on the rows above. A disjunction that a `LET` binds
still stops at the first true disjunct:

| Definitions | TLC | IronTLA `v1.0.11` | IronTLA `v1.1.1` |
| --- | --- | --- | --- |
| `Next == x < 2 /\ (LET g == x < 5 \/ <<1>>[2] = 1 IN g) /\ x' = x + 1` | 75 | 0 | 0 |

The rows are the regression tests `irontla-031-v10`. They use `EXTENDS Integers, Sequences,
FiniteSets`, and `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` and `Spec == Init /\ [][Next]_x`
where a row does not define them.

## Expected behavior

IronTLA should evaluate every disjunct of a guard, and stop at the first true one only after all
variables have their next value.

## Impact

IronTLA omits an error that TLC reports; the set of states is the same. No entry of
corpus117-irontla shows it; the regression tests of `manyan-023` and `warpspec-012`, run on
`v1.0.11`, do.

## Resolution

IronTLA fixed this in
[`d40b1de8`](https://github.com/miolini/irontla/commit/d40b1de87aa0e52a0635c88d6cf5744df8da72de),
released as `v1.1.3`. `v1.1.2` still fails tests of this finding and `v1.1.3` passes them.
`checkers/irontla` pins `v1.3.1` (miolini/irontla `53fe8412fc72f93b763bebebd84693fbb347cb7e`).

Rechecked on 2026-12-25 with `v1.3.1`, the static x86-64 build of `make irontla-build` run on
x86_64 Linux, against TLC `cc8aa01` (tlaplus/tlaplus `cc8aa015febd8504d74f19b475da489848af9de9`,
tla2tools 2026-12-24): the reproduction and every variant row give TLC's exit status.
FuzzTLA `b7b4710c`.
