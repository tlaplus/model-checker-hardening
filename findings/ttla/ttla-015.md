---
state: closed
labels: [ttla]
---

# ttla evaluates a function constructor inside a primed record or tuple before the primed variables are known

## Summary

TLC keeps a function constructor `[t \in S |-> e]` unevaluated while it is a field of a record or
an element of a tuple and is not selected
([lazy-function-constructor](../../conformance/lazy-function-constructor.md)). When such a record
or tuple is primed, as in `[a |-> [t \in {1} |-> x], b |-> 1]'["b"]`, TLC selects `b` and never
evaluates `x'`. ttla evaluates the constructor's body in the primed context. Where `x'` has no
value yet, in an action before the conjunct that assigns it or under `ENABLED`, ttla stops with
"In evaluation, the identifier x is either undefined or not an operator." and exit 75, where TLC
passes. An unprimed record or tuple with the same constructor is evaluated alike by both tools.

Observed with ttla 0.12.1 (voiys/tiger-tla `21b9ac6f0030e3a14edbbe885f3fce9e6a54294b`,
2026-12-14) in corpus109-ttla, run with `-workers 1 -deadlock`, as the x86-64 binary of the
campaign, and with ttla 0.12.2 (`a8d4568695e5cc1724dac46e5e6aa925f9d0c05e`, 2026-12-16), the
latest release, as its aarch64 Linux release binary. The reference is TLC `308bdb6`
(tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `79b72755`. No issue of
voiys/tiger-tla covers it on 2026-12-16.

Fixed in [ttla v0.13.0](https://github.com/voiys/tiger-tla/releases/tag/v0.13.0), by
[`087622ac`](https://github.com/voiys/tiger-tla/commit/087622ac45db3963a5070abc2738a40499ced9dc)
(refined in
[`f44c294c`](https://github.com/voiys/tiger-tla/commit/f44c294c543ad242cb9cd03570c4896ecad7bd91)
and
[`7e1f78dc`](https://github.com/voiys/tiger-tla/commit/7e1f78dc4bcdbf3727cc5c4ffe19866a566615e6)),
and verified on [ttla v0.15.0](https://github.com/voiys/tiger-tla/releases/tag/v0.15.0) (`0af9205e`):
function constructors inside primed records and tuples are deferred until selected, matching TLC
`7c00e6c`.

## Reproduction

`PrimedLazy.tla`:

```tla
---- MODULE PrimedLazy ----
EXTENDS Integers
VARIABLE x, y
Init == x = 0 /\ y = 0
Next == x < 2 /\ x' = x + 1 /\ y' = y
Spec == Init /\ [][Next]_<<x, y>>
Inv == ENABLED ([a |-> [t \in {1} |-> x], b |-> 1]'["b"] = 1)
====
```

`PrimedLazy.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
ttla -workers 1 -deadlock -config PrimedLazy.cfg PrimedLazy.tla
```

ttla exits 75 on the initial state:

```text
Error: Evaluating invariant Inv failed.
In evaluation, the identifier x is either undefined or not an operator.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config PrimedLazy.cfg PrimedLazy` exits 0
with 3 distinct states.

### Variants

Each row replaces `Inv`, or `Next` with `Inv == TRUE`. ttla 0.12.1 and 0.12.2 give the same exit
status on every row.

| Change | TLC | ttla |
| --- | --- | --- |
| `Inv == ENABLED ([a \|-> [t \in {1} \|-> x], b \|-> 1]'["b"] = 1)` | 0 | 75 |
| `Inv == ENABLED (<<[t \in {1} \|-> x], 1>>'[2] = 1)` | 0 | 75 |
| `Inv == ENABLED ([a \|-> x, b \|-> 1]'["b"] = 1)` | 75, `x` undefined | 75, `x` undefined |
| `Next == x < 2 /\ [a \|-> [t \in {1} \|-> x], b \|-> 1]'["b"] = 1 /\ x' = x + 1 /\ y' = y` | 0 | 75 |
| `Next == x < 2 /\ x' = x + 1 /\ y' = y /\ [a \|-> [t \in {1} \|-> x], b \|-> 1]'["b"] = 1` | 0 | 0 |

The third row shows that `x'` has no value under this `ENABLED`: TLC fails too once the field is
not a function constructor.

## Expected behavior

ttla should defer a function constructor inside a primed record or tuple as TLC does, or
evaluate it only when its value is selected.

## Impact

In corpus109-ttla, 2 of the 401 aggregator deviations, both still with ttla 0.12.2, where TLC
passes: `7699a5c7`, whose invariant is `ENABLED [(LET ... IN [field10 |-> [t \in S |-> step],
field11 |-> ...])'["field11"] = ...]_var1`, and `260bed38`, whose property is `WF_FALSE(e')` with
a function constructor over `step` in a tuple in `e`. ttla reports that a variable "is either
undefined or not an operator" on 133 more entries where TLC crashed, 107 of them with
[`tlc-010`](../TLC/tlc-010.md); the stack traces of 11 of them show that TLC met the same message
before crashing, and the others were not separated.
