---
state: closed
labels: [irontla]
---

# IronTLA cannot evaluate `ENABLED A` when `A` leaves a variable unassigned

## Summary

`ENABLED A` holds in a state if some next state satisfies `A`. A variable that `A` does not
constrain may take any value in that next state. TLC evaluates `ENABLED (x' = 1)` in a module
with the variables `x` and `y` as `TRUE`. IronTLA stops with "State variable not assigned" and
exit 76 when `A` does not assign every variable, including `ENABLED TRUE`, `ENABLED var0` for a
state predicate, and `ENABLED` of a Boolean operator. Fairness conditions `WF_v(A)` and
`SF_v(A)` evaluate `ENABLED` internally and fail the same way. When `A` assigns no variable and
contains a primed constant, as in `ENABLED [FALSE]_FALSE`, the result is `FALSE` instead; see
[`irontla-001`](irontla-001.md).

Observed with IronTLA `5b91dac` (miolini/irontla `5b91dac5f619cbd7f8817953617c332ed7201331`,
v0.17.1, 2026-12-09) in corpus105-irontla, as the static x86-64 build of `make irontla-build`
(LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1 -deadlock`. The head of
`main`, `8909a10` (2026-12-10), changes only `README.md` and `PROGRESS.md`. The reference is TLC
`308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on
OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `91a90292`. No issue
of miolini/irontla covers it on 2026-12-11.

Fixed in [IronTLA v1.0.8](https://github.com/miolini/irontla/releases/tag/v1.0.8), by
[`d7998f6e`](https://github.com/miolini/irontla/commit/d7998f6ed80097f032b11e2c27bd7d43d40934b8),
and verified on [`v1.0.11`](https://github.com/miolini/irontla/releases/tag/v1.0.11) (`7895464e`)
on 2026-12-22: every reproduction and variant gives the exit status of TLC `7c00e6c`.

## Reproduction

`EnabledUnassigned.tla`:

```tla
---- MODULE EnabledUnassigned ----
EXTENDS Integers
VARIABLES x, y
Init == x = 0 /\ y = 0
Next == x < 2 /\ x' = x + 1 /\ UNCHANGED y
Inv == ENABLED (x' = 1)
====
```

`EnabledUnassigned.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config EnabledUnassigned.cfg EnabledUnassigned.tla
```

IronTLA exits 76:

```text
Error: State variable not assigned (line 6)
Error: Failed to evaluate invariant.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config EnabledUnassigned.cfg EnabledUnassigned`
reports "Model checking completed. No error has been found." with 3 distinct states, and exits 0.

### Variants

Each row replaces `Inv`; the module has the variable `x` only, except where `y` occurs.

| `Inv` | TLC | IronTLA |
| --- | --- | --- |
| `ENABLED (x' = 1)`, variables `x` and `y` | 0 | 76, "State variable not assigned" |
| `ENABLED (x' = 1 /\ y' = 0)`, variables `x` and `y` | 0 | 0 |
| `ENABLED TRUE` | 0 | 76, "State variable not assigned" |
| `ENABLED (FALSE => FALSE)` | 0 | 76, "State variable not assigned" |
| `ENABLED (FALSE' = FALSE)` | 0 | 76, "State variable not assigned" |
| `ENABLED (x' = x)` | 0 | 0 |
| `ENABLED FALSE` | 12, `Inv` violated | 12, `Inv` violated |

## Expected behavior

IronTLA should let a variable that `A` does not constrain take any value when it evaluates
`ENABLED A`, as TLC does, so that `ENABLED (x' = 1)` and `ENABLED TRUE` are `TRUE`.

## Impact

In corpus105-irontla, 148 of the 4,397 aggregator deviations stop IronTLA with "State variable
not assigned" or "Primed variable not assigned": on 91 TLC found a counterexample and on 55 it
passed. An example is `31c2ccfb`, `Inv == ENABLED var0`. 187 more are hidden where TLC also
failed, and 29 where TLC crashed. In 20 of the rerun entries the error points into
`RecursionTLC.tla`: an `ENABLED` of a Boolean recursion operator such as `IntIsEven(step)`, or a
fairness condition over one. 11 of the rerun entries have no `ENABLED`; in the 3 inspected, such
as `2125b347`, the error comes from the fairness condition `WF_var0(A)` of the specification or
a property, with an `A` that assigns no variable.
