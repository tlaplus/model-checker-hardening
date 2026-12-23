---
state: open
labels: [irontla]
---

# IronTLA evaluates liveness properties only after the search, so a later violation hides their errors

## Summary

TLC evaluates the state predicates of a liveness property, such as `P` of `P ~> Q` or `<>P`, on
every state as it generates it. An evaluation error in `P` on an initial state therefore stops
TLC before it reaches any invariant violation deeper in the state graph. IronTLA checks liveness
properties only after the search. When the search finds an invariant violation, IronTLA reports
it with exit 12 and never evaluates the property; when it finds none, it reports the property's
error, as TLC does. [`everystate-005`](../everystate/everystate-005.md) is the everystate
counterpart.

Observed with IronTLA `5b91dac` (miolini/irontla `5b91dac5f619cbd7f8817953617c332ed7201331`,
v0.17.1, 2026-12-09) in corpus105-irontla, as the static x86-64 build of `make irontla-build`
(LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1 -deadlock`. The head of
`main`, `8909a10` (2026-12-10), changes only `README.md` and `PROGRESS.md`. The reference is TLC
`308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on
OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `91a90292`. No issue
of miolini/irontla covers it on 2026-12-11.

Partly fixed in [`v1.0.11`](https://github.com/miolini/irontla/releases/tag/v1.0.11) (`7895464e`),
checked against TLC `7c00e6c` on 2026-12-22. The variants above now stop on the error of the
property (exit 75), but an invariant violated on the same state still hides it: with `Init == x =
0` and `Inv == x < 0`, the property `<>(<<TRUE>>[x])` gives exit 12, where TLC exits 255.

## Reproduction

`LivenessAfterSearch.tla`:

```tla
---- MODULE LivenessAfterSearch ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x < 3 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == x < 2
Prop == <<TRUE>>[x] ~> FALSE
====
```

`LivenessAfterSearch.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
PROPERTY Prop
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config LivenessAfterSearch.cfg LivenessAfterSearch.tla
```

IronTLA exits 12 with "Error: Invariant Inv is violated." and a trace to `x = 2`.
`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config LivenessAfterSearch.cfg LivenessAfterSearch`
stops on the initial state with "Attempted to access index 0 of tuple" and exits 255.

### Variants

Each row replaces `Prop`, or drops `INVARIANT Inv` where it says so.

| `Prop` | TLC | IronTLA |
| --- | --- | --- |
| `<<TRUE>>[x] ~> FALSE` | 255, index 0 out of bounds | 12, `Inv` violated |
| `<>(<<TRUE>>[x])` | 255, index 0 out of bounds | 12, `Inv` violated |
| `<<TRUE>>[x] ~> FALSE`, without `INVARIANT Inv` | 255, index 0 out of bounds | 75, "Function applied off-dom" |

### Left on v1.0.11

These variants still differ on `7895464e`; both columns give the exit status.

| Definitions | TLC | IronTLA |
| --- | --- | --- |
| `Inv == x < 0`, `Prop == <>(<<TRUE>>[x])` | 255 | 12 |
| `Inv == x < 2`, `Prop == (x = 0) ~> (<<1>>[x + 1] = 2)` | 255 | 12 |

### Rows at `v1.1.1`

Checked on 2026-12-23 with `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`),
the static x86-64 build of `make irontla-build` run on aarch64 Linux, against TLC `7c00e6c`;
FuzzTLA `53997db1`. `v1.1.1` reports the error of the property in the rows above, with exit 75 for
TLC's 255. In these rows the error and the violation of the invariant are exchanged; the first one
is a regression:

| Definitions | TLC | IronTLA `v1.0.11` | IronTLA `v1.1.1` |
| --- | --- | --- | --- |
| `Prop == <>(<<1>>[x + 1] = 7)`, `Inv == x < 1` | 12 | 12 | 75 |
| `Prop == [](x = 1 => <>(<<1>>[x + 1] = 7))`, `Inv == x < 2` | 255 | 12 | 12 |

The rows are the regression tests `irontla-013-v6` to `irontla-013-v7`. They use `EXTENDS Integers,
Sequences, FiniteSets`, and `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` and `Spec == Init /\
[][Next]_x` where a row does not define them.

## Expected behavior

IronTLA should report the first error or violation that TLC reports. Evaluating the state
predicates of the properties on each new state, as TLC does, would give the same order.

## Impact

In corpus105-irontla, 19 of the 4,397 aggregator deviations are of this class: TLC stops on an
error in the property on an initial state and IronTLA reports a later invariant violation, such
as `01fa5165`. Removing the `PROPERTY` line makes TLC agree with IronTLA on all of them. The
order also costs time: in `bd31ab2a`, TLC finds the violation of `P ~> FALSE` in 4 s, while
IronTLA has to finish the search first, 40,962 states and 201 million transitions, and times out
after 120 s.
