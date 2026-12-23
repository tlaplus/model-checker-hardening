---
state: closed
labels: [warpspec]
---

# WarpSpec's compiled pipeline stops at the first true disjunct of a `RECURSIVE` operator in an action, where TLC evaluates every disjunct

## Summary

While TLC computes the successors of a state, it treats a disjunction in the next-state action
as a branch point and evaluates every disjunct as long as some primed variable is still
unassigned; this includes the disjunctions in the bodies of the operators that the action
applies. An evaluation error in a disjunct after a true one therefore stops TLC with exit 75. A
recursive operator of the form `base \/ step`, such as `AllPos(S) == S = {} \/ (LET e == CHOOSE
y \in S : TRUE IN e > 0 /\ AllPos(S \ {e}))`, reaches `CHOOSE y \in {} : TRUE` this way.

WarpSpec's interpreter follows TLC. Its compiled pipeline, which the GPU runs and the CPU runs
with `--cpu-backend jit` or `rustc`, stops at the first true disjunct of the `RECURSIVE`
operator and passes. The default CPU backend, `auto`, runs both and refuses the model with exit
1 when they disagree ("the two disagree, so the check gives neither"). A GPU run, and a CPU run
with `jit` or `rustc`, therefore passes a specification that TLC stops on. The same disjunction
outside a `RECURSIVE` operator stops all three backends, as TLC.

[`ttla-004`](../ttla/ttla-004.md) is the same difference in ttla, and
[`irontla-010`](../irontla/irontla-010.md) the opposite one in IronTLA.

Observed with WarpSpec v0.4.0 (praveenperera/warpspec
`67b6b00dcc2d50fd059a29d8ca277471787706e9`, 2026-12-11, the head of `master` on 2026-12-13) on
an NVIDIA RTX A4000 in corpus106-warpspec-gpu, and reproduced on aarch64 Linux with the build of
`make warpspec-build` (cargo 1.99.1). The reference is TLC `308bdb6` (tlaplus/tlaplus
`308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `b8386c43`. No issue of praveenperera/warpspec
covers it on 2026-12-13, judged by issue titles.

## Reproduction

`RecursiveDisjunct.tla`:

```tla
---- MODULE RecursiveDisjunct ----
EXTENDS Integers
VARIABLES b, x
RECURSIVE AllPos(_)
AllPos(S) == S = {} \/ (LET e == CHOOSE y \in S : TRUE IN e > 0 /\ AllPos(S \ {e}))
NotRec(S) == S = {} \/ (CHOOSE y \in S : TRUE) > 0
Init == b = TRUE /\ x = 0
Next == x < 2 /\ AllPos(IF b THEN {1} ELSE {2}) /\ x' = x + 1 /\ b' = b
Inv == TRUE
====
```

`RecursiveDisjunct.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
CHECK_DEADLOCK FALSE
```

```sh
warpspec check --cpu --cpu-backend jit --threads 1 RecursiveDisjunct.tla RecursiveDisjunct.cfg
```

WarpSpec exits 0:

```text
warpspec 0.4.0: checking RecursiveDisjunct.tla with RecursiveDisjunct.cfg on the CPU (1 thread) with the Cranelift JIT
Model checking completed. No error has been found.
3 states generated, 3 distinct states found, 0 states left on queue.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -config RecursiveDisjunct.cfg RecursiveDisjunct`
exits 75:

```text
Error: TLC threw an unexpected exception.
...
: Attempted to compute the value of an expression of form
CHOOSE x \in S: P, but no element of S satisfied P.
```

`warpspec check --cpu` (`auto`) exits 1:

```text
warpspec: interpreter declined: it met an evaluation error, which the compiled pipeline reports
warpspec: runner: the interpreter met an evaluation error TLC raises (TLC's exit 75) (Attempted to compute the value of an expression of form CHOOSE x \in S: P, but no element of S satisfied P (S = {})), where the compiled pipeline found `ok`; the two disagree, so the check gives neither
```

### Variants

Each row replaces `Next` in the module above.

| `Next` | TLC | WarpSpec `auto` | WarpSpec `jit` | WarpSpec `rustc` |
| --- | --- | --- | --- | --- |
| `x < 2 /\ AllPos(IF b THEN {1} ELSE {2}) /\ x' = x + 1 /\ b' = b` | 75 | 1 | 0 | 0 |
| `x < 2 /\ NotRec(IF b THEN {} ELSE {2}) /\ x' = x + 1 /\ b' = b` | 75 | 75 | 75 | 75 |
| `x < 2 /\ ((IF b THEN {} ELSE {2}) = {} \/ (CHOOSE y \in (IF b THEN {} ELSE {2}) : TRUE) > 0) /\ x' = x + 1 /\ b' = b` | 75 | 75 | 75 | 75 |
| `x < 2 /\ x' = x + 1 /\ b' = b /\ AllPos(IF b THEN {1} ELSE {2})` | 0 | 0 | 0 | 0 |

With a constant argument, `AllPos({1})`, `jit` refuses the model with exit 1 while it generates
it ("evaluation error: CHOOSE with no element that satisfies it"), and `auto` exits 75. In the
last row every variable is assigned before `AllPos` is evaluated, so TLC stops at the first true
disjunct too.

## Expected behavior

The compiled pipeline should evaluate the body of a `RECURSIVE` operator in an action as the
interpreter and TLC do, every disjunct while a variable is unassigned.

## Impact

In corpus106-warpspec-gpu, one aggregator deviation, `59af288b`: TLC stops with exit 75 and the
GPU passes with 6 distinct states. Its `Next` is `step < 5 /\ SetAllPositive(UNION {{f \in
{IntPow2(...) ^ 1} : var0}, {1, 2, 3}, {1, 2, 3}}) /\ ...`, where `SetAllPositive` is the
`AllPos` above from the recursion library; the set depends on `var0`, so it is not folded at
generation. `jit` passes it with 6 distinct states, and `auto` refuses it.

## Resolution

WarpSpec fixed this between `22207ce` and `c10fd51`; the commit was not determined.
`checkers/warpspec` pins `fef03c7` (praveenperera/warpspec
`fef03c780c096c6319190effdb05e58911f00e65`).

Rechecked on 2026-12-23 with `fef03c7`, built by `make warpspec-build` on aarch64 Linux, against
TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16):
the reproduction and every variant row give TLC's exit status. So do three further operators, one
of them without recursion. FuzzTLA `53997db1`.
