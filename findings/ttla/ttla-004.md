---
state: closed
labels: [ttla]
---

# ttla stops at the first true disjunct of a `RECURSIVE` operator in an action, where TLC evaluates every disjunct

## Summary

While TLC computes the successors of a state, it treats a disjunction in the next-state action
as a branch point and evaluates every disjunct, as long as some primed variable is still
unassigned; this includes the disjunctions in the bodies of the operators that the action
applies. An evaluation error in a disjunct after a true one therefore stops TLC with exit 75.
Once every variable is assigned, TLC evaluates a disjunction from left to right and stops at
the first true disjunct. ttla follows TLC for a non-`RECURSIVE` operator, but evaluates the body
of a `RECURSIVE` operator as a Boolean expression and stops at its first true disjunct. A
recursive operator of the form `base \/ step`, such as `Len(s) <= 1 \/ (s[1] <= s[2] /\
Sorted(Tail(s)))`, then gives no error in ttla, and ttla passes or reports a later violation
where TLC stops with the error.

Observed with ttla `a4fd43b` (voiys/tiger-tla `a4fd43b011305afabdc19df20d3a16766910273b`,
v0.10.1, 2026-12-10) in corpus105-ttla, run with `-workers 1 -deadlock`, as the x86-64 binary of
the campaign and as the aarch64 build of `make ttla-build`. The head of `main`, `402143f`
(2026-12-10), changes only documentation, benchmarks, packaging and the agent skill text. The
reference is TLC `308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`,
tla2tools 2026-12-11) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved.
FuzzTLA `af44a4bc`. No issue of voiys/tiger-tla covers it on 2026-12-11.

Fixed in ttla by `b0cd45b`, released in `v0.12.1`, which gives TLC's exit status on the reproduction
and every variant row.

## Reproduction

`RecursiveDisjunct.tla`:

```tla
---- MODULE RecursiveDisjunct ----
EXTENDS Integers, Sequences
VARIABLES x, y
RECURSIVE Sorted(_)
Sorted(s) == Len(s) <= 1 \/ (s[1] <= s[2] /\ Sorted(Tail(s)))
Init == x = 0 /\ y = 0
Next == x < 2 /\ Sorted(<<1>>) /\ x' = x + 1 /\ y' = y
Inv == TRUE
====
```

`RecursiveDisjunct.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
ttla -workers 1 -deadlock -config RecursiveDisjunct.cfg RecursiveDisjunct.tla
```

ttla exits 0 after 3 states. `java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config
RecursiveDisjunct.cfg RecursiveDisjunct` exits 75:

```text
Error: TLC threw an unexpected exception.
...
: Attempted to access index 2 of tuple
<<1>>
which is out of bounds.
```

### Variants

Each row replaces `Next`, or `Inv` where it says so, in the module above. `NotRec(s) == Len(s)
<= 1 \/ s[1] <= s[2]` is the same disjunction without recursion.

| Change | TLC | ttla |
| --- | --- | --- |
| `Next == x < 2 /\ Sorted(<<1>>) /\ x' = x + 1 /\ y' = y` | 75 | 0 |
| `Next == x < 2 /\ Sorted(<<1, 2>>) /\ x' = x + 1 /\ y' = y` | 75 | 0 |
| `Next == x < 2 /\ x' = x + 1 /\ Sorted(<<1>>) /\ y' = y` | 75 | 0 |
| `Next == x < 2 /\ NotRec(<<1>>) /\ x' = x + 1 /\ y' = y` | 75 | 75 |
| `Next == x < 2 /\ x' = x + 1 /\ y' = y /\ Sorted(<<1>>)` | 0 | 0 |
| `Inv == Sorted(<<1>>)` with `Next == x < 2 /\ x' = x + 1 /\ y' = y` | 0 | 0 |

## Expected behavior

ttla should evaluate the body of a `RECURSIVE` operator in an action as it evaluates the body of
any other operator, every disjunct while a variable is unassigned, as TLC does; or document that
it differs from TLC there.

## Impact

In corpus105-ttla, 41 of the 437 aggregator deviations: TLC stops with the error and ttla
passes (31) or reports a violation that TLC does not reach (10). Every one applies an operator
of the recursion library in `Next`: `SeqIsSorted`, `SetAllPositive`, whose `S = {} \/ (LET x ==
Any(S) IN ...)` evaluates `Any({})`, a `CHOOSE` without a witness, and `SeqEvenLength`. An
example is `e4a47034`, `Next == step < 5 /\ SeqIsSorted(<<1, 2, 3>>) /\ Act5(var0) /\ step' =
step + 1`. [`irontla-010`](../irontla/irontla-010.md) is the opposite difference in IronTLA,
which evaluates every disjunct also where TLC stops at the first true one.

## Resolution

ttla fixed this in
[`b0cd45b`](https://github.com/voiys/tiger-tla/commit/b0cd45b0318410a6557ed30596ab2a9a46f65c8c),
"fix(conformance,ci): resolve FuzzTLA findings, CI regressions, and add --perf-report", released in
`v0.12.1` (`21b9ac6f0030e3a14edbbe885f3fce9e6a54294b`), which [PR
#542](https://github.com/tlaplus/model-checker-hardening/pull/542) pins. Its parent `9ce8731` still
exits 0 on the reproduction and the first three variant rows, and `b0cd45b` exits 75 on them, as TLC
does. Both were built with `zig build -Doptimize=safe`, Zig 0.17.1, on aarch64 Linux.

Rechecked on 2026-12-15 with ttla `v0.12.1` against TLC `3ebc60c` (tlaplus/tlaplus
`3ebc60cede06482dd9cd5e5718c759a0d95cea3d`, tla2tools 2026-12-12) on OpenJDK 25.0.5.1, with
`-workers 1 -deadlock`: the reproduction and every variant row give TLC's exit status. In
corpus105-ttla, `e4a47034` now exits 75, as TLC `308bdb6` does; the campaign's `a4fd43b` exits 0.
FuzzTLA `12142110`.
