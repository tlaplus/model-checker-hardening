---
state: closed
labels: [ttla]
---

# ttla evaluates an expensive constant bound in `Next` although the initial predicate is empty

## Summary

TLC does not evaluate `Next` when `Init` has no states. On `Init == x \in {}` and `Next == \E p \in
Pow(1..22) : ...`, TLC exits 0 without computing the four million subsets. ttla `v0.17.0` starts
evaluating the recursive bound and does not finish within 120 seconds. All three storage tiers,
`general`, `bitpack` and `compare`, show the same behavior.

This is a regression from ttla `v0.15.0`, which exits 0 on the reproduction. The source finding is
[`tlx-016`](../tlx/tlx-016.md), which records the same speculative evaluation in tlx. In ttla the
other guards of that finding still prevent evaluation: an initial-state error takes precedence, a
false guard in `Next` keeps the bound lazy, and a state-dependent bound is not evaluated in
advance.

Observed with ttla `v0.17.0` (voiys/tiger-tla `a88c51798672a8cd686c47cfecefb45d43195422`, the head
of `main` on 2026-12-23), built with `make ttla-build` on aarch64 Linux, and compared with the
pinned `v0.15.0` (`0af9205e88dd87715ff86aa307853bd237204952`), the former pin. No voiys/tiger-tla issue found on
2026-12-23 covers it. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `6c35221ec24cb6b6d1355b8535e6be4e82087d0c`.

## Reproduction

`SplitBound.tla`:

```tla
---- MODULE SplitBound ----
EXTENDS Integers, FiniteSets
RECURSIVE Pow(_)
Pow(S) == IF S = {} THEN {{}}
          ELSE LET e == CHOOSE y \in S : TRUE
                   P == Pow(S \ {e})
               IN P \cup {T \cup {e} : T \in P}
VARIABLE x
Init == x \in {}
Next == \E p \in Pow(1..22) : x' = Cardinality(p)
====
```

`SplitBound.cfg`:

```text
INIT Init
NEXT Next
```

```sh
ttla -workers 1 -deadlock -config SplitBound.cfg SplitBound.tla
```

ttla `v0.17.0` prints "Starting..." and does not finish within 120 seconds. With each of `--tier
general`, `--tier bitpack` and `--tier compare`, an external 15-second limit terminates it with exit
124.

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config SplitBound.cfg SplitBound` exits 0
with no states. ttla `v0.15.0` also exits 0, in 7 seconds on the same host.

### Variants

Each row sets `Init` and `Next` in the module above. "timeout" is no result within 120 seconds. The
rows are the regression tests `ttla-036-*`.

| `Init` | `Next` | TLC | ttla `v0.15.0` | ttla `v0.17.0` |
| --- | --- | --- | --- | --- |
| `x \in {}` | `\E p \in Pow(1..22) : x' = Cardinality(p)` | 0 | 0 | timeout |
| `x = CHOOSE y \in {1} : FALSE` | `\E p \in Pow(1..22) : x' = 1` | 75 | 75 | 75 |
| `x = 0` | `x > 5 /\ \E p \in Pow(1..22) : x' = 1` | 0 | 0 | 0 |
| `x = 0` | `x > 5 /\ x' \in Pow(1..22)` | 0 | 0 | 0 |
| `x = 0` | `x > 5 /\ x' = Cardinality(Pow(1..22))` | 0 | 0 | 0 |
| `x = 0` | `x > 5 /\ \E p \in Pow(1..4) : x' = 1` | 0 | 0 | 0 |
| `x = 0` | `x > 5 /\ \E p \in Pow(1..x + 17) : x' = 1` | 0 | 0 | 0 |
| `x = 0` | `x > 5 /\ \E p \in SUBSET (1..22) : x' = 1` | 0 | 0 | 0 |

## Expected behavior

With no initial states, ttla should finish without evaluating `Next`. More generally, it should not
speculatively evaluate a constant whose result TLC never needs, or should bound such evaluation and
fall back to lazy evaluation.

## Impact

A model with no reachable states can spend minutes evaluating an expression that no state needs.
The regression makes the result depend on the cost of an unreachable expression rather than on the
state space.

## Resolution

ttla fixed this in [`c686f9a`](https://github.com/voiys/tiger-tla/commit/c686f9ae1997fd94c9600013b909bb7b8f3e6875),
"fix(eval,liveness,ir): resolve all 8 open fuzztla ttla issues (#686, #715-#718, #720-#722)".
`checkers/ttla` now pins `9071acfd7767e59868e933b07d96bef6188b4393`.

Rechecked on 2026-12-25 with `make ttla-build` (Zig 0.17.1 on aarch64 macOS) via
`script/regression.py` against TLC `7c00e6c` recorded in FuzzTLA `b7b4710c`: the reproduction and
all 8 variant rows (`ttla-036-*`) exit 0 or 75 as TLC does without timing out.
