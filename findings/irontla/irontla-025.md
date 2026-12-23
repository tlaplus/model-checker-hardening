---
state: closed
labels: [irontla]
---

# IronTLA ignores stuttering when it checks `<>P`, `[]<>P` and fairness properties

## Summary

A behavior of `Init /\ [][Next]_x` may stop in any state and stutter forever. Without a fairness
condition, `<>(x = 1)` is therefore violated by the behavior that never leaves `x = 0`. TLC reports
it, exit 13. IronTLA passes `<>P`, `[]<>P`, `WF_v(A)` and `SF_v(A)` as if every enabled step were
eventually taken.

`scc_analyze` in `src/checker.ll` accepts a strongly connected component of a single state only if
the state has a self-loop or no successor, or if the property is of a form listed as sensitive to
stuttering. The list holds `P ~> Q` and `<>[]P`, whose violations are found, but not the forms
above. If `Next` has an explicit stuttering disjunct, such as `\/ UNCHANGED x`, every state has a
self-loop and IronTLA agrees with TLC.

Observed with IronTLA `v1.0.11` (miolini/irontla `7895464e6f9dfe5fe926a0d4d2037859cd41e2f2`, the
head of `main` on 2026-12-21) and `v1.0.1` (`99ab9899513f99fb6b4868e0c9e349e5951b3c3d`, the version
that corpus117-irontla runs and `checkers/irontla` pinned then), as static x86-64 builds of `make
irontla-build` (LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1 -deadlock`. No
miolini/irontla issue covers it on 2026-12-22. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `e7a6da78`.

## Reproduction

`ImplicitStuttering.tla`:

```tla
---- MODULE ImplicitStuttering ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == <>(x = 1)
====
```

`ImplicitStuttering.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config ImplicitStuttering.cfg ImplicitStuttering.tla
```

IronTLA exits 0:

```text
Model checking completed. No error has been found.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config ImplicitStuttering.cfg
ImplicitStuttering` exits 13:

```text
Error: Temporal property Prop was violated.
```

### Variants

Each row gives the definitions that differ from the module above. The rows are the regression tests
`irontla-025-*`.

| Definitions | TLC | IronTLA `v1.0.1` | IronTLA `v1.0.11` |
| --- | --- | --- | --- |
| `Prop == <>(x = 1)` | 13, violated | 0 | 0 |
| `Prop == <>(x = 2)` | 13, violated | 0 | 0 |
| `Prop == <>(x > 0)` | 13, violated | 0 | 0 |
| `Prop == L :: <>(x = 1)` | 13, violated | 0 | 0 |
| `Prop == \A q \in {1, 2} : <>(x = q)` | 13, violated | 0 | 0 |
| `Prop == []<>(x = 2)` | 13, violated | 0 | 0 |
| `Prop == WF_x(x < 2 /\ x' = x + 1)` | 13, violated | 0 | 0 |
| `Prop == SF_x(x < 2 /\ x' = x + 1)` | 13, violated | 0 | 0 |
| `Next == x' = 1 - x`, `Prop == <>(x = 1)` | 13, violated | 0 | 0 |
| `Next == x' = 1 - x`, `Prop == []<>(x = 1)` | 13, violated | 0 | 0 |
| `Next == (x < 2 /\ x' = x + 1) \/ UNCHANGED x`, `Prop == <>(x = 1)` | 13, violated | 13, violated | 13, violated |
| `Prop == x = 0 ~> x = 1` | 13, violated | 13, violated | 13, violated |
| `Prop == <>[](x = 2)` | 13, violated | 13, violated | 13, violated |
| `Prop == <>(x = 9)` | 13, violated | 13, violated | 13, violated |

## Expected behavior

IronTLA should treat every reachable state as having a stuttering step, for every form of property,
unless the fairness conditions of the specification exclude it.

## Impact

IronTLA reports success for liveness properties that do not hold, with exit 0 and no warning, in
the common case of a specification whose fairness condition was forgotten. No entry of
corpus117-irontla shows it, because the generated `Next` always has the disjunct `UNCHANGED` of all
variables; the shape was found with hand-written probes of the campaign's other deviations.

## Resolution

IronTLA fixed this in
[`bc0a9d4a`](https://github.com/miolini/irontla/commit/bc0a9d4a1ca0e1f5fc7af59b77eddff3ec4ba4f3),
released as `v1.1.0`. `v1.0.11` fails the tests of this finding and `v1.1.0` passes them.
`checkers/irontla` pins `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`).

Rechecked on 2026-12-23 with `v1.1.1`, the static x86-64 build of `make irontla-build` run on
aarch64 Linux, against TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`,
tla2tools 2026-12-16): the reproduction and every variant row give TLC's exit status. So do six
further properties, such as `<>[](x > 0)` and `<>(x = 2)` with a partial fairness condition.
FuzzTLA `53997db1`.
