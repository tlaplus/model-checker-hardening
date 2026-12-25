---
state: closed
labels: [irontla]
---

# IronTLA cannot evaluate a labelled application of a `LET` operator

## Summary

IronTLA `v1.0.11` cannot evaluate `L :: F(x)` if `F` is an operator with parameters that a `LET`
defines. It stops with exit 75 and prints only "Failed to evaluate invariant.", "Failed to evaluate
initial states." or "Failed to evaluate next states.", or no message at all if the application is
inside a set or under a quantifier. TLC and the six other generic checkers evaluate all rows.

`v1.0.1` works, except for the label with a parameter ([`irontla-004`](irontla-004.md)), so the
defect is a regression. A label works before an operator of the module, an operator without
parameters, a larger expression that contains the application, the whole `LET`, and an action.

Observed with IronTLA `v1.0.11` (miolini/irontla `7895464e6f9dfe5fe926a0d4d2037859cd41e2f2`, the
head of `main` on 2026-12-21 and the version that `checkers/irontla` pins) and `v1.0.1`
(`99ab9899513f99fb6b4868e0c9e349e5951b3c3d`, the version of corpus117-irontla), as static x86-64
builds of `make irontla-build` (LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers
1 -deadlock`. No miolini/irontla issue covers it on 2026-12-22. The reference is TLC `7c00e6c`
(tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `cfccf7a4`.

## Reproduction

`LabelledLetOperator.tla`:

```tla
---- MODULE LabelledLetOperator ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == LET F(a) == a < 5 IN L :: F(x)
====
```

`LabelledLetOperator.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config LabelledLetOperator.cfg LabelledLetOperator.tla
```

IronTLA exits 75:

```text
Error: Failed to evaluate invariant.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config LabelledLetOperator.cfg
LabelledLetOperator` exits 0:

```text
Model checking completed. No error has been found.
```

### Variants

Each row gives the definitions that differ from the module above. The rows are the regression tests
`irontla-039-*`.

| Definitions | TLC | IronTLA `v1.0.1` | IronTLA `v1.0.11` |
| --- | --- | --- | --- |
| `Inv == LET F(a) == a < 5 IN L :: F(x)` | 0 | 0 | 75, error |
| `Inv == LET F(a) == a < 5 IN L :: (F(x))` | 0 | 0 | 75, error |
| `Inv == LET F(a) == a < 5 IN L :: M :: F(x)` | 0 | 0 | 75, error |
| `Inv == LET F(a) == a < 5 IN \E i \in {1} : L(i) :: F(i)` | 0 | 150, rejected | 75, error |
| `Inv == LET F(a) == a IN {L :: F(1)} = {1}` | 0 | 0 | 75, error |
| `Inv == LET F(a) == a < 5 G(b) == L :: F(b) IN G(x)` | 0 | 0 | 75, error |
| `Init == x \in (LET F(a) == {0} IN L :: F(1))` | 0 | 0 | 75, error |
| `Next == x < 2 /\ x' = (LET F(a) == x + a IN L :: F(1))` | 0 | 0 | 75, error |
| `Prop == <>(LET F(a) == x = a IN L :: F(9))` | 13, violated | 13, violated | 75, error |
| `Inv == LET F(a) == a < 5 IN L :: (F(x) /\ TRUE)` | 0 | 0 | 0 |
| `Inv == LET F == x < 5 IN L :: F` | 0 | 0 | 0 |
| `Inv == L :: LET F(a) == a < 5 IN F(x)` | 0 | 0 | 0 |
| `Inv == L :: P(x)`, `P(a) == a < 5` | 0 | 0 | 0 |
| `Next == LET A(n) == x < 2 /\ x' = x + n IN L :: A(1)` | 0 | 0 | 0 |

### Rows at `v1.1.1`

Checked on 2026-12-23 with `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`),
the static x86-64 build of `make irontla-build` run on aarch64 Linux, against TLC `7c00e6c`;
FuzzTLA `53997db1`. `v1.1.0` gives TLC's result on the rows above. A labelled application of a
temporal `LET` operator still fails with "Undefined operator":

| Definitions | TLC | IronTLA `v1.0.11` | IronTLA `v1.1.1` |
| --- | --- | --- | --- |
| `Prop == LET F(a) == [](x < a) IN L :: F(9)` | 0 | 75 | 75 |
| `Prop == LET F(a) == <>(x = a) IN L :: F(9)` | 13 | 75 | 75 |

The rows are the regression tests `irontla-039-v15` to `irontla-039-v16`. They use `EXTENDS
Integers, Sequences, FiniteSets`, and `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` and `Spec ==
Init /\ [][Next]_x` where a row does not define them.

## Expected behavior

IronTLA should ignore the label, and name the expression whenever an evaluation fails.

## Impact

IronTLA rejects a model that TLC checks, without a hint at the cause. In corpus117-irontla, 10
entries stop on `v1.0.11` with such a message and no reason. On 9 of them TLC stops as well, for
another reason, so the verdicts agree and the defect is hidden; the reduction of `dec38f84` showed
it.

## Resolution

IronTLA fixed this in
[`7dd13197`](https://github.com/miolini/irontla/commit/7dd13197c69c60901fd8911d5651b8e6de664d24),
released as `v1.1.2`. `v1.1.1` still fails tests of this finding and `v1.1.2` passes them.
`checkers/irontla` pins `v1.3.1` (miolini/irontla `53fe8412fc72f93b763bebebd84693fbb347cb7e`).

Rechecked on 2026-12-25 with `v1.3.1`, the static x86-64 build of `make irontla-build` run on
x86_64 Linux, against TLC `cc8aa01` (tlaplus/tlaplus `cc8aa015febd8504d74f19b475da489848af9de9`,
tla2tools 2026-12-24): the reproduction and every variant row give TLC's exit status.
FuzzTLA `b7b4710c`.
