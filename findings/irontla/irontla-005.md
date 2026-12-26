---
state: closed
labels: [irontla]
---

# IronTLA rejects properties with nested temporal operators

## Summary

IronTLA checks a property only if it matches the forms its liveness checker knows, such as
`[]P`, `<>P`, `<>[]P`, `[]<>P` and `P ~> Q` for state predicates `P` and `Q`. Other properties
stop it with "Temporal property not checked: unsupported node" and exit 75, among them
`<>(<>P)`, `[]([]P)`, `<>(P ~> Q)`, `(P ~> Q) ~> R`, `[]P ~> Q` and `<>[]<>P`. TLC checks all of
them. IronTLA's README states that its checker handles "arbitrary `K`-stage nested `<>` chains".

Observed with IronTLA `5b91dac` (miolini/irontla `5b91dac5f619cbd7f8817953617c332ed7201331`,
v0.17.1, 2026-12-09) in corpus105-irontla, as the static x86-64 build of `make irontla-build`
(LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1 -deadlock`. The head of
`main`, `8909a10` (2026-12-10), changes only `README.md` and `PROGRESS.md`. The reference is TLC
`308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on
OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `91a90292`. No issue
of miolini/irontla covers it on 2026-12-11.

Partly fixed in [`v1.0.11`](https://github.com/miolini/irontla/releases/tag/v1.0.11) (`7895464e`),
checked against TLC `7c00e6c` on 2026-12-22. The forms listed here are checked, but others still
stop with "unsupported node", such as `~([]P)`, `<>P ~> Q` and `P ~> []Q`.

## Reproduction

`NestedTemporal.tla`:

```tla
---- MODULE NestedTemporal ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x /\ WF_x(Next)
Prop == <>(<>(x = 2))
====
```

`NestedTemporal.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config NestedTemporal.cfg NestedTemporal.tla
```

IronTLA exits 75:

```text
Error: Temporal property not checked: unsupported node (line 7)
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config NestedTemporal.cfg NestedTemporal`
reports "Model checking completed. No error has been found." and exits 0.

### Variants

Each row replaces `Prop`.

| `Prop` | TLC | IronTLA |
| --- | --- | --- |
| `<>(<>(x = 2))` | 0 | 75, unsupported node |
| `[]([](x < 5))` | 0 | 75, unsupported node |
| `<>(x = 0 ~> x = 2)` | 0 | 75, unsupported node |
| `(x = 0 ~> x = 1) ~> x = 2` | 0 | 75, unsupported node |
| `[](x < 5) ~> x = 2` | 0 | 75, unsupported node |
| `[](<>([](x = 2)))` | 0 | 75, unsupported node |
| `<>[]<>(x = 2)` | 0 | 75, unsupported node |
| `<>(<>FALSE)` | 13, violated | 75, unsupported node |
| `<>[](x = 2)` | 0 | 0 |
| `<>([](x = 2))` | 0 | 0 |
| `[]<>(x = 2)` | 0 | 0 |

### Left on v1.0.11

These variants still differ on `7895464e`; both columns give the exit status.

| Definitions | TLC | IronTLA |
| --- | --- | --- |
| `Prop == ~([](x < 5))` | 13 | 75 |
| `Prop == <>(x = 1) ~> x = 2` | 0 | 75 |
| `Prop == x = 1 ~> [](x > 0)` | 0 | 75 |

### Rows at `v1.1.1`

Checked on 2026-12-23 with `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`),
the static x86-64 build of `make irontla-build` run on aarch64 Linux, against TLC `7c00e6c`;
FuzzTLA `53997db1`. `v1.1.0` gives TLC's result on the rows above. Other combinations of temporal
operators still stop with "unsupported node", exit 75:

| Definitions | TLC | IronTLA `v1.0.11` | IronTLA `v1.1.1` |
| --- | --- | --- | --- |
| `Prop == <>(x = 1) \/ <>(x = 7)` | 13 | 75 | 75 |
| `Prop == [](x < 2) \/ <>(x = 7)` | 13 | 75 | 75 |
| `Prop == []<>(x = 2) => <>(x = 1)` | 0 | 75 | 75 |
| `Prop == <>[]<>(x = 2) ~> (x = 1)` | 13 | 75 | 75 |
| `Prop == \E q \in {1, 2} : [](x < q)` | 12 | 75 | 75 |
| `Prop == []WF_x(x' = x + 1) => <>(x = 2)` | 0 | 75 | 75 |

The rows are the regression tests `irontla-005-v15` to `irontla-005-v20`. They use `EXTENDS
Integers, Sequences, FiniteSets`, and `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` and `Spec ==
Init /\ [][Next]_x` where a row does not define them.

## Expected behavior

IronTLA should check every property that TLC checks, for example by translating the negated
property into a tableau as TLC does, or reject it with a message that names the unsupported
form.

## Impact

In corpus105-irontla, 402 of the 4,397 aggregator deviations stop IronTLA with "unsupported
node": TLC found a counterexample on 253 and passed on 149, such as `1af8a240`,
`Prop == []([](\E q3 \in { TRUE, FALSE }: q3)) ~> FALSE`. 174 more occur where TLC crashed.

On `v1.0.11`, 1,398 entries of corpus117-irontla on which `v1.0.1` agreed with TLC stop with this
error, such as `4c5b9d13`. TLC reports a violated property on 1,395 of them. `v1.0.1` reported a
violation too, but a false one of the invariant in all 42 that were rerun without the property.

## Resolution

IronTLA fixed this in
[`d40b1de8`](https://github.com/miolini/irontla/commit/d40b1de87aa0e52a0635c88d6cf5744df8da72de),
released as `v1.1.3`. `v1.1.2` still fails tests of this finding and `v1.1.3` passes them.
`checkers/irontla` pins `v1.3.1` (miolini/irontla `53fe8412fc72f93b763bebebd84693fbb347cb7e`).

Rechecked on 2026-12-25 with `v1.3.1`, the static x86-64 build of `make irontla-build` run on
x86_64 Linux, against TLC `cc8aa01` (tlaplus/tlaplus `cc8aa015febd8504d74f19b475da489848af9de9`,
tla2tools 2026-12-24): the reproduction and every variant row give TLC's exit status.
FuzzTLA `b7b4710c`.
