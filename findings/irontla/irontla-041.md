---
state: closed
labels: [irontla]
---

# IronTLA evaluates an `ASSUME` that is not constant-level instead of rejecting it

## Summary

TLA+ requires the formula of an `ASSUME` to be constant-level. SANY rejects one that mentions a
variable, a primed variable or a temporal operator, and TLC exits 150 before it checks anything.
IronTLA evaluates the assumption instead. If the evaluation needs no variable, as in `TRUE \/ x =
0`, the model is checked and passes, exit 0. Otherwise IronTLA reports that the assumption fails or
cannot be evaluated, exit 10.

The same defect in tla-rs is a known upstream issue, fabracht/tla-rs#328. Manyan, tlx and WarpSpec
reject the module as TLC does. [`everystate-017`](../everystate/everystate-017.md) and
[`ttla-029`](../ttla/ttla-029.md) are the same defect.

Observed with IronTLA `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`, the
head of `main` on 2026-12-23), the version that `checkers/irontla` pins, as a static x86-64 build
of `make irontla-build` (LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1
-deadlock`, and compared with `v1.0.11` (`7895464e6f9dfe5fe926a0d4d2037859cd41e2f2`). No
miolini/irontla issue found on 2026-12-23 covers it. The reference is TLC `7c00e6c`
(tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `53997db1`.

## Reproduction

`NonconstantAssume.tla`:

```tla
---- MODULE NonconstantAssume ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
ASSUME TRUE \/ x = 0
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
====
```

`NonconstantAssume.cfg`:

```text
SPECIFICATION Spec
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config NonconstantAssume.cfg NonconstantAssume.tla
```

IronTLA exits 0.

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config NonconstantAssume.cfg NonconstantAssume` exits 150:

```text
Semantic errors: *** Errors: 1
```

### Variants

Each row gives the definitions that replace those of the reproduction. A definition that a row does
not give is `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` or `Spec == Init /\ [][Next]_x`. The
rows are the regression tests `irontla-041-*`.

| Definitions | TLC | IronTLA `v1.0.11` | IronTLA `v1.1.1` |
| --- | --- | --- | --- |
| `ASSUME TRUE \/ x = 0` | 150 | 0 | 0 |
| `ASSUME x = 0 \/ TRUE` | 150 | 10 | 10 |
| `ASSUME x = 0` | 150 | 10 | 10 |
| `ASSUME x' = x' \/ TRUE` | 150 | 10 | 10 |
| `ASSUME []TRUE` | 150 | 10 | 10 |
| `Q == x >= 0`, `ASSUME TRUE \/ Q` | 150 | 0 | 0 |
| `ASSUME \A q \in {} : x = q` | 150 | 0 | 0 |
| `ASSUME ENABLED Next` | 150 | 10 | 10 |
| `A(v) == TRUE`, `ASSUME A(x)` | 0 | 0 | 0 |

## Expected behavior

IronTLA should check the level of each assumption and reject a module whose assumption is not
constant-level, exit 150.

## Impact

IronTLA accepts a specification that SANY rejects. An assumption about a variable is a mistake of
the author, which stays hidden when the evaluation happens to need no variable.

## Resolution

IronTLA fixed this in
[`7dd13197`](https://github.com/miolini/irontla/commit/7dd13197c69c60901fd8911d5651b8e6de664d24),
released as `v1.1.2`. `v1.1.1` still fails tests of this finding and `v1.1.2` passes them.
`checkers/irontla` pins `v1.3.1` (miolini/irontla `53fe8412fc72f93b763bebebd84693fbb347cb7e`).

Rechecked on 2026-12-25 with `v1.3.1`, the static x86-64 build of `make irontla-build` run on
x86_64 Linux, against TLC `cc8aa01` (tlaplus/tlaplus `cc8aa015febd8504d74f19b475da489848af9de9`,
tla2tools 2026-12-24): the reproduction and every variant row give TLC's exit status.
FuzzTLA `b7b4710c`.
