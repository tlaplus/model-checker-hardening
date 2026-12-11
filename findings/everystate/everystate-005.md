---
state: open
labels: [everystate]
---

# everystate evaluates a temporal property only after the search, so an error in it exits 255 or yields to an invariant violation

## Summary

TLC evaluates the state predicates of a property that it checks by its tableau, such as
`<>P` or `[][]P`, on each initial state while it computes the initial states. When that
evaluation fails on two or more initial states, TLC stops before it explores any successor,
prints the error and exits 75. everystate computes the initial states, explores the whole state
space and only then checks the property. It reports the same error with exit 255, and when an
invariant is violated in a reachable state it reports that violation, exit 12, instead of the
error.

When only one initial state raises the error, TLC exits 255 as well; that status is TLC's
defect [`tlc-010`](../TLC/tlc-010.md), and there the two tools agree. A property that TLC
splits off as an invariant, such as `[]P`, is evaluated during the search by both tools, which
exit 75.

Observed with everystate `v0.4.7` (mattzcarey/everystate
`bebe03c3ca59a197176f4d373771cf75bcd0307e`, 2026-12-09) in corpus102-everystate, which ran an
x86-64 build of it. It reproduces on a build of the same revision and of mattzcarey/everystate
`e25c2a6b6ddd47238743e00c5ac58a938e89d7be` (2026-12-10, the head of `main`), both built with
cargo 1.99.1 by `make everystate-build` on aarch64 Linux. The reference is TLC `ee917f6`
(tlaplus/tlaplus `ee917f66ce5cd75fe18845f5fdd9aa0dbdf41e9c`, tla2tools 2026-12-06) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `68911d65`.

## Reproduction

`PropError.tla`:

```tla
---- MODULE PropError ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x \in {0, 1}
Next == (x < 2 /\ x' = x + 1) \/ UNCHANGED x
Spec == Init /\ [][Next]_x
Prop == <>(<<1>>[x + 2] = 1)
Inv == TRUE
====
```

`PropError.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
everystate -workers 1 -deadlock -config PropError.cfg PropError.tla
```

everystate explores the three reachable states before it evaluates `Prop`, and exits 255:

```text
Implied-temporal checking--satisfiability problem has 1 branches.
Computing initial states...
Finished computing initial states: 2 distinct states generated at 2026-12-10 07:11:11.
Progress(2) at 2026-12-10 07:11:11: 7 states generated, 3 distinct states found, 0 states left on queue.
Checking temporal properties for the complete state space with 3 total distinct states at (2026-12-10 07:11:11)
Error: Attempted to apply tuple
<<1>>
to integer 2 which is out of domain.
(evaluating the expression at line 7, col 12 to line 7, col 23 of module PropError)
While working on the initial state:
x = 0
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config PropError.cfg PropError` stops
while it computes the initial states, and exits 75:

```text
Implied-temporal checking--satisfiability problem has 1 branches.
Computing initial states...
Error: Attempted to access index 2 of tuple
<<1>>
which is out of bounds.
While working on the initial state:
x = 0

Error: TLC was unable to fingerprint.

Fingerprint Stack Trace:
0. Line 4, column 9 to line 4, column 20 in PropError
1. Line 7, column 12 to line 7, column 27 in PropError
2. Line 7, column 12 to line 7, column 23 in PropError
3. Line 7, column 12 to line 7, column 16 in PropError


Reason:
Attempted to access index 3 of tuple
<<1>>
which is out of bounds.
```

### Variants

Each row replaces `Init` or `Prop`; the last column adds `INVARIANT Inv` with the given `Inv`.
everystate `e25c2a6` gives the same statuses and messages as `v0.4.7`.

| `Init` | `Prop` | `Inv` | TLC | everystate |
| --- | --- | --- | ---: | ---: |
| `x \in {0, 1}` | `<>(<<1>>[x + 2] = 1)` | | 75 | 255 |
| `x \in {0, 1}` | `<>(CASE x > 5 -> TRUE)` | | 75 | 255 |
| `x \in {0, 1}` | `[][](<<1>>[x + 2] = 1)` | | 75 | 255 |
| `x \in {0, 1}` | `<>(<<1>>[x + 2] = 1)` | `x < 2` | 75 | 12 |
| `x = 0` | `<>(<<1>>[x + 2] = 1)` | | 255 | 255 |
| `x \in {0, 1}` | `<>(<<1>>[x + 1] = 1)` | | 255 | 255 |
| `x \in {0, 1}` | `[]<>(<<1>>[x + 2] = 1)` | | 255 | 255 |
| `x \in {0, 1}` | `(x = 0) ~> (<<1>>[x + 2] = 1)` | | 255 | 255 |
| `x \in {0, 1}` | `[](<<1>>[x + 2] = 1)` | | 75 | 75 |

In the third row, everystate fails right after the initial states, but reports the error as
"TLC threw an unexpected exception ... The exception was a java.lang.RuntimeException". In the
fourth, everystate reports `Inv` violated in the state `x = 2`, which TLC never reaches. In
the sixth row only `x = 1` raises the error; the fifth to eighth rows are TLC's `tlc-010`.

## Expected behavior

everystate should report an evaluation error in a property with exit 75, as TLC does for the
same error under a top-level `[]` and on two or more initial states. Where an initial state
raises such an error, everystate should report it before it explores successors, as TLC does,
and not a violation found later in the search.

## Impact

FuzzTLA classifies exit 255 as a crash, so with the default `errors = "exact"` the aggregator
cannot compare these entries. corpus102-everystate has 130: 124 everystate crashes where TLC
reported the error, such as `249b6b89`, `0199fc60` (`<>(CASE ...)`), `79173f94` (`P ~> FALSE`)
and `1a8fb5b0` (`[][]P`), and 6 entries where everystate reported an invariant violation in a
successor instead, such as `1331c0ff`. TLC stopped at its second initial state in all 130. A user
gets a crash status, or a counterexample to an invariant, for a specification whose property
TLC reports as undefined in the initial state.

## corpus103-everystate

corpus103-everystate (TLC `ee917f6` against everystate `v0.4.7`, 500,000 entries) has about
1,680 such entries, and all of them reproduce on everystate `fa1dad3`
(mattzcarey/everystate `fa1dad38bf6fcbd4fb44690d7b485adc8315cbbe`, 2026-12-11). Each was rerun
without its `PROPERTY`, and then TLC and everystate agree. TLC exits 75 and everystate 255 on
1,452, such as `000051d8`; everystate reports a violation (12 or 13) on 191, such as `015d9192`,
or passes on 6, such as `39d4ac5c`. On 32 TLC stops with "the identifier `x` is either undefined
or not an operator", error 2280, which TLC maps to exit 151 ([`tlc-015`](../TLC/tlc-015.md)), and
everystate exits 255 or reports a violation.

Error 2280 also comes from `ENABLED` of a primed variable that no conjunct assigns, which TLC
cannot evaluate. With `Init == x \in {TRUE, FALSE}`, `Next == x' = ~x` and
`Prop == <>(ENABLED (x'))`, TLC exits 75 and everystate 255. With `INVARIANT Inv`,
`Inv == x` added, TLC exits 151 and everystate reports `Inv` violated, exit 12. With a single
initial state, TLC exits 151 and everystate 255.

everystate's CONFORMANCE.md lists this class among its known differences from TLC, at `fa1dad3`:
"An error in a predicate of a temporal property is met when the temporal properties are checked
... and a violation that the search finds first is reported instead". FuzzTLA `603c7f92`.
