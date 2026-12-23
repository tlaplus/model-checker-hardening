---
state: closed
labels: [irontla]
---

# IronTLA treats `WF_v(A)` and `SF_v(A)` as true when `A` leaves a variable unassigned

## Summary

TLC evaluates `ENABLED <<A>>_v` in `WF_v(A)` also if `A` does not say what the next value of some
variable is, as long as `v` does not depend on it. In a module with `x` and `y`, `WF_x(x < 1 /\ x'
= x + 1)` is violated by a behavior that stutters forever at `x = 0`. IronTLA fails to evaluate the
action and gives a wrong verdict in both places where a fairness condition can stand:

- As a property, it passes, exit 0, where TLC exits 13. IronTLA prints "State variable not assigned" after "No error has been found".

- In the specification, it is ignored: IronTLA reports a violation of `<>(x = 1)`, exit 13, which the condition excludes, and prints no other error.

An action that assigns all variables works. [`irontla-003`](irontla-003.md) was the same failure
for `ENABLED A` in a state formula, fixed in `v1.0.11`; the fix does not cover fairness conditions.
[`irontla-034`](irontla-034.md) is about errors that TLC reports too. The six other generic
checkers give TLC's verdict on the first nine rows; tla-rs rejects the last, a known issue
(fabracht/tla-rs#429).

Observed with IronTLA `v1.0.11` (miolini/irontla `7895464e6f9dfe5fe926a0d4d2037859cd41e2f2`, the
head of `main` on 2026-12-21 and the version that `checkers/irontla` pins) and `v1.0.1`
(`99ab9899513f99fb6b4868e0c9e349e5951b3c3d`, the version of corpus117-irontla), as static x86-64
builds of `make irontla-build` (LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers
1 -deadlock`. No miolini/irontla issue covers it on 2026-12-22. The reference is TLC `7c00e6c`
(tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `cfccf7a4`.

## Reproduction

`UnassignedInFairness.tla`:

```tla
---- MODULE UnassignedInFairness ----
EXTENDS Integers
VARIABLES x, y
Init == x = 0 /\ y = 0
Next == UNCHANGED <<x, y>>
Spec == Init /\ [][Next]_<<x, y>>
Prop == WF_x(x < 1 /\ x' = x + 1)
====
```

`UnassignedInFairness.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config UnassignedInFairness.cfg UnassignedInFairness.tla
```

IronTLA exits 0:

```text
Model checking completed. No error has been found.
Error: State variable not assigned (line 7)
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config UnassignedInFairness.cfg
UnassignedInFairness` exits 13:

```text
Error: Temporal property Prop was violated.
```

### Variants

Each row gives the definitions that differ from the module above, with `y` as the second variable.
The rows are the regression tests `irontla-038-*`.

| Definitions | TLC | IronTLA `v1.0.1` | IronTLA `v1.0.11` |
| --- | --- | --- | --- |
| `Prop == WF_x(x < 1 /\ x' = x + 1)` | 13, violated | 0 | 0 |
| `Prop == SF_x(x < 1 /\ x' = x + 1)` | 13, violated | 0 | 0 |
| `Prop == WF_<<x>>(x < 1 /\ x' = x + 1)` | 13, violated | 0 | 0 |
| `Prop == WF_x(x < 1 /\ x' = x + 1 /\ y' = y)` | 13, violated | 13, violated | 13, violated |
| `Prop == WF_x(x < 1 /\ x' = x + 1) /\ [](x < 5)` | 13, violated | 0 | 0 |
| `Next == x < 3 /\ x' = x + 1 /\ y' = y`, `Prop == WF_y(y < 1 /\ y' = y + 1)` | 13, violated | 0 | 0 |
| `Prop == <>(x = 1)`, `Spec == Init /\ [][Next]_<<x, y>> /\ WF_x(x < 1 /\ x' = x + 1)` | 0 | 13, violated | 13, violated |
| `Prop == <>(x = 1)`, `Spec == Init /\ [][Next]_<<x, y>> /\ WF_x(x < 1 /\ x' = x + 1 /\ y' = y)` | 0 | 0 | 0 |
| `Next == (x < 1 /\ x' = x + 1 /\ y' = y) \/ UNCHANGED <<x, y>>`, `Prop == <>(x = 1)`, `Spec == Init /\ [][Next]_<<x, y>> /\ WF_x(x < 1 /\ x' = x + 1)` | 0 | 0 | 0 |
| `Prop == WF_FALSE(x < 1)` | 0 | 0 | 0 |

## Expected behavior

IronTLA should evaluate `ENABLED <<A>>_v` as in a state formula, where an unassigned variable may
take any value. If it cannot evaluate a fairness condition, it should exit with an error status.

## Impact

IronTLA hides a violated fairness property, or reports a false counterexample. Actions that leave
variables unassigned are common in fairness conditions on a part of the system. In
corpus117-irontla, 2,143 passing entries print the error on `v1.0.11`, such as `07a320c8`. Their
conditions have a constant subscript, as in `WF_FALSE(P)`, and hold for any `P`, so the verdict is
right by accident.

## Resolution

IronTLA fixed this in
[`bc0a9d4a`](https://github.com/miolini/irontla/commit/bc0a9d4a1ca0e1f5fc7af59b77eddff3ec4ba4f3),
released as `v1.1.0`. `v1.0.11` fails the tests of this finding and `v1.1.0` passes them.
`checkers/irontla` pins `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`).

Rechecked on 2026-12-23 with `v1.1.1`, the static x86-64 build of `make irontla-build` run on
aarch64 Linux, against TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`,
tla2tools 2026-12-16): the reproduction and every variant row give TLC's exit status. So do four
further conditions, such as `[]<><<A>>_x` and `SF_<<x>>(A)` in the specification. If the subscript
reads the unassigned variable, IronTLA still differs, [`irontla-042`](irontla-042.md). FuzzTLA
`53997db1`.
