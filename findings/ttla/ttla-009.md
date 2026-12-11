---
state: closed
labels: [ttla]
---

# ttla does not evaluate the bound of `\E q \in S : P` when `P` is false and does not mention `q`

## Summary

TLC evaluates the bound `S` of `\E q \in S : P` before the body, so an error in `S` stops it with
exit 75 whatever `P` is. When `P` does not mention the bound variable and depends on the state,
ttla evaluates `P` first, and when `P` is `FALSE` it returns `FALSE` without evaluating `S`. In an
invariant, ttla then reports a violation, exit 12, where TLC reports the error in `S`. When `P`
is `TRUE`, mentions `q`, or is the constant `FALSE`, and for `\A`, ttla evaluates `S` and
reports the error as TLC does.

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

`ExistsBound.tla`:

```tla
---- MODULE ExistsBound ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = FALSE
Next == UNCHANGED x
Inv == \E q \in <<>>[1] : x
====
```

`ExistsBound.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
ttla -workers 1 -deadlock -config ExistsBound.cfg ExistsBound.tla
```

ttla exits 12 with "Error: Invariant Inv is violated by the initial state:" and `x = FALSE`.
`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config ExistsBound.cfg ExistsBound` exits
75:

```text
Error: Attempted to access index 1 of tuple
<<>>
which is out of bounds.
While working on the initial state:
x = FALSE
```

### Variants

Each row is the body of `Inv ==` in the module above, with `x = FALSE` unless it says otherwise.

| `Inv` | TLC | ttla |
| --- | --- | --- |
| `\E q \in <<>>[1] : x` | 75 | 12 |
| `\E q \in (CASE x -> {1}) : x` | 75 | 12 |
| `\E q \in {1}, r \in <<>>[1] : x` | 75 | 12 |
| `\E q \in <<>>[1] : x`, with `x = TRUE` | 75 | 75 |
| `\E q \in <<>>[1] : FALSE` | 75 | 75 |
| `\E q \in <<>>[1] : q = 1` | 75 | 75 |
| `\A q \in <<>>[1] : x` | 75 | 75 |

## Expected behavior

ttla should evaluate the bound of `\E` before its body, as TLC does, or document that it skips
the bound when the body does not depend on it.

## Impact

In corpus105-ttla, 16 of the 437 aggregator deviations: TLC stops with an error in the bound of
an `\E` in an invariant, and ttla reports the invariant violated (15) or, having passed it, a
liveness violation (1). An example is `4dfdf16c`,
`Inv == \E q3 \in CASE var0 -> {TRUE, FALSE} : var0`. The generator writes bodies that ignore
the bound variable; in a hand-written specification, such a body is rare.

## Resolution

ttla fixed this in
[`9970937`](https://github.com/voiys/tiger-tla/commit/99709379872860ddf7cacf0ee87f2f0f75638a28),
"fix(conformance): close all 7 FuzzTLA leaderboard misses and sibling bugs" (`68b530d8` on the
author's branch in [PR #515](https://github.com/tlaplus/model-checker-hardening/pull/515)),
released in `v0.11.0`, which tightens quantifier bound-set hoisting so an `\E` bound is
evaluated before a body that ignores its variable. Its parent `1844d2b0` still exits 12 on
the reproduction and the `CASE` and two-binder rows, and `9970937` exits 75 on them. Both were
built with `make ttla-build` (`zig build -Doptimize=ReleaseSafe`, Zig 0.16.0) on aarch64 Linux.

Rechecked on 2026-12-11 with ttla `v0.11.0` (voiys/tiger-tla
`26669a81f0df46769bec3d304581ce70db44f7a8`), which
[PR #515](https://github.com/tlaplus/model-checker-hardening/pull/515) pins, against TLC
`308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on
OpenJDK 25.0.5.1, with `-workers 1 -deadlock`: the reproduction and every variant row exit 75,
as TLC does. In corpus105-ttla, `4dfdf16c` now exits 75, as TLC does. FuzzTLA `b255991e`.
