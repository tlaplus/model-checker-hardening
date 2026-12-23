---
state: open
labels: [irontla]
---

# IronTLA does not check the state-level part of a property

## Summary

A property that is a state predicate, such as `PROPERTY Prop` with `Prop == x = 1`, asserts the
predicate of the initial states. TLC checks it on every initial state and reports "Property Prop
is violated by the initial state" with exit 13. IronTLA does not evaluate it: it reports no
violation, and it reports no error where the predicate cannot be evaluated. The same holds for
the state-level conjunct of a temporal property, such as `x = 1` in `x = 1 /\ []TRUE`.

Observed with IronTLA `5b91dac` (miolini/irontla `5b91dac5f619cbd7f8817953617c332ed7201331`,
v0.17.1, 2026-12-09) in corpus105-irontla, as the static x86-64 build of `make irontla-build`
(LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1 -deadlock`. The head of
`main`, `8909a10` (2026-12-10), changes only `README.md` and `PROGRESS.md`. The reference is TLC
`308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on
OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `91a90292`. No issue
of miolini/irontla covers it on 2026-12-11.

Partly fixed in [`v1.0.11`](https://github.com/miolini/irontla/releases/tag/v1.0.11) (`7895464e`),
checked against TLC `7c00e6c` on 2026-12-22. Each row of the regression tests agrees with TLC, but
the state-level part is still not checked under `\A`: IronTLA passes `\A q \in {1} : x = q /\ [](x
< 9)` with `x = 0`, where TLC exits 13.

## Reproduction

`StatePredProp.tla`:

```tla
---- MODULE StatePredProp ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == x = 1
====
```

`StatePredProp.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config StatePredProp.cfg StatePredProp.tla
```

IronTLA exits 0: "Model checking completed. No error has been found." with 3 distinct states.
`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config StatePredProp.cfg StatePredProp`
reports "Property Prop is violated by the initial state:" with `x = 0`, and exits 13.

### Variants

| `Prop`, configuration | TLC | IronTLA |
| --- | --- | --- |
| `x = 1` | 13, violated by the initial state | 0 |
| `x = 1 /\ []TRUE` | 13, violated | 0 |
| `x = 1`, with `INIT Init` and `NEXT Next` | 13, violated by the initial state | 0 |
| `x = 1`, as `PROPERTIES Prop` | 13, violated by the initial state | 0 |
| `<<TRUE>>[x]` | 75, index 0 out of bounds | 0 |
| `<<TRUE>>[x] /\ []TRUE` | 75, index 0 out of bounds | 0 |
| `[](<<TRUE>>[x])` | 75, index 0 out of bounds | 76, "Function applied off-dom" |
| `x = 0` | 0 | 0 |

### Left on v1.0.11

These variants still differ on `7895464e`; both columns give the exit status.

| Definitions | TLC | IronTLA |
| --- | --- | --- |
| `Prop == \A q \in {1} : x = q /\ [](x < 9)` | 13 | 0 |
| `Prop == IF TRUE THEN x = 1 /\ [](x < 9) ELSE TRUE` | 12 | 75 |

### Rows at `v1.1.1`

Checked on 2026-12-23 with `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`),
the static x86-64 build of `make irontla-build` run on aarch64 Linux, against TLC `7c00e6c`;
FuzzTLA `53997db1`. `v1.1.1` gives TLC's result on the rows above, but does not check a state-level
`\A`, a regression of `v1.1.1`. In the last row it misses the error in the bound:

| Definitions | TLC | IronTLA `v1.0.11` | IronTLA `v1.1.1` |
| --- | --- | --- | --- |
| `Prop == \A q \in {1} : x = q` | 13 | 13 | 0 |
| `Prop == \A q \in {x} : FALSE` | 13 | 13 | 0 |
| `Prop == x = 0 /\ (\A q \in {1} : x = q)` | 13 | 13 | 0 |
| `Prop == \A q \in {Head(<<>>)} : x = q` | 255 | 75 | 0 |

The rows are the regression tests `irontla-002-v11` to `irontla-002-v14`. They use `EXTENDS
Integers, Sequences, FiniteSets`, and `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` and `Spec ==
Init /\ [][Next]_x` where a row does not define them.

## Expected behavior

IronTLA should evaluate the state-level part of a property on every initial state, report a
violation with exit 13 and an evaluation error with exit 75, as TLC does.

## Impact

In corpus105-irontla, 395 of the 4,397 aggregator deviations have a property with a state-level
part that IronTLA does not check; removing the `PROPERTY` line makes TLC agree with IronTLA on
all of them. On 160, TLC reports the property violated and IronTLA passes, such as `479d67f6`,
`Prop == step > step`. On 159, TLC stops on an evaluation error in the property and IronTLA
passes; on 55, IronTLA reports a later invariant violation instead; on 21, TLC reports the
property violated and IronTLA goes on to fail on a later error, such as `e9c3f839`,
`Prop == <<(var0 => FALSE)>>[1]`.
