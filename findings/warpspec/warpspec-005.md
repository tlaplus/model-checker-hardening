---
state: open
labels: [warpspec]
---

# WarpSpec reports a violation where TLC first stops on an evaluation error in the same level

## Summary

When one level of the breadth-first search holds both a state that violates an invariant and
a state on which evaluating an invariant fails, TLC with one worker reports whichever it
reaches first: the error with exit 75 (initial states) or 76 (successors), or the violation
with exit 12. WarpSpec always reports the violation. `3ba4f18` documents this precedence ("a
false invariant over an error evaluating one", `docs/architecture.md`), but it differs from
TLC, and `warpspec tlc`, the TLC-compatible command line of `3ba4f18`, keeps it.

Errors evaluating an action are ranked differently. `6ba9097` and `0fe8c52` report a violation
in a successor even when TLC first stops on an error evaluating another disjunct of `Next`.
`3ba4f18` reverses this. When a successor's computation fails in a level where an invariant
fails, it stops on the error with exit 75, also when TLC reached the violation first ("Inv
failed in a level where a successor left the encoding, which may fail an invariant TLC checks
first, so the check stops on the overflow").

In both cases a user gets a different exit status and counterexample than from TLC.

Observed with WarpSpec `6ba9097` (praveenperera/warpspec
`6ba9097e5be6f13ccf717d711c2acc7022a17bef`, 2026-12-03) in corpus98-warpspec (CPU) and
corpus99-warpspec-gpu (GPU), and reproduced on the CPU with `0fe8c52`
(`0fe8c526abf33be6f874c0d407ff142f2ca218fb`) and `3ba4f18`
(`3ba4f184237c3b3e96182acbe61adf54e111a912`, 2026-12-05, the head of the default branch).
The reference is TLC `5073dc5` (tlaplus/tlaplus `5073dc59fc5b1e90558b178f034f910a0d1aab2d`,
tla2tools 2026-12-03) with `-workers 1` on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is
not involved. FuzzTLA `d6ce11e4`.

## Reproduction

`ErrorFirst.tla`:

```tla
---- MODULE ErrorFirst ----
EXTENDS Integers
VARIABLE x
Init == x \in 1..3
Next == UNCHANGED x
Inv == IF x = 1 THEN <<1>>[2] = 1 ELSE FALSE
====
```

`ErrorFirst.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
CHECK_DEADLOCK FALSE
```

```sh
warpspec check --cpu --threads 1 ErrorFirst.tla ErrorFirst.cfg
```

All three WarpSpec revisions, and `warpspec tlc -workers 1 ErrorFirst` on `3ba4f18`, exit 12:

```text
Error: Invariant Inv is violated by the initial state:
x = 2
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -config ErrorFirst.cfg ErrorFirst` exits 75 on the
first initial state:

```text
Error: Attempted to access index 2 of tuple
<<1>>
which is out of bounds.
While working on the initial state:
x = 1
```

With `x = 3` in place of `x = 1` in `Inv`, TLC reaches the violation at `x = 1` first, and both
tools exit 12.

### Variants

Each row replaces definitions of the module above; `Inv2`, where present, is a second
`INVARIANT`.

| Definitions | TLC | WarpSpec `6ba9097`, `0fe8c52` | WarpSpec `3ba4f18` |
| --- | --- | --- | --- |
| `Init == x \in {TRUE, FALSE}`, `Inv == CASE x -> FALSE` | exit 75, `CASE` error at `x = FALSE` | exit 12 | exit 12 |
| `Inv == IF x = 1 THEN <<1>>[2] = 1 ELSE TRUE`, `Inv2 == x = 1` | exit 75 | exit 12, `Inv2` | exit 12, `Inv2` |
| `Init == x = 0`, `Next == x' \in {1, 2}`, `Inv == IF x = 1 THEN <<1>>[2] = 1 ELSE x # 2` | exit 76 | exit 12 | exit 12 |
| `Init == x = 0`, `Next == x = 0 /\ (x' = <<1>>[2] \/ x' = 1)`, `Inv == x # 1` | exit 75 | exit 12 | exit 75 |
| `Init == x = 0`, `Next == x = 0 /\ (x' = 1 \/ x' = <<1>>[2])`, `Inv == x # 1` | exit 12 | exit 12 | exit 75, encoding overflow |

## Expected behavior

With one worker, WarpSpec should report the failure that TLC reaches first, whether a
violation or an evaluation error, as `warpspec tlc -continue` already orders what it reports
by the state TLC expands first. Its exit status then matches TLC's. With several workers,
TLC's choice varies between runs, and any of the failures in the level may be reported.

## Impact

In corpus99-warpspec-gpu, a 100,000-entry pbt campaign of TLC against WarpSpec, 120 aggregator
deviations are of this kind. In 59, TLC stops on an error evaluating the invariant in an
initial state, a `CASE` without a matching arm or a `CHOOSE` without a witness, such as
`0a9ed0e4`. WarpSpec reports a violation in another initial state, which TLC confirms when
started from that state. These reproduce on `3ba4f18`. In 61, TLC stops on an error evaluating
a disjunct of `Next`, such as `06a690af`, and WarpSpec `6ba9097` reports a violation in a
successor of the same state. `3ba4f18` matches TLC on these 61. corpus98-warpspec had 61 more
of both kinds. The verdict is not wrong, since the specification has the violation, but the
error TLC reports is not reported, and tools that compare exit statuses, as FuzzTLA does,
count a disagreement.
