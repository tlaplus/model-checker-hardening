---
state: closed
labels: [ttla]
---

# ttla computes every successor of a state before it checks one, so an error in a later disjunct hides an invariant violation

## Summary

TLC with one worker checks the invariants on each successor as soon as it computes it, while it
goes through the disjuncts of the next-state action and the values of its `\E` parameters in
order. When an earlier successor violates an invariant, TLC reports the violation, exit 12, and
never evaluates the later disjuncts. ttla first computes all successors of a state and only then
checks them, so an evaluation error in a later disjunct or for a later parameter value stops it
with exit 75. When the error comes first, both report it; an error in an invariant and a
violation among the successors of one state are reported in TLC's order by both.
[`warpspec-005`](../warpspec/warpspec-005.md) describes the same order in WarpSpec `3ba4f18`.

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

`SuccessorOrder.tla`:

```tla
---- MODULE SuccessorOrder ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == (x' = x + 1) \/ (x' = <<>>[1])
Inv == x < 1
====
```

`SuccessorOrder.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
ttla -workers 1 -deadlock -config SuccessorOrder.cfg SuccessorOrder.tla
```

ttla exits 75:

```text
Error: Attempted to apply tuple
<<>>
to integer 1 which is out of domain.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config SuccessorOrder.cfg SuccessorOrder`
exits 12 with "Error: Invariant Inv is violated." in the state `x = 1`.

### Variants

Each row replaces `Next`, or `Inv` where it says so, in the module above.

| Change | TLC | ttla |
| --- | --- | --- |
| `Next == (x' = x + 1) \/ (x' = <<>>[1])` | 12, `Inv` violated | 75, error |
| `Next == \E i \in {1, 2} : x' = IF i = 1 THEN x + 1 ELSE <<>>[1]` | 12, `Inv` violated | 75, error |
| `Next == (x' = <<>>[1]) \/ (x' = x + 1)` | 75, error | 75, error |
| `Next == \E i \in {1, 2} : x' = IF i = 2 THEN x + 1 ELSE <<>>[1]` | 75, error | 75, error |
| `Next == x' \in {x + 1, 5}`, `Inv == IF x = 5 THEN <<>>[1] = 1 ELSE x < 1` | 12, `Inv` violated | 12, `Inv` violated |

## Expected behavior

ttla should check each successor before it computes the next one, as TLC does with one worker,
or document which of a violation and an error it reports first.

## Impact

In corpus105-ttla, 19 of the 437 aggregator deviations: TLC reports a violation, of an
invariant (17) or of a property (2), with a trace one state longer than the one with which ttla
reports an error in the next-state action. An example is `2174db2c`, where ttla stops on
`<<>>[1]` in `Next`. More of the 94 deviations that were not attributed show ttla failing where
TLC reports a violation at the same depth; their order of states was not compared.

## Resolution

ttla fixed this in
[`b0cd45b`](https://github.com/voiys/tiger-tla/commit/b0cd45b0318410a6557ed30596ab2a9a46f65c8c),
"fix(conformance,ci): resolve FuzzTLA findings, CI regressions, and add --perf-report", released in
`v0.12.1` (`21b9ac6f0030e3a14edbbe885f3fce9e6a54294b`), which [PR
#542](https://github.com/tlaplus/model-checker-hardening/pull/542) pins. Its parent `9ce8731` still
exits 75 on the reproduction and the second variant row, and `b0cd45b` exits 12 on them, as TLC
does. Both were built with `zig build -Doptimize=safe`, Zig 0.17.1, on aarch64 Linux.

Rechecked on 2026-12-15 with ttla `v0.12.1` against TLC `3ebc60c` (tlaplus/tlaplus
`3ebc60cede06482dd9cd5e5718c759a0d95cea3d`, tla2tools 2026-12-12) on OpenJDK 25.0.5.1, with
`-workers 1 -deadlock`: the reproduction and every variant row give TLC's exit status. In
corpus105-ttla, `2174db2c` now exits 12, as TLC `308bdb6` does; the campaign's `a4fd43b` exits 75.
FuzzTLA `12142110`.
