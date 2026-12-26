---
state: closed
labels: [irontla]
---

# IronTLA does not assign a variable from a primed definition that reduces to it

## Summary

With `Y == x`, TLC takes `Y' = x + 1` and `Y' \in {x + 1}` as assignments of `x'`, in `Next` and
under `ENABLED`. IronTLA stops with "Primed variable not assigned", exit 75. It evaluates `Y'`
correctly when an earlier conjunct assigns `x'`.

`v1.0.11` has the defect also for `(LET y == x IN y)' = x + 1` (row 6), which `v1.1.0` fixed with
[`irontla-021`](irontla-021.md); `\in` in place of `=` still fails (row 4).

Observed with IronTLA `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`, the
head of `main` on 2026-12-23), the version that `checkers/irontla` pins, as a static x86-64 build
of `make irontla-build` (LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1
-deadlock`, and compared with `v1.0.11` (`7895464e6f9dfe5fe926a0d4d2037859cd41e2f2`). No
miolini/irontla issue found on 2026-12-23 covers it. The reference is TLC `7c00e6c`
(tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `53997db1`.

## Reproduction

`PrimedDefinition.tla`:

```tla
---- MODULE PrimedDefinition ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Y == x
Init == x = 0
Next == x < 2 /\ Y' = x + 1
Spec == Init /\ [][Next]_x
====
```

`PrimedDefinition.cfg`:

```text
SPECIFICATION Spec
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config PrimedDefinition.cfg PrimedDefinition.tla
```

IronTLA exits 75:

```text
Error: Primed variable not assigned (line 4)
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config PrimedDefinition.cfg PrimedDefinition` exits 0.

### Variants

Each row gives the definitions that replace those of the reproduction. A definition that a row does
not give is `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` or `Spec == Init /\ [][Next]_x`. The
rows are the regression tests `irontla-046-*`.

| Definitions | TLC | IronTLA `v1.0.11` | IronTLA `v1.1.1` |
| --- | --- | --- | --- |
| `Y == x`, `Next == x < 2 /\ Y' = x + 1` | 0 | 75 | 75 |
| `Y == x`, `Next == x < 2 /\ Y' \in {x + 1}` | 0 | 75 | 75 |
| `Y == x`, `Inv == ENABLED (Y' = x)` | 0 | 75 | 75 |
| `Next == x < 2 /\ (LET y == x IN y)' \in {x + 1}` | 0 | 75 | 75 |
| `Y == x`, `Next == x < 2 /\ x' = x + 1 /\ Y' = x + 1` | 0 | 0 | 0 |
| `Next == x < 2 /\ (LET y == x IN y)' = x + 1` | 0 | 75 | 0 |
| `Next == x < 2 /\ (x)' = x + 1` | 0 | 0 | 0 |

## Expected behavior

IronTLA should resolve the definition and assign `x'`.

## Impact

IronTLA rejects models that TLC checks. Naming a part of the state by a definition and priming it
is common, such as `vars'` or an abstract view of the state.

## Resolution

IronTLA fixed this in
[`7dd13197`](https://github.com/miolini/irontla/commit/7dd13197c69c60901fd8911d5651b8e6de664d24),
released as `v1.1.2`. `v1.1.1` still fails tests of this finding and `v1.1.2` passes them.
`checkers/irontla` pins `v1.3.1` (miolini/irontla `53fe8412fc72f93b763bebebd84693fbb347cb7e`).

Rechecked on 2026-12-25 with `v1.3.1`, the static x86-64 build of `make irontla-build` run on
x86_64 Linux, against TLC `cc8aa01` (tlaplus/tlaplus `cc8aa015febd8504d74f19b475da489848af9de9`,
tla2tools 2026-12-24): the reproduction and every variant row give TLC's exit status.
FuzzTLA `b7b4710c`.
