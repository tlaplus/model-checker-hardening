---
state: closed
labels: [ttla]
---

# ttla panics when an invariant fails to evaluate in a successor and a liveness property is checked

## Summary

When evaluating an invariant fails in a state other than an initial state, and the
configuration also has a property that ttla checks by its liveness checker, ttla stops with
`panic: attempt to use null value` and exit 134 (SIGABRT). TLC reports "Evaluating invariant Inv
failed." with the error and the trace, and exits 76. ttla does the same when the property is
removed, is a safety property such as `[]x`, or holds in the initial state, such as `<>x`; and
when the invariant fails in an initial state.

Observed with ttla `a4fd43b` (voiys/tiger-tla `a4fd43b011305afabdc19df20d3a16766910273b`,
v0.10.1, 2026-12-10) in corpus105-ttla, run with `-workers 1 -deadlock`, as the x86-64 binary of
the campaign and as the aarch64 build of `make ttla-build`. The head of `main`, `402143f`
(2026-12-10), changes only documentation, benchmarks, packaging and the agent skill text. The
reference is TLC `308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`,
tla2tools 2026-12-11) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved.
FuzzTLA `af44a4bc`. No issue of voiys/tiger-tla covers it on 2026-12-11.

Fixed in ttla by `9970937`, released in `v0.11.0`, which gives TLC's exit status on the
reproduction and every variant row.

## Reproduction

`InvErrorLiveness.tla`:

```tla
---- MODULE InvErrorLiveness ----
EXTENDS Integers
VARIABLE x
Init == x = TRUE
Next == x' = FALSE
Spec == Init /\ [][Next]_x
Inv == (CHOOSE b \in {1, 2} : x) = 1
Prop == <>~x
====
```

`InvErrorLiveness.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
PROPERTY Prop
```

```sh
ttla -workers 1 -deadlock -config InvErrorLiveness.cfg InvErrorLiveness.tla
```

ttla exits 134:

```text
thread 3197960 panic: attempt to use null value
Cannot print stack trace: stack tracing is disabled
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config InvErrorLiveness.cfg
InvErrorLiveness` exits 76:

```text
Error: Evaluating invariant Inv failed.
Attempted to compute the value of an expression of form
CHOOSE x \in S: P, but no element of S satisfied P.
```

### Variants

Each row replaces `Prop`, or the line it names, in the module above.

| Change | TLC | ttla |
| --- | --- | --- |
| `Prop == <>~x` | 76, `Inv` failed | 134, panic |
| `Prop == x ~> FALSE` | 76, `Inv` failed | 134, panic |
| `Prop == []<>x` | 76, `Inv` failed | 134, panic |
| `Prop == <>[]x` | 76, `Inv` failed | 134, panic |
| `Prop == <>x` | 76, `Inv` failed | 76, `Inv` failed |
| `Prop == []x` | 76, `Inv` failed | 76, `Inv` failed |
| no `PROPERTY` line | 76, `Inv` failed | 76, `Inv` failed |

## Expected behavior

ttla should report the evaluation error of the invariant with exit 76, as it does without the
property.

## Impact

In corpus105-ttla, ttla panicked on 57 entries, all of them in `02gen-crash`, and every one
exits 76 when rerun without its `PROPERTY` line. On 53 TLC reported an evaluation error, a `CASE`
without a true arm (28), a `CHOOSE` without a witness (12), a function applied outside its
domain (10) or an integer outside its range (3); on 4 it crashed on one
([`tlc-002`](../TLC/tlc-002.md), [`tlc-009`](../TLC/tlc-009.md)). An example is `cd966fa0`,
whose invariant `IsFiniteSet((CHOOSE b \in {{1}, {2}, {3}} : var0))` fails once `var0` becomes
`FALSE`, with `Prop == []var0 ~> <<FALSE>>[1]`. A crash hides the error message and the trace
from the user, and a script that reads TLC's exit statuses sees a status TLC never gives.

## Resolution

ttla fixed this in
[`9970937`](https://github.com/voiys/tiger-tla/commit/99709379872860ddf7cacf0ee87f2f0f75638a28),
"fix(conformance): close all 7 FuzzTLA leaderboard misses and sibling bugs" (`6f373fcf` on the
author's branch in [PR #515](https://github.com/tlaplus/model-checker-hardening/pull/515)),
released in `v0.11.0`. Its parent `1844d2b0` still panics on the reproduction and the
`x ~> FALSE`, `[]<>x` and `<>[]x` rows, and `9970937` exits 76 on them. Both were built with
`make ttla-build` (`zig build -Doptimize=ReleaseSafe`, Zig 0.16.0) on aarch64 Linux.

Rechecked on 2026-12-11 with ttla `v0.11.0` (voiys/tiger-tla
`26669a81f0df46769bec3d304581ce70db44f7a8`), which
[PR #515](https://github.com/tlaplus/model-checker-hardening/pull/515) pins, against TLC
`308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on
OpenJDK 25.0.5.1, with `-workers 1 -deadlock`: the reproduction and every variant row give
TLC's exit status, 76. All 57 corpus105-ttla entries of `02gen-crash` that panicked on
`a4fd43b` and `1844d2b0`, including `cd966fa0`, now exit 76 with the invariant's evaluation
error: TLC reports that error on 53 of them and crashes on it on the other 4
([`tlc-002`](../TLC/tlc-002.md), [`tlc-009`](../TLC/tlc-009.md)). FuzzTLA `b255991e`.
