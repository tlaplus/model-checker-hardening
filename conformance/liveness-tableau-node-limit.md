# Liveness tableau larger than WarpSpec's node limit

Found while checking the timeouts that the [regression tests](../docs/manual/regression-tests.md)
record, on 2026-12-22, by the hand-written module of
[`tlc-performance-003`](../findings/tlc-performance/tlc-performance-003.md); no campaign has shown it.

To check a temporal property, TLC and WarpSpec translate its negation into a tableau, whose size can
grow exponentially with the number of temporal operators. TLC has no limit on the number of nodes.
WarpSpec allows 4,096 (`MAX_NODES` in `crates/tableau/src/gba.rs`) and refuses a property that needs
more: "the tableau of a liveness check has more than 4096 nodes", exit 1. It suggests
`--skip-liveness`, which checks safety only.

For `Prop` below, a property of 13 temporal operators, TLC passes after about 250 s. Its tableau has
3,400 nodes, fewer than WarpSpec's limit, but WarpSpec builds the tableau in its own way, so the two
numbers cannot be compared. WarpSpec refuses the property after 40 to 77 s. Manyan, ttla, tlx,
everystate and tla-rs pass. IronTLA rejects the form of the property at any size,
[`irontla-005`](../findings/irontla/irontla-005.md).

This is a limit of WarpSpec, not a finding against it: it gives no verdict on the property, names the
reason and exits with an error status. The slow construction in TLC is a finding of its own,
`tlc-performance-003`.

Observed with TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools
2026-12-16) on OpenJDK 25.0.5.1, and WarpSpec `0.4.0` at `67b6b00`
(praveenperera/warpspec `67b6b00dcc2d50fd059a29d8ca277471787706e9`), the revision that the regression
tests record, and at `d7af49c`, the head of its main branch on 2026-12-22, both with `check --cpu
--threads 1` on aarch64 Linux. The other checkers ran at the recorded revisions: Manyan `0d4916a`,
tlx `e5efd88`, ttla `0af9205`, everystate `101535b`, tla-rs `74717cf`, IronTLA `7895464`. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `2317fe02`.

## Representative MWE

```tla
---- MODULE M ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == (x < 5 /\ x' = x + 1) \/ UNCHANGED x
Spec == Init /\ [][Next]_x
P == x >= 0
G == []P \/ (P /\ <>~P)
NotG == <>~P /\ (~P \/ []P)
R == []G \/ [][]G \/ (G /\ <>NotG)
Prop == <>R
====
```

With `SPECIFICATION Spec` and `PROPERTY Prop`:

| `Prop` | TLC | WarpSpec, both revisions |
| --- | --- | --- |
| `<>R` | 0, after about 250 s | 1, more than 4096 nodes |
| `R /\ <>R` | not finished within 110 s | 1, more than 4096 nodes |
| `R` | 0 | 0 |
| `<>[]G` | 0 | 0 |
| `<>(G /\ <>NotG)` | 13 | 13 |

The regression test is `tlc-performance-003-repro`.
