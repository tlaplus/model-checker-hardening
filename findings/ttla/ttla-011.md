---
state: closed
labels: [ttla]
---

# ttla 0.12.1 evaluates state predicates of a property that TLC never evaluates

## Summary

TLC builds the tableau of a property and evaluates only the state predicates of the tableau
nodes that it reaches: it drops the branches of `FALSE ~> Q`, and on an initial state it stops
at the first false predicate of a node. ttla 0.12.1 evaluates more of them on the initial states,
before the search and before the invariants. An evaluation error in such a predicate then stops
ttla with "Evaluating a temporal property failed:" and exit 75, where TLC passes or reports an
invariant violation:
- under `<>[]P` and `[]<>P`, ttla evaluates `P` on each initial state before it checks the
  invariants on that state, so an error in `P` hides an invariant that the initial state
  violates;
- under `FALSE ~> (P ~> FALSE)` and similar leads-to formulas, which TLC prunes, ttla evaluates
  `P` when it stores the states in its general state-storage tier, which it selects when a
  variable changes its type; its bit-packed tier does not.

ttla 0.12.2 gives TLC's results on the reproduction, on every variant row and on the 337
deviations of this class in corpus109-ttla.

Observed with ttla 0.12.1 (voiys/tiger-tla `21b9ac6f0030e3a14edbbe885f3fce9e6a54294b`,
2026-12-14) in corpus109-ttla, run with `-workers 1 -deadlock`, as the x86-64 binary of the
campaign. The reference is TLC `308bdb6` (tlaplus/tlaplus
`308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `79b72755`. No issue of voiys/tiger-tla covers
it on 2026-12-16.

## Reproduction

`AtomOrder.tla`:

```tla
---- MODULE AtomOrder ----
EXTENDS Integers
VARIABLE x, y
Init == x = 0 /\ y = 0
Next == x < 3 /\ x' = x + 1 /\ y' = <<x>>
Spec == Init /\ [][Next]_<<x, y>>
Inv == x > 0
P == <<1, 2, 3>>[x] > 0
Prop == FALSE ~> (P ~> FALSE)
====
```

`AtomOrder.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
ttla -workers 1 -deadlock -config AtomOrder.cfg AtomOrder.tla
```

ttla 0.12.1 exits 75 after one state:

```text
Error: Evaluating a temporal property failed:
Attempted to apply tuple
<<1, 2, 3>>
to integer 0 which is out of domain.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config AtomOrder.cfg AtomOrder` exits 0
with 4 distinct states, as does ttla 0.12.2.

### Variants

Each row replaces `Prop` and adds `INVARIANT Inv` to the configuration where the second column
says so. In the last column, "next" means that `Next` assigns `y' = y` instead of `y' = <<x>>`,
so `y` keeps its type.

| `Prop` | `Inv` | TLC | ttla 0.12.1 | ttla 0.12.2 | ttla 0.12.1, next |
| --- | --- | --- | --- | --- | --- |
| `FALSE ~> (P ~> FALSE)` | — | 0 | 75 | 0 | 0 |
| `<>[]P` | `Inv` | 12, `Inv` violated by the initial state | 75 | 12 | 75 |
| `[]<>P` | `Inv` | 12, `Inv` violated by the initial state | 75 | 12 | not run |
| `<>P` | `Inv` | 255, error in `P` | 75 | 75 | not run |

The last row is the order that [`ttla-005`](ttla-005.md) asks for: TLC evaluates `P` of `<>P`
on the initial state before the invariants. Its exit status 255 is
[`tlc-026`](../TLC/tlc-026.md).

With `--tier general`, ttla 0.12.1 exits 75 on the first row also with `y' = y`; with `--tier
compare` it exits 0.

## Expected behavior

ttla should evaluate the state predicates of a property only where TLC's tableau construction
does, in every state-storage tier.

## Impact

In corpus109-ttla, 337 of the 401 aggregator deviations: ttla stops with "Evaluating a temporal
property failed:" on an initial state, where TLC passes (193) or reports a violation (144). An
example is `18856ddb`, whose property is `[]([]([](FALSE ~> (P ~> FALSE))))` with `P` applying a
function outside its domain. The largest groups are properties of the shape `[][][](FALSE ~> (P
~> FALSE))` (175, where TLC passes), `<>[]P` (52) and `[]<>P` (25), where TLC reports an
invariant violation; 7 more are `[]ENABLED A`.

## Resolution

ttla fixed this in
[`6b0fffb`](https://github.com/voiys/tiger-tla/commit/6b0fffb0e47a25f621a78f564678321b89a48e46),
"fix(engine,liveness): bail out on grown function domains and align temporal atom evaluation with
TLC", released in `v0.12.2` (`a8d4568695e5cc1724dac46e5e6aa925f9d0c05e`, 2026-12-16) before this
triage. Checked with the aarch64 Linux release binary of `v0.12.2`: the reproduction and every
variant row give TLC's exit status, except the last row, where both versions exit 75 and TLC 255.
All 337 corpus deviations of this class agree with TLC on `v0.12.2`.
