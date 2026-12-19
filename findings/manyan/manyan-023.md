---
state: closed
labels: [manyan]
---

# Manyan skips a later disjunct of a guard in `Next` when a following guard is false, where TLC evaluates every disjunct

## Summary

While TLC computes the successors of a state, it treats a disjunction in the next-state action
as a branch point: it evaluates the rest of the action once for every disjunct, also the
disjunctions in the bodies of the operators that the action applies. An evaluation error in a
disjunct after a true one therefore stops TLC with exit 75, even when a later conjunct disables
the action in every branch.

Manyan follows TLC in this unless a conjunct after the disjunction, and before the first conjunct
that mentions a primed variable, is false. Then Manyan evaluates the disjunction as a Boolean,
stops at its first true disjunct, finds the action disabled, and moves on without the error. In
`(x = 0 \/ <<1>>[2] = 1) /\ x = 7 /\ x' = x + 1`, TLC stops on `<<1>>[2]`, Manyan passes. With
the false conjunct after the primed one, or with the first disjunct false, Manyan reports TLC's
error. A recursive operator of the form `base \/ step`, such as the recursion library's `SeqIsSorted(s)
== Len(s) <= 1 \/ (s[1] <= s[2] /\ SeqIsSorted(Tail(s)))`, applied in such a guard, then gives no
error in Manyan.

This is the TLC behaviour that [`ttla-004`](../ttla/ttla-004.md) and
[`warpspec-012`](../warpspec/warpspec-012.md) miss for a `RECURSIVE` operator; Manyan follows TLC
on every row of `ttla-004`, and differs only through the false guard.

Observed with Manyan `v0.27.0` (soasme/manyan `faa057ba01223cb2b23511bc136f6e598b12036e`,
2026-12-14), the version that corpus114-manyan runs as an x86-64 build, and rerun on aarch64
builds of `make manyan-build`. It reproduces on soasme/manyan
`5d72daf440032b6fea2c8f77c6d95f052051da62` (version 0.30.0, the head of `main` on 2026-12-18).
No soasme/manyan issue covers it on 2026-12-18. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1.
Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `b5e72e3a`.

Fixed in [Manyan v0.30.1](https://github.com/soasme/manyan/releases/tag/v0.30.1), by
`79d1941`.

## Reproduction

`GuardDisjunct.tla`:

```tla
---- MODULE GuardDisjunct ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == (x = 0 \/ <<1>>[2] = 1) /\ x = 7 /\ x' = x + 1
====
```

`GuardDisjunct.cfg`:

```text
INIT Init
NEXT Next
```

```sh
manyan -workers 1 -deadlock -config GuardDisjunct.cfg GuardDisjunct.tla
```

Manyan exits 0:

```text
Finished computing initial states: 1 distinct state generated.
Model checking completed. No error has been found.
1 states generated, 1 distinct states found, 0 states left on queue.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config GuardDisjunct.cfg GuardDisjunct`
exits 75:

```text
Error: TLC threw an unexpected exception.
...
: Attempted to access index 2 of tuple
<<1>>
which is out of bounds.
```

### Variants

Each row is the body of `Next ==` in the module above; the rows with `Sorted` add `RECURSIVE
Sorted(_)` and `Sorted(s) == Len(s) <= 1 \/ (s[1] <= s[2] /\ Sorted(Tail(s)))`. "Error" is the
tuple-index error, exit 75; the result is the same on `v0.27.0` and `5d72daf`.

| `Next` | TLC | Manyan |
| --- | --- | --- |
| `(x = 0 \/ <<1>>[2] = 1) /\ x = 7 /\ x' = x + 1` | error | 0 |
| `(TRUE \/ <<1>>[2] = 1) /\ FALSE /\ x' = x + 1` | error | 0 |
| `Sorted(<<1>>) /\ x = 7 /\ x' = x + 1` | error | 0 |
| `(x = 0 \/ <<1>>[2] = 1) /\ x' = x + 1` | error | error |
| `(x = 0 \/ <<1>>[2] = 1) /\ x' = x + 1 /\ x = 7` | error | error |
| `(x = 0 \/ <<1>>[2] = 1) /\ (x = 7 /\ x' = x + 1)` | error | error |
| `(x = 7 \/ <<1>>[2] = 1) /\ x = 7 /\ x' = x + 1` | error | error |
| `<<1>>[2] = 1 /\ x = 7 /\ x' = x + 1` | error | error |
| `IF x = 0 \/ <<1>>[2] = 1 THEN x = 7 /\ x' = x + 1 ELSE FALSE` | 0 | 0 |

The last row is the control: TLC evaluates the condition of an `IF` as a Boolean, so it stops at
the first true disjunct there too.

TLC's code, at `7c00e6c`: `Tool.java:1202-1210`, `OPCODE_cl` and `OPCODE_land` in
`getNextStatesApplSwitch`, push the later conjuncts onto the action item list and continue with
the first; `Tool.java:1211-1231`, `OPCODE_dl` and `OPCODE_lor`, call `getNextStates` for every
disjunct with that list, so the later conjuncts are evaluated per branch, after the disjunct.

## Expected behavior

Manyan should evaluate the disjuncts of an action in TLC's order, and report TLC's error. A
pre-check that finds the action disabled should not skip an evaluation that TLC performs.

## Impact

In corpus114-manyan, 2 of the 71 aggregator deviations at 374,550 entries: TLC exited 75 and
Manyan passed. Both apply the recursion library's `SeqIsSorted` to `<<1, 2, 3>>` in `Next`,
directly (`20d39c64`) or through a variable (`ffae912c`), followed by a `LET` conjunct that is
false before the first primed one; in `20d39c64` it is a fold over `<<<<"1">>, <<"2">>,
<<"3">>>>` whose operator returns its accumulator, `FALSE`. TLC fails on `s[2]` with `s = <<3>>`.
With that conjunct replaced by `TRUE`, Manyan reports TLC's error on both.

In the finished campaign, 1,001,101 entries, 3 more aggregator deviations have this shape:
`047a3f4f`, `3cbf010a` and `9bc3bb02`, where TLC fails and Manyan `v0.27.0` passes or reports
a violation. All 3 give TLC's exit status from `79d1941` on.

## Resolution

Manyan fixed this in
[`79d1941`](https://github.com/soasme/manyan/commit/79d1941cbb2f7d94b61c4740540782c10c6a9f28), "A
guard after a choice is the generator's, not the pre-check's" (2026-12-19), first released in
[v0.30.1](https://github.com/soasme/manyan/releases/tag/v0.30.1): Manyan now evaluates a guard that
follows a disjunction for each branch, as TLC does. The `v0.30.1` changelog names this finding.

Rechecked on 2026-12-19 by building every code commit between soasme/manyan `5d72daf` and `2b31769`
(`v0.30.1`): the reproduction gives TLC's exit status from `79d1941` on and Manyan's earlier result
on its parent, and soasme/manyan `29cd986` gives TLC's exit status on the variant rows rerun.
