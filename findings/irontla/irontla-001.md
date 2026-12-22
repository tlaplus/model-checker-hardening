---
state: closed
labels: [irontla]
---

# IronTLA reads `[A]_c` with a constant subscript `c` as `FALSE`, and loses states

## Summary

`[A]_v` abbreviates `A \/ v' = v`. When `v` is a constant expression, such as `FALSE`, `TRUE` or
`1 + 1`, `v' = v` holds on every step, so `[A]_v` equals `TRUE`. IronTLA evaluates `[A]_c` as
`FALSE` when `A` is false. As a conjunct of the next-state action it disables the action, so
IronTLA explores fewer states than TLC and misses invariant violations without any message.
`ENABLED [FALSE]_FALSE`, which is `TRUE`, is `FALSE` in IronTLA, so an invariant built from it
is reported violated where TLC passes. `UNCHANGED FALSE`, which is also `TRUE`, stops IronTLA
with "Failed to evaluate next states." `FALSE' = FALSE` on its own is evaluated correctly.

Observed with IronTLA `5b91dac` (miolini/irontla `5b91dac5f619cbd7f8817953617c332ed7201331`,
v0.17.1, 2026-12-09) in corpus105-irontla, as the static x86-64 build of `make irontla-build`
(LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1 -deadlock`. The head of
`main`, `8909a10` (2026-12-10), changes only `README.md` and `PROGRESS.md`. The reference is TLC
`308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on
OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `91a90292`. No issue
of miolini/irontla covers it on 2026-12-11.

Fixed in [IronTLA v1.0.8](https://github.com/miolini/irontla/releases/tag/v1.0.8), by
[`b836b25e`](https://github.com/miolini/irontla/commit/b836b25eebeebee893f2a669bc1c823c5232aa40)
and
[`d7998f6e`](https://github.com/miolini/irontla/commit/d7998f6ed80097f032b11e2c27bd7d43d40934b8),
and verified on [`v1.0.11`](https://github.com/miolini/irontla/releases/tag/v1.0.11) (`7895464e`)
on 2026-12-22: every reproduction and variant gives the exit status of TLC `7c00e6c`.

## Reproduction

`ConstSubscript.tla`:

```tla
---- MODULE ConstSubscript ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 3 /\ x' = x + 1 /\ [FALSE]_FALSE
Inv == x < 2
====
```

`ConstSubscript.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config ConstSubscript.cfg ConstSubscript.tla
```

IronTLA exits 0 after one state:

```text
Model checking completed. No error has been found.
1 states generated, 1 distinct states found, 0 states left on queue.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config ConstSubscript.cfg ConstSubscript`
reports "Invariant Inv is violated." in the state `x = 2` and exits 12.

### Variants

Each row replaces the last conjunct of `Next`, or `Inv` where it says so.

| Conjunct | TLC | IronTLA |
| --- | --- | --- |
| `[FALSE]_FALSE` | 12, `Inv` violated | 0, 1 state |
| `[x > 5]_TRUE` | 12, `Inv` violated | 0, 1 state |
| `[x > 5]_(1 + 1)` | 12, `Inv` violated | 0, 1 state |
| `FALSE' = FALSE` | 12, `Inv` violated | 12, `Inv` violated |
| `[FALSE]_<<>>` | 12, `Inv` violated | 12, `Inv` violated |
| `UNCHANGED FALSE` | 12, `Inv` violated | 75, "Failed to evaluate next states." |
| `Inv == ENABLED [FALSE]_FALSE`, `Next == x < 2 /\ x' = x + 1` | 0 | 12, `Inv` violated |

## Expected behavior

IronTLA should evaluate `[A]_c` as `A \/ c' = c`, which is `TRUE` for a constant `c`, and
`UNCHANGED c` as `c' = c`, as TLC does.

## Impact

In corpus105-irontla, 3 entries pass on both tools with fewer states in IronTLA, the only
state-count deviations of the campaign, such as `e0bd3c4f`, whose `Next` has the conjunct
`[FALSE]_FALSE`: IronTLA finds 1 state, TLC 6. A constant subscript also occurs in 10 of the 40
deviations that were not attributed to one class. The fuzzer writes constant subscripts often;
in a hand-written specification, the subscript is a constant when it names a constant or a
definition that does not depend on the variables.
