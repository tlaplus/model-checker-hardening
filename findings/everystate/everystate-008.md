---
state: closed
labels: [everystate]
---

# everystate simplifies `<>FALSE` in a temporal property, so a violation exits 12 instead of 13 and an error in `<>[]FALSE ~> Q` goes unreported

## Summary

everystate recognizes `<>FALSE`, also as the consequent of `P ~> FALSE`, and checks the property
during the search as a safety property. When it is violated, everystate prints TLC's "Temporal
property Prop was violated" with a finite behavior and exits 12, the status of a safety
violation. TLC checks the property with its tableau after the search, prints a behavior that ends
in stuttering, and exits 13, the status of a liveness violation. Because everystate checks the
property during the search, it also reports the violation before an evaluation error or an
invariant violation that TLC finds first.

The same simplification makes `<>[]FALSE ~> Q` true without evaluating `Q`. TLC evaluates the
state predicates of its tableau, `Q` among them, on every state, and reports an evaluation error in
`Q` with exit 75 where everystate exits 0.

`<>` of any other constant-false formula, such as `(x = 1 /\ FALSE)`, is checked as TLC checks it.
Where TLC itself classifies a property as safety, as for `~<>(x = 2)` or `[](x = 0) \/ [](x = 1)`,
both exit 12.

Observed with everystate `v0.4.7` (mattzcarey/everystate
`bebe03c3ca59a197176f4d373771cf75bcd0307e`, 2026-12-09) in corpus103-everystate. It reproduces on
`fa1dad3` (mattzcarey/everystate `fa1dad38bf6fcbd4fb44690d7b485adc8315cbbe`, 2026-12-11, the head of
`main`), built with cargo 1.99.1 by `make everystate-build` on aarch64 Linux. The reference is TLC
`ee917f6` (tlaplus/tlaplus `ee917f66ce5cd75fe18845f5fdd9aa0dbdf41e9c`, tla2tools 2026-12-06) on
OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `603c7f92`.

## Reproduction

`LeadsToFalse.tla`:

```tla
---- MODULE LeadsToFalse ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == (x = 2) ~> FALSE
====
```

`LeadsToFalse.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
everystate -workers 1 -deadlock -config LeadsToFalse.cfg LeadsToFalse.tla
```

everystate exits 12:

```text
Error: Temporal property Prop was violated.

Error: The following behavior constitutes a counter-example:

State 1: <Initial predicate>
x = 0

State 2: <Next line 5, col 9 to line 5, col 27 of module LeadsToFalse>
x = 1

State 3: <Next line 5, col 9 to line 5, col 27 of module LeadsToFalse>
x = 2

3 states generated, 3 distinct states found, 0 states left on queue.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config LeadsToFalse.cfg LeadsToFalse`
prints the same three states followed by `State 4: Stuttering`, and exits 13.

### Variants

Each row replaces `Prop`, with `Init == x \in {0, 1}` and `Next == x < 3 /\ x' = x + 1`.

| `Prop` | TLC | everystate |
| --- | ---: | ---: |
| `(x = 2) ~> FALSE` | 13 | 12 |
| `(x = 0) ~> FALSE` | 13 | 12 |
| `[]((x = 2) => <>FALSE)` | 13 | 12 |
| `(x = 0) ~> (x = 1 /\ FALSE)` | 13 | 13 |
| `(x = 2) ~> (x = 7)` | 13 | 13 |
| `TRUE ~> FALSE` | 13 | 13 |
| `~<>(x = 2)` | 12 | 12 |
| `[](x = 1 => [](x = 1))` | 12 | 12 |
| `<>[]FALSE ~> (<<1>>[x + 2] = 1)` | 75 | 0 |
| `[]FALSE ~> (<<1>>[x + 2] = 1)` | 0 | 0 |
| `<>[](x = 5) ~> (<<1>>[x + 2] = 1)` | 75 | 255 |
| `[][]C`, `C == Len(<<1, 2, 3>>) = 2` | 12 | 13 |
| `(P ~> FALSE) ~> Q`, `P == Head(<<>>) = x`, `Q == x >= 0` | 0 | 255 |
| `[](P => <>FALSE) ~> Q`, with the same `P` and `Q` | 0 | 255 |
| `(P ~> (x = 7)) ~> Q`, with the same `P` and `Q` | 0 | 0 |

In the ninth to eleventh and in the last three rows, `Next == x < 2 /\ x' = x + 1`. On the ninth TLC reports the
out-of-bounds index on the initial state `x = 0` and "TLC was unable to fingerprint"; everystate
never evaluates the index. The eleventh is [`everystate-005`](everystate-005.md). In the
twelfth, a constant-false formula under `[][]` that SANY does not see as constant, the statuses
are swapped: TLC exits 12 and everystate 13.

The last three rows are the nested leads-to of corpus107-everystate, below: everystate evaluates `P` of
`P ~> FALSE` although `Q` always holds. They were run on `06b376b` (mattzcarey/everystate
`06b376ba87b4ccd73447d396be4a7e992dc52296`, `v0.4.13`, the head of `main` on 2026-12-22) against TLC
`7c00e6c`, FuzzTLA `f5dff289`.

With `INVARIANT Inv` and `Inv == x < 3` added to the second row, both exit 12, but for different
errors: TLC reports `Inv` violated in `x = 3`, and everystate reports `Prop` violated in the
initial state `x = 0`.

## Expected behavior

everystate should exit 13 for a violated temporal property that TLC checks with its tableau, as
it does for `(x = 0) ~> (x = 1 /\ FALSE)`, and evaluate the state predicates TLC's tableau
evaluates. A check during the search is fine for speed, but the
status, the behavior printed and the order of the reported errors should be TLC's.

## Impact

FuzzTLA's aggregator maps exits 12 and 13 to one verdict, counterexample, so most such entries
agree there. Of 400 entries of corpus103-everystate sampled from the 121,259 where both tools
found a counterexample, 38 differ in exit status: TLC 13 and everystate 12 on 36, almost all with a
property `P ~> FALSE`, such as `0c307610`; TLC 12 and everystate 13 on 2, `[][]C` as in the last
row (`2464fafc`). That is about 9.5% (6.6% to 12.4% at 95% confidence), or 8,000 to 15,000
entries of the campaign. Among the deviations the aggregator does see, the simplification
explains 32: everystate reports `Prop` violated, exit 12, where TLC reports an evaluation error
that it meets first (19, such as `03d7130e`), and everystate passes
`<>[]FALSE ~> Q` where TLC reports an error in `Q` (13, such as `03f7addd`). A user who reads the
exit status to tell a safety violation from a liveness violation gets the wrong one.

## corpus107-everystate and v0.4.11

Every row of the table above gives the same statuses on everystate `v0.4.11`
(mattzcarey/everystate `7c0442bc8422ff7484bd244442d81718d417c407`, 2026-12-12) against TLC
`308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11).
corpus107-everystate adds a nested leads-to, in which everystate evaluates the left side of
`P ~> FALSE` where TLC does not:

```tla
---- MODULE NestedLeadsTo ----
EXTENDS Integers, Sequences
VARIABLES x, y
Init == x = 0 /\ y = TRUE
Next == x < 2 /\ x' = x + 1 /\ UNCHANGED y
Spec == Init /\ [][Next]_<<x, y>>
Prop == ((<<1>>[x + 2] = 1) ~> FALSE) ~> y
====
```

With `SPECIFICATION Spec` and `PROPERTY Prop`, TLC exits 0, as `y` holds in every state.
everystate `v0.4.7` and `v0.4.11` report the out-of-bounds index and exit 255. With
`~> (x = 7)` in place of `~> FALSE`, both exit 0; with `Init == x = 0 /\ y = FALSE`, both exit 255.

corpus107-everystate (TLC `308bdb6` against everystate `v0.4.7`, 500,000 entries, FuzzTLA
`b8386c43`) has 16 deviations of this finding, all on `v0.4.11` as on `v0.4.7`: everystate reports
`Prop` violated where TLC reports an evaluation error (7, such as `026308c9`), passes where TLC
reports an error (3, such as `14d97a2b`, `[](<>FALSE ~> ...)`), or exits 255 on an error that
TLC does not report because it passes (2, such as `d5bb7a18`, the shape above) or finds a
liveness violation (4, such as `0b91f45b`). Of 400 entries sampled from the 118,197 where both
tools found a counterexample, 13 differ in exit status: TLC 13 and everystate 12 on 12, each with
`P ~> FALSE`, such as `fcfabefd`; TLC 12 and everystate 13 on 1, `75482f43`, a constant formula
under `[]~<><>`. That is 3.3% (1.9% to 5.5% at 95% confidence), or 2,300 to 6,500 entries of the
campaign. Apalache (`0.63.0`, `67b8ec69`) is not involved.

## Resolution

everystate fixed this in
[`b0a4442c`](https://github.com/mattzcarey/everystate/commit/b0a4442c2a1cfc7f985b10fb4ee913abb42f393e),
"Evaluate temporal properties, function constructors and UNION as TLC does", released in `v0.4.14`.
Its parent `06b376b` fails tests of this finding. `checkers/everystate` pins `v0.4.14`
(mattzcarey/everystate `2ac4793c49a5c90adf77b3951b0ef61733040488`).

Rechecked on 2026-12-23 with `v0.4.14`, built by `make everystate-build` on aarch64 Linux, against
TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16):
the reproduction and every variant row give TLC's exit status. So do 13 further shapes, such as
`~[]TRUE` and `(x = 2) ~> ~TRUE`. FuzzTLA `53997db1`.
