---
state: closed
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

Fixed in WarpSpec by `d49e2a1c` and `1627c6e3`; WarpSpec `e9becb8b` gives TLC's exit status on
the reproduction and every variant row.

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

## Resolution

WarpSpec fixed this in two commits, each built with `cargo build --release --locked -p
warpspec` on aarch64 Linux and run with the CPU preset (`check --cpu`):

1. `d49e2a1c` (praveenperera/warpspec `d49e2a1cda22314d3b63d63c395d849308d44df8`, "Speed up
   JIT liveness, fix print order and --continue init checks", #143, 2026-12-05) orders the
   checks of initial states as TLC does: it exits 75 on the reproduction and on the first two
   rows, where its parent `4e77151c` exits 12.
2. `1627c6e3` (`1627c6e39dd0665fe72ebc3ad34988574321191c`, "Split specs and run more models as
   TLC does", #139, 2026-12-06) does so for successors: it exits 76 on the third row and 12 on
   the fifth, where its parent `2fdae250` exits 12 and 75.

Rechecked on 2026-12-09 with WarpSpec `e9becb8b` (praveenperera/warpspec
`e9becb8b3eddc1b08e9b7204644ec5216f7d6720`, the head of `master` after v0.3.2), which `main`
pins, against TLC `ee917f6` (tlaplus/tlaplus `ee917f66ce5cd75fe18845f5fdd9aa0dbdf41e9c`,
tla2tools 2026-12-06), with the CPU preset and with `--cpu-backend jit`: the reproduction and
every variant row give TLC's exit status and the state TLC reports. With `x = 3` in place of
`x = 1` in `Inv`, both tools still report the violation at `x = 1`.

Of the 61 corpus98-warpspec entries of this finding, 54 give TLC's exit status; one,
`5220106a`, is refused with exit 1. The other six involve a temporal `PROPERTY`, not an
invariant, and are other defects: five, such as `4d6261fa`, label a `[]P` that TLC therefore
checks after the search, which is [`warpspec-007`](warpspec-007.md), and `4c70017f` is
[`warpspec-008`](warpspec-008.md). corpus99-warpspec-gpu was not rerun. FuzzTLA `918a990f`.
