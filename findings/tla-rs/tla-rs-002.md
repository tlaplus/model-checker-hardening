---
state: open
labels: [tla-rs]
---

# tla-rs cannot assign a variable in `Init` from an expression with `ENABLED`

## Summary

TLC evaluates `ENABLED A` in the initial predicate, also on the right side of an assignment such
as `y = ENABLED (x' = 1)`. tla-rs stops with "undefined variable" and exits 1 when the expression
assigned to a variable in `Init` contains `ENABLED`. The variable it names is one that has no
value yet: the assigned variable itself, or a variable that a later conjunct assigns. tla-rs
evaluates `ENABLED` in `Init` only in a conjunct after every variable has a value.

Observed with tla-rs `3d9db21` (fabracht/tla-rs `3d9db21cd3fb171e175f7ca89f7e4cacd15c782b`,
2026-12-10, version 0.24.13) in corpus104-tls-rs. It reproduces on `8713e0b` (fabracht/tla-rs
`8713e0bb4c279739202bd38192a4367ed904118c`, 2026-12-10, the head of `main`); both were built with
cargo 1.99.1 by `make tla-rs-build` on aarch64 Linux. The reference is TLC `308bdb6`
(tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `84debf75`. No issue of
fabracht/tla-rs covers it on 2026-12-11.

## Reproduction

`EnabledInit.tla`:

```tla
---- MODULE EnabledInit ----
EXTENDS Integers
VARIABLES x, y
Init == x = 0 /\ y = ENABLED (x' = 1)
Next == x < 2 /\ x' = x + 1 /\ UNCHANGED y
Inv == y = TRUE
====
```

`EnabledInit.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
tla --allow-deadlock --config EnabledInit.cfg EnabledInit.tla
```

tla-rs exits 1:

```text
error: undefined variable `y`
   |
   = note: error occurred while evaluating Init
   = help: did you mean `x`?
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config EnabledInit.cfg EnabledInit`
reports "Model checking completed. No error has been found." with 3 distinct states, and exits 0.

### Variants

Each row replaces `Init`. Both tla-rs revisions give the same result.

| `Init` | TLC | tla-rs |
| --- | --- | --- |
| `x = 0 /\ y = ENABLED (x' = 1)` | 0 | 1, undefined variable `y` |
| `y = ENABLED (x' = 1) /\ x = 0` | 0 | 1, undefined variable `x` |
| `x = 0 /\ y \in {ENABLED (x' = 1)}` | 0 | 1, undefined variable `y` |
| `x = 0 /\ y = IF ENABLED (x' = 1) THEN TRUE ELSE FALSE` | 0 | 1, undefined variable `y` |
| `x = 0 /\ y = ENABLED FALSE` | 12, `Inv` violated | 1, undefined variable `y` |
| `x = 0 /\ y = TRUE /\ ENABLED (x' = 1)` | 0 | 0 |
| `x = 0 /\ y = TRUE /\ ~ENABLED FALSE` | 0 | 0 |

## Expected behavior

tla-rs should evaluate `ENABLED A` in an initial assignment with the variables assigned so far,
as TLC does, and compute the initial states.

## Impact

In corpus104-tls-rs, 61 of the 10,159 entries where TLC passed and tla-rs failed stop with
"undefined variable" in `Init`, such as `006cf857`, `Init == var0 = (ENABLED FALSE) /\ step = 0`,
and `0084f08c`, `Init == var0 = (ENABLED ([(~FALSE)]_FALSE)) /\ step = 0`. All 73 rerun entries
with this error have `ENABLED` in `Init`. The aggregator compares only whether tla-rs exits 0,
so the class also hides where TLC finds a counterexample: 4 of 1,000 sampled entries, such as
`ee4d6390`. tlx had the same defect, [`tlx-002`](../tlx/tlx-002.md), since fixed.
