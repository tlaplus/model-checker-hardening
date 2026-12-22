---
state: closed
labels: [irontla]
---

# IronTLA reads a `CASE` without a true arm as `FALSE` in `Init` and `Next`

## Summary

A `CASE` expression none of whose guards holds has no value. TLC stops with "Attempted to
evaluate a CASE with no conditions true." (exit 75), wrapped as "TLC threw an unexpected
exception." when it occurs while computing successor states. IronTLA reports the error where the
`CASE` yields a value, as in `x = (CASE FALSE -> 0)`, or appears in an invariant. As a Boolean
conjunct of the initial predicate or the next-state action, it reads it as `FALSE`: the initial
state does not exist or the action is disabled, and the search goes on without an error.

Observed with IronTLA `5b91dac` (miolini/irontla `5b91dac5f619cbd7f8817953617c332ed7201331`,
v0.17.1, 2026-12-09) in corpus105-irontla, as the static x86-64 build of `make irontla-build`
(LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1 -deadlock`. The head of
`main`, `8909a10` (2026-12-10), changes only `README.md` and `PROGRESS.md`. The reference is TLC
`308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on
OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `91a90292`. No issue
of miolini/irontla covers it on 2026-12-11.

Fixed in [IronTLA v1.0.8](https://github.com/miolini/irontla/releases/tag/v1.0.8), by
[`4d4e59f5`](https://github.com/miolini/irontla/commit/4d4e59f546fa6ab8b8fd3b8cc22f42dc70dbe06b),
and verified on [`v1.0.11`](https://github.com/miolini/irontla/releases/tag/v1.0.11) (`7895464e`)
on 2026-12-22: every reproduction and variant gives the exit status of TLC `7c00e6c`.

## Reproduction

`CaseConjunct.tla`:

```tla
---- MODULE CaseConjunct ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1 /\ (CASE x = 7 -> TRUE)
Inv == TRUE
====
```

`CaseConjunct.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config CaseConjunct.cfg CaseConjunct.tla
```

IronTLA exits 0 with "Model checking completed. No error has been found." and 1 distinct state.
`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config CaseConjunct.cfg CaseConjunct`
reports "TLC threw an unexpected exception." caused by "Attempted to evaluate a CASE with no
conditions true." and exits 75.

### Variants

| Definitions | TLC | IronTLA |
| --- | --- | --- |
| `Next == x < 2 /\ x' = x + 1 /\ (CASE FALSE -> FALSE)` | 75 | 0, 1 state |
| `Init == x = 0 /\ (CASE FALSE -> TRUE)` | 75 | 0, no initial state |
| `Init == x \in {0} /\ (CASE x = 1 -> TRUE)` | 75 | 0, no initial state |
| `Init == x = (CASE FALSE -> 0)` | 75 | 75, "CASE had no matching arm" |
| `Inv == (CASE x = 7 -> TRUE)` | 75 | 76, "CASE had no matching arm" |
| `Next == x < 2 /\ x' = <<1>>[x + 5]` | 75 | 75, "Function applied off-dom" |

## Expected behavior

IronTLA should report a `CASE` without a true arm as an evaluation error in every position, as
TLC does.

## Impact

In corpus105-irontla, 16 of the 4,397 aggregator deviations are a `CASE` without a true arm in
an action or the initial predicate, where TLC fails and IronTLA passes (13) or reports a later
violation (3), such as `0d0f5056`, whose `Next` has the conjunct `(CASE FALSE -> FALSE)`.
