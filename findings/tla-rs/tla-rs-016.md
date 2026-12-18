---
state: open
labels: [tla-rs]
---

# tla-rs cannot evaluate `(ENABLED P)'` in the next-state action

## Summary

For a state predicate `P`, `(ENABLED P)'` is `ENABLED P` evaluated in the next state, which equals
`P'`. TLC evaluates it so, assigns `c' = TRUE` and reports the invariant `c = FALSE` violated, exit
12. tla-rs stops with "cannot evaluate `$primed'`: c has no next-state value here", exit 75.

This is the reproduction of [`tlx-008`](../tlx/tlx-008.md), fixed in tlx, where tlx evaluated
`ENABLED P` in the current state.

Observed with tla-rs `ddadc76` (fabracht/tla-rs `ddadc76ad31db8bb522819be0ab6a232f83c281a`,
2026-12-17, the head of `main`), built natively on aarch64 Linux by `make tla-rs-build`, with the
arguments of `generic/tla-rs.toml`. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `b5e72e3a`. No fabracht/tla-rs issue covers it on
2026-12-18.

## Reproduction

`EnabledPrime.tla`:

```tla
---- MODULE EnabledPrime ----
VARIABLES b, c
Init == b = FALSE /\ c = FALSE
Next == b = FALSE /\ b' = TRUE /\ c' = (ENABLED b)'
Inv == c = FALSE
====
```

`EnabledPrime.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
tla --allow-deadlock --config EnabledPrime.cfg EnabledPrime.tla
```

tla-rs exits 75:

```text
error: cannot evaluate `$primed'`: c has no next-state value here (undefined variable 'c', did you mean 'b'?)
   |
   = note: error occurred while evaluating Next

State when error occurred:
State 0
  b = false
  c = false
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config EnabledPrime.cfg EnabledPrime` exits
12:

```text
Error: Invariant Inv is violated.
Error: The behavior up to this point is:
State 1: <Initial predicate>
/\ b = FALSE
/\ c = FALSE

State 2: <Next line 4, col 9 to line 4, col 51 of module EnabledPrime>
/\ b = TRUE
```

### Variants

Each row replaces `Next`; the reproduction is the first.

| `Next` | TLC | tla-rs |
| --- | --- | --- |
| `b = FALSE /\ b' = TRUE /\ c' = (ENABLED b)'` | 12 | 75 |
| `b = FALSE /\ b' = TRUE /\ c' = b'` | 12 | 12 |
| `b = FALSE /\ b' = TRUE /\ c' = (ENABLED (b = TRUE))'` | 12 | 75 |
| `b = FALSE /\ b' = TRUE /\ c' = ENABLED b` | 0 | 0 |
| `b = FALSE /\ b' = TRUE /\ c' = (b = TRUE)'` | 12 | 12 |

## Expected behavior

tla-rs should evaluate `(ENABLED P)'` in the next state, as TLC does.

## Impact

Found by running the reproductions of the other generic checkers' findings on tla-rs ([cross-check
report](../../docs/reports/cross-check-generic-checkers.md)). The reproduction of `tlx-008` fails on
tla-rs.
