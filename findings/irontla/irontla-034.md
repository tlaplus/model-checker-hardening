---
state: open
labels: [irontla]
---

# IronTLA ignores evaluation errors in the actions of fairness conditions, `[]<><<A>>_v` and `<>[][A]_v`

## Summary

When the liveness check of TLC cannot evaluate `A` or `v` in `WF_v(A)`, `SF_v(A)`, `<<A>>_v` or
`[A]_v`, TLC stops with exit 255 ([`tlc-010`](../TLC/tlc-010.md) is about this status). IronTLA
treats the failed evaluation as a value and gives a verdict: it passes fairness properties and
`<>[][A]_v`, exit 0, and reports `[]<><<A>>_v` as violated, exit 13. For fairness conditions it
prints the error after "No error has been found" and still exits 0; for the others it prints
nothing. An error in a fairness condition of the specification is ignored in the same way.

IronTLA reports the error, exit 75, when a state predicate `P` of `<>P` or `P ~> Q` fails, and in
the action property `[][A]_v`.

Observed with IronTLA `v1.0.11` (miolini/irontla `7895464e6f9dfe5fe926a0d4d2037859cd41e2f2`, the
head of `main` on 2026-12-21) and `v1.0.1` (`99ab9899513f99fb6b4868e0c9e349e5951b3c3d`, the version
that corpus117-irontla runs and `checkers/irontla` pinned then), as static x86-64 builds of `make
irontla-build` (LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1 -deadlock`. No
miolini/irontla issue covers it on 2026-12-22. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `e7a6da78`.

## Reproduction

`ActionErrorInLiveness.tla`:

```tla
---- MODULE ActionErrorInLiveness ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == WF_x(<<1>>[2] = 1)
====
```

`ActionErrorInLiveness.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config ActionErrorInLiveness.cfg ActionErrorInLiveness.tla
```

IronTLA exits 0:

```text
Model checking completed. No error has been found.
Error: Function applied off-dom (line 7)
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config ActionErrorInLiveness.cfg
ActionErrorInLiveness` exits 255:

```text
Error: The behavior up to this point is:
```

### Variants

Each row gives the definitions that differ from the module above. The rows are the regression tests
`irontla-034-*`.

| Definitions | TLC | IronTLA `v1.0.1` | IronTLA `v1.0.11` |
| --- | --- | --- | --- |
| `Prop == WF_x(<<1>>[2] = 1)` | 255 | 0 | 0 |
| `Prop == SF_x(<<1>>[2] = 1)` | 255 | 0 | 0 |
| `Prop == WF_x(<<1>>[x + 1] = 1 /\ x' = x + 1)` | 255 | 0 | 0 |
| `Prop == WF_(<<1>>[x + 1])(x < 2 /\ x' = x + 1)` | 255 | 0 | 0 |
| `Prop == WF_x(CASE FALSE -> TRUE)` | 255 | 0 | 0 |
| `Prop == <>[][<<1>>[2] = 1]_x` | 255 | 0 | 0 |
| `Prop == <>[][x' = <<1>>[x + 1]]_x` | 255 | 0 | 0 |
| `Prop == <>[][x' = x]_(<<1>>[2])` | 255 | 0 | 0 |
| `Prop == []<><<<<1>>[2] = 1>>_x` | 255 | 13, violated | 13, violated |
| `Prop == []<><<x' = <<1>>[x + 1]>>_x` | 255 | 13, violated | 13, violated |
| `Prop == <>(<<1>>[2] = 1)` | 255 | 75, error | 75, error |
| `Prop == [][x' = <<1>>[x + 2]]_x` | 75, error | 75, error | 75, error |
| `Prop == <>(x = 0)`, `Spec == Init /\ [][Next]_x /\ WF_x(<<1>>[2] = 1 /\ x' = x + 1)` | 255 | 0 | 0 |
| `Prop == <>(x = 9)`, `Spec == Init /\ [][Next]_x /\ WF_x(<<1>>[2] = 1 /\ x' = x + 1)` | 255 | 13, violated | 13, violated |

### Rows at `v1.1.1`

Checked on 2026-12-23 with `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`),
the static x86-64 build of `make irontla-build` run on aarch64 Linux, against TLC `7c00e6c`;
FuzzTLA `53997db1`. `v1.1.0` and `v1.1.1` report the errors of the rows above, with exit 75 for
TLC's 255. These rows still give a verdict:

| Definitions | TLC | IronTLA `v1.0.11` | IronTLA `v1.1.1` |
| --- | --- | --- | --- |
| `Prop == []<><<FALSE>>_(<<1>>[x + 1])` | 255 | 13 | 13 |
| `Spec == Init /\ [][Next]_x /\ SF_x(<<1, 2>>[x + 1] = 1 /\ x' = x + 1)`, `Prop == <>(x = 0)` | 255 | 0 | 0 |

The rows are the regression tests `irontla-034-v15` to `irontla-034-v16`. They use `EXTENDS
Integers, Sequences, FiniteSets`, and `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` and `Spec ==
Init /\ [][Next]_x` where a row does not define them.

## Expected behavior

IronTLA should stop with a nonzero exit status for an evaluation error, such as 75, and give no
verdict.

## Impact

A script that reads the exit status takes a specification with an undefined fairness condition or
property for a checked one. In corpus117-irontla, 296 entries on which TLC exits 255 print an error
and exit 0 on `v1.0.11`, such as `c1071949`, 275 of them also on `v1.0.1`.
