---
state: closed
labels: [irontla]
---

# IronTLA evaluates every disjunct of a state-level disjunction in `Init` and `Next`

## Summary

A disjunction in the initial predicate or the next-state action splits the search only when its
disjuncts assign variables. A disjunction of state-level formulas, such as `TRUE \/ P`, is a
Boolean condition: TLC evaluates it from left to right and stops at the first true disjunct, so
an error in `P` is never reached. IronTLA evaluates every disjunct in `Init` and `Next` and stops
with the first error among them, exit 75. In an invariant it stops at the first true disjunct,
as TLC does. Recursive operators written as `base \/ step` are affected: `SetAllPositive(S) ==
S = {} \/ (LET x == Any(S) IN ...)` of the recursion library evaluates `Any({})`, a `CHOOSE`
without a witness, when it is used in `Next`.

Observed with IronTLA `5b91dac` (miolini/irontla `5b91dac5f619cbd7f8817953617c332ed7201331`,
v0.17.1, 2026-12-09) in corpus105-irontla, as the static x86-64 build of `make irontla-build`
(LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1 -deadlock`. The head of
`main`, `8909a10` (2026-12-10), changes only `README.md` and `PROGRESS.md`. The reference is TLC
`308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on
OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `91a90292`. No issue
of miolini/irontla covers it on 2026-12-11.

Partly fixed in [`v1.0.11`](https://github.com/miolini/irontla/releases/tag/v1.0.11) (`7895464e`),
checked against TLC `7c00e6c` on 2026-12-22. A disjunction written directly in `Next` now stops at
the first true disjunct. It is still evaluated whole in `Init`, as in `x = 0 /\ (TRUE \/ <<1>>[2]
= 1)`, and in a recursive operator used in `Next`, as in the reproduction, both with exit 75.

## Reproduction

`ActionDisjunction.tla`:

```tla
---- MODULE ActionDisjunction ----
EXTENDS Integers, Sequences
VARIABLE x
RECURSIVE AllPositive(_)
AllPositive(S) == S = {} \/ (LET y == CHOOSE e \in S : TRUE IN y > 0 /\ AllPositive(S \ {y}))
Init == x = 0
Next == x < 2 /\ x' = x + 1 /\ AllPositive({1, 2})
Inv == TRUE
====
```

`ActionDisjunction.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config ActionDisjunction.cfg ActionDisjunction.tla
```

IronTLA exits 75:

```text
Error: CHOOSE failed to find value (line 5)
Error: Failed to evaluate next states.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config ActionDisjunction.cfg ActionDisjunction`
reports "Model checking completed. No error has been found." and exits 0.

### Variants

| Definitions | TLC | IronTLA |
| --- | --- | --- |
| `Next == x < 2 /\ x' = x + 1 /\ (TRUE \/ <<1>>[2] = 1)` | 0 | 75, "Function applied off-dom" |
| `Init == x = 0 /\ (TRUE \/ <<1>>[2] = 1)` | 0 | 75, "Function applied off-dom" |
| `Inv == TRUE \/ <<1>>[2] = 1` | 0 | 0 |
| `Inv == AllPositive({1, 2})` | 0 | 0 |
| `Next == x < 2 /\ x' = x + 1 /\ AllPositive({1, 2})` | 0 | 75, "CHOOSE failed to find value" |

### Rows at `v1.1.1`

Checked on 2026-12-23 with `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`),
the static x86-64 build of `make irontla-build` run on aarch64 Linux, against TLC `7c00e6c`;
FuzzTLA `53997db1`. `v1.1.0` gives TLC's result on the rows above. A disjunction over the values of
`\E` is still evaluated completely:

| Definitions | TLC | IronTLA `v1.0.11` | IronTLA `v1.1.1` |
| --- | --- | --- | --- |
| `Next == x < 2 /\ x' = x + 1 /\ \E i \in {0, 1} : (i = 0 \/ <<1>>[2] = i)` | 0 | 75 | 75 |
| `Init == x = 0 /\ (\E i \in {1, 2} : <<1>>[i] = 1)` | 0 | 75 | 75 |

The rows are the regression tests `irontla-010-v6` to `irontla-010-v7`. They use `EXTENDS Integers,
Sequences, FiniteSets`, and `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` and `Spec == Init /\
[][Next]_x` where a row does not define them.

## Expected behavior

IronTLA should evaluate a disjunction whose disjuncts assign no variable as a Boolean formula
from left to right, as it does in invariants and as TLC does in actions.

## Impact

In corpus105-irontla, `1897365b` stops IronTLA where TLC passes: its `Next` has the conjunct
`Head(<<TRUE, FALSE>>) \/ SetAllPositive({} \union { 1, 2, 3 })`, and IronTLA reports "CHOOSE
failed to find value" at `Any` in `RecursionTLC.tla`. A recursion operator with a disjunction,
`SetAllPositive` or `SeqIsSorted`, occurs in 12 of the 40 deviations that were not attributed to
one class. Specifications that call such a recursive operator from an action fail in IronTLA
whenever the recursion reaches its base case.

## Resolution

IronTLA fixed this in
[`d40b1de8`](https://github.com/miolini/irontla/commit/d40b1de87aa0e52a0635c88d6cf5744df8da72de),
released as `v1.1.3`. `v1.1.2` still fails tests of this finding and `v1.1.3` passes them.
`checkers/irontla` pins `v1.3.1` (miolini/irontla `53fe8412fc72f93b763bebebd84693fbb347cb7e`).

Rechecked on 2026-12-25 with `v1.3.1`, the static x86-64 build of `make irontla-build` run on
x86_64 Linux, against TLC `cc8aa01` (tlaplus/tlaplus `cc8aa015febd8504d74f19b475da489848af9de9`,
tla2tools 2026-12-24): the reproduction and every variant row give TLC's exit status.
FuzzTLA `b7b4710c`.
