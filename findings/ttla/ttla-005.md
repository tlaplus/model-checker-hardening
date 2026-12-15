---
state: closed
labels: [ttla]
---

# ttla evaluates a property's state predicates after TLC does, so an invariant violation hides an error in the property

## Summary

TLC evaluates the state predicates of a property that it checks by its tableau on each initial
state while it computes the initial states, before it checks the invariants on that state. An
error there stops TLC before it explores any successor. ttla evaluates them later, in two ways:
- on an initial state, it checks the invariants first, so an invariant violated by the initial
  state is reported where TLC reports the error in the property;
- for a predicate `P` under a leads-to that is itself under `<>` or on the left of `~>`, such as
  `<>(P ~> FALSE)` or `(P ~> FALSE) ~> FALSE`, and for the right side of `<>FALSE ~> Q`, it
  evaluates `P` only while checking liveness after the search, or never. An invariant violated
  in a reachable state is then reported instead of the error, or ttla passes.

For `<>P` and `P ~> FALSE`, ttla evaluates `P` on the initial states as TLC does. Where only one
initial state is evaluated before the error, TLC exits 255 instead of 75
([`tlc-026`](../TLC/tlc-026.md)); its error message is the same.

Observed with ttla `a4fd43b` (voiys/tiger-tla `a4fd43b011305afabdc19df20d3a16766910273b`,
v0.10.1, 2026-12-10) in corpus105-ttla, run with `-workers 1 -deadlock`, as the x86-64 binary of
the campaign and as the aarch64 build of `make ttla-build`. The head of `main`, `402143f`
(2026-12-10), changes only documentation, benchmarks, packaging and the agent skill text. The
reference is TLC `308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`,
tla2tools 2026-12-11) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved.
FuzzTLA `af44a4bc`. No issue of voiys/tiger-tla covers it on 2026-12-11.

Fixed in ttla by `b0cd45b`, released in `v0.12.1`, which reports the error in the property on the
initial state, as TLC does.

## Reproduction

`PropOrder.tla`:

```tla
---- MODULE PropOrder ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x \in {0, 10}
Next == x < 3 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == x # 1
P == <<1>>[x] = 1
Prop == <>(P ~> FALSE)
====
```

`PropOrder.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
PROPERTY Prop
```

```sh
ttla -workers 1 -deadlock -config PropOrder.cfg PropOrder.tla
```

ttla exits 12 with "Error: Invariant Inv is violated." in the state `x = 1`.
`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config PropOrder.cfg PropOrder` exits 75:

```text
Error: Attempted to access index 0 of tuple
<<1>>
which is out of bounds.
While working on the initial state:
x = 0
```

### Variants

Each row replaces `Inv` and `Prop` in the module above.

| `Inv` | `Prop` | TLC | ttla |
| --- | --- | --- | --- |
| `x # 1` | `<>(P ~> FALSE)` | 75, error on an initial state | 12, `Inv` violated at `x = 1` |
| `x # 1` | `(P ~> FALSE) ~> FALSE` | 75, error on an initial state | 12, `Inv` violated at `x = 1` |
| `x # 1` | `<>FALSE ~> []P` | 75, error on an initial state | 12, `Inv` violated at `x = 1` |
| `TRUE` | `<>(P ~> FALSE)` | 75, error on an initial state | 75, error while checking liveness, after 5 states |
| `TRUE` | `<>FALSE ~> []P` | 75, error on an initial state | 0 |
| `x # 1` | `<>P` | 75, error on an initial state | 75, error on an initial state |
| `x > 5` | `<>P` | 255, error on an initial state | 12, `Inv` violated by the initial state |
| `x > 5` | `P ~> FALSE` | 255, error on an initial state | 12, `Inv` violated by the initial state |

## Expected behavior

ttla should evaluate a property's state predicates on each initial state before the invariants,
as TLC does, or document the order in which it reports an error and a violation.

## Impact

In corpus105-ttla, 72 of the 437 aggregator deviations: TLC stops with an error in the property
on an initial state, and ttla reports an invariant violation (60) or passes (12). An example is
`3843a923`, whose property is `((<>(<>(f[step] /= <<step>>)) ~> FALSE) ~> FALSE) ~> FALSE` with
`f[0]` undefined. It also accounts for 954 entries where TLC crashed with
[`tlc-009`](../TLC/tlc-009.md) or [`tlc-010`](../TLC/tlc-010.md) and ttla reports an invariant
violated by an initial state; in a sample of 24, TLC reports the same violation once the
`PROPERTY` line is removed. [`everystate-005`](../everystate/everystate-005.md) and
[`irontla-013`](../irontla/irontla-013.md) describe the same order in everystate and IronTLA,
which evaluate every property after the search.

## Resolution

ttla fixed this in
[`b0cd45b`](https://github.com/voiys/tiger-tla/commit/b0cd45b0318410a6557ed30596ab2a9a46f65c8c),
"fix(conformance,ci): resolve FuzzTLA findings, CI regressions, and add --perf-report", released in
`v0.12.1` (`21b9ac6f0030e3a14edbbe885f3fce9e6a54294b`), which [PR
#542](https://github.com/tlaplus/model-checker-hardening/pull/542) pins. Its parent `9ce8731` still
exits 12 on the reproduction, the second, third, seventh and eighth variant rows, and 0 on the
fifth, and `b0cd45b` exits 75 on all of them. Both were built with `zig build -Doptimize=safe`, Zig
0.17.1, on aarch64 Linux.

Rechecked on 2026-12-15 with ttla `v0.12.1` against TLC `3ebc60c` (tlaplus/tlaplus
`3ebc60cede06482dd9cd5e5718c759a0d95cea3d`, tla2tools 2026-12-12) on OpenJDK 25.0.5.1, with
`-workers 1 -deadlock`: the reproduction and the first six variant rows give TLC's exit status, 75.
On the last two rows ttla exits 75 with the error in `P` where TLC exits 255 with the same message,
which is [`tlc-026`](../TLC/tlc-026.md), not a difference in the order of evaluation. In
corpus105-ttla, `3843a923` now exits 75, as TLC `308bdb6` does; the campaign's `a4fd43b` exits 12.
FuzzTLA `12142110`.
