---
state: closed
labels: [irontla]
---

# IronTLA evaluates parts of a fairness condition that TLC never needs

## Summary

TLC evaluates the subscript `v` of `<<A>>_v` only for a step that satisfies `A`, evaluates `A` only
for a step that changes `v`, and does not evaluate the fairness of the specification at all when
the properties have no liveness part. IronTLA evaluates these parts and stops on their errors, exit
75.

This is a regression, of `v1.1.0` in rows 1, 2 and 6 to 8 and of `v1.1.1` in rows 3 to 5: `v1.0.11`
ignored such errors everywhere, also where TLC reports them ([`irontla-034`](irontla-034.md)).
[`tlx-029`](../tlx/tlx-029.md) and [`tla-rs-008`](../tla-rs/tla-rs-008.md) are the defect for the
subscript, [`everystate-003`](../everystate/everystate-003.md) was the one for a step that leaves
`v` unchanged.

Observed with IronTLA `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`, the
head of `main` on 2026-12-23), the version that `checkers/irontla` pins, as a static x86-64 build
of `make irontla-build` (LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1
-deadlock`, and compared with `v1.0.11` (`7895464e6f9dfe5fe926a0d4d2037859cd41e2f2`). No
miolini/irontla issue found on 2026-12-23 covers it. The reference is TLC `7c00e6c`
(tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `53997db1`.

## Reproduction

`UnneededFairness.tla`:

```tla
---- MODULE UnneededFairness ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == WF_(<<10, 20>>[x + 3])(FALSE)
====
```

`UnneededFairness.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config UnneededFairness.cfg UnneededFairness.tla
```

IronTLA exits 75:

```text
Error: Function applied off-dom (line 7)
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config UnneededFairness.cfg UnneededFairness` exits 0.

### Variants

Each row gives the definitions that replace those of the reproduction. A definition that a row does
not give is `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` or `Spec == Init /\ [][Next]_x`. The
rows are the regression tests `irontla-043-*`.

| Definitions | TLC | IronTLA `v1.0.11` | IronTLA `v1.1.1` |
| --- | --- | --- | --- |
| `Prop == WF_(<<10, 20>>[x + 3])(FALSE)` | 0 | 0 | 75 |
| `Prop == WF_(Head(<<>>))(x' = 9 /\ x > 5)` | 0 | 0 | 75 |
| `Spec == Init /\ [][Next]_x /\ WF_x(<<1>>[x + 1] = 1 /\ x' = x + 1)`, `Prop == x >= 0` | 0 | 0 | 75 |
| `Spec == Init /\ [][Next]_x /\ WF_x(<<1>>[x + 1] = 1 /\ x' = x + 1)`, `Prop == [](x >= 0)` | 0 | 0 | 75 |
| `Spec == Init /\ [][Next]_x /\ SF_x(Head(<<>>) = 1)`, `Prop == [][x' > x]_x` | 0 | 0 | 75 |
| `Inv == ~ENABLED <<FALSE>>_(<<10>>[2])` | 0 | 0 | 75 |
| `Next == UNCHANGED x`, `Prop == []<><<CASE x = 1 -> FALSE>>_x` | 13 | 13 | 75 |
| `Spec == Init /\ [][Next]_x /\ WF_(Head(<<>>))(FALSE)`, `Prop == <>(x = 2)` | 13 | 0 | 75 |
| `Spec == Init /\ [][Next]_x /\ WF_x(<<1>>[x + 1] = 1 /\ x' = x + 1)`, `Inv == x >= 0` | 0 | 0 | 0 |

## Expected behavior

IronTLA should evaluate `<<A>>_v` in TLC's order, and the fairness conditions only for a liveness
property.

## Impact

IronTLA rejects models that TLC checks. A specification with fairness and only safety properties is
a usual case.

## Resolution

IronTLA fixed this in
[`7dd13197`](https://github.com/miolini/irontla/commit/7dd13197c69c60901fd8911d5651b8e6de664d24),
released as `v1.1.2`. `v1.1.1` still fails tests of this finding and `v1.1.2` passes them.
`checkers/irontla` pins `v1.3.1` (miolini/irontla `53fe8412fc72f93b763bebebd84693fbb347cb7e`).

Rechecked on 2026-12-25 with `v1.3.1`, the static x86-64 build of `make irontla-build` run on
x86_64 Linux, against TLC `cc8aa01` (tlaplus/tlaplus `cc8aa015febd8504d74f19b475da489848af9de9`,
tla2tools 2026-12-24): the reproduction and every variant row give TLC's exit status.
FuzzTLA `b7b4710c`.
