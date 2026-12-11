---
state: open
labels: [irontla]
---

# IronTLA evaluates `A` of a property `[][A]_v` only on steps that change `v`

## Summary

`[A]_v` abbreviates `A \/ v' = v`. TLC evaluates `A` first on every step of a property
`[][A]_v`, so an evaluation error in `A` stops it even on a step that leaves `v` unchanged.
IronTLA evaluates `v' = v` first and does not evaluate `A` on such steps, so the error is never
reported. With a constant subscript, such as `[][A]_FALSE`, IronTLA never evaluates `A`.
[`tla-rs-005`](../tla-rs/tla-rs-005.md) is the tla-rs counterpart.

Observed with IronTLA `5b91dac` (miolini/irontla `5b91dac5f619cbd7f8817953617c332ed7201331`,
v0.17.1, 2026-12-09) in corpus105-irontla, as the static x86-64 build of `make irontla-build`
(LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1 -deadlock`. The head of
`main`, `8909a10` (2026-12-10), changes only `README.md` and `PROGRESS.md`. The reference is TLC
`308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on
OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `91a90292`. No issue
of miolini/irontla covers it on 2026-12-11.

## Reproduction

`BoxActionStutter.tla`:

```tla
---- MODULE BoxActionStutter ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 1
Next == x < 3 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == [][<<TRUE>>[x - 1]]_FALSE
====
```

`BoxActionStutter.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config BoxActionStutter.cfg BoxActionStutter.tla
```

IronTLA exits 0, "Model checking completed. No error has been found." with 3 distinct states.
`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config BoxActionStutter.cfg BoxActionStutter`
reports "Evaluating action property Prop failed." with "Attempted to access index 0 of tuple",
and exits 75.

### Variants

Each row replaces `Prop`.

| `Prop` | TLC | IronTLA |
| --- | --- | --- |
| `[][<<TRUE>>[x - 1]]_FALSE` | 75 | 0 |
| `[][<<TRUE>>[x - 1]]_(x > 100)` | 75 | 0 |
| `[][<<TRUE>>[x - 1]]_x` | 75 | 75, "Function applied off-dom" |
| `[][x' = x]_(x > 100)` | 0 | 0 |

## Expected behavior

IronTLA should evaluate `A` of `[][A]_v` on every step, as TLC does, or at least report its
evaluation errors.

## Impact

In corpus105-irontla, 18 of the 4,397 aggregator deviations are of this class: TLC reports
"Evaluating action property Prop failed" and IronTLA passes (17) or reports an invariant
violation (1), such as `99c8b259`, `Prop == []([<<TRUE, FALSE>>[step]]_FALSE)`. Removing the
`PROPERTY` line makes TLC agree with IronTLA on all of them.
