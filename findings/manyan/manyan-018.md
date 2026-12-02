---
state: closed
labels: [manyan]
---

# Manyan drops the prime of a selection whose element is a function of a variable

## Summary

With `G == <<[t \in {1} |-> x]>>[1]`, Manyan evaluates `G'` in the current state instead of
the next one. `G' = G` and `G'[1] = G[1]` are `TRUE` on a step that changes `x`. Selecting
the function from a record with function application, `[f |-> [t \in {1} |-> x]]["f"]`,
behaves alike. Selecting it with `.f`, with `Head`, or as an element of a function does not.

This gives wrong verdicts in both directions. In the reproduction, `y' = G'[1]` assigns the
old value of `x`, and Manyan reports a spurious invariant violation. A property
`[][FALSE]_G` or `[][x' = x]_G` passes, although every step that increments `x` violates
it. A guard `G' # G` disables the step.

Observed with Manyan `v0.19.1` (soasme/manyan `5a9b46a24045f397216034a3a4fb24a0e73a46d0`,
2026-11-29), built with GCC 13.3.0 by `make manyan-build` on aarch64 Linux; corpus94-manyan
ran an x86-64 build of the same revision. It reproduces on soasme/manyan
`8b29a2a8feb9608f38a816d3bc81a8c88e48c3b7` (after `v0.20.2`, 2026-12-01). The reference is
TLC `40a7882` (tlaplus/tlaplus `40a7882d69f4d99c29b431d53345417a17812625`, tla2tools
2026-11-28) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`eac7b85c`.

Fixed in [Manyan v0.20.3](https://github.com/soasme/manyan/releases/tag/v0.20.3), by
`f62184c`.

## Reproduction

`PrimeSel.tla`:

```tla
---- MODULE PrimeSel ----
EXTENDS Integers
VARIABLES x, y
G == <<[t \in {1} |-> x]>>[1]
Init == x = 0 /\ y = 0
Next == x < 2 /\ x' = x + 1 /\ y' = G'[1]
Spec == Init /\ [][Next]_<<x, y>>
Inv == y = x
====
```

`PrimeSel.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
manyan -workers 1 -deadlock -config PrimeSel.cfg PrimeSel.tla
```

Manyan exits 12:

```text
Error: Invariant Inv is violated.
Error: The behavior up to this point is:
State 1: <Initial predicate>
/\ x = 0
/\ y = 0

State 2: <Next line 6, col 9 to line 6, col 41 of module PrimeSel>
/\ x = 1
/\ y = 0
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config PrimeSel.cfg PrimeSel` exits 0
with `Model checking completed. No error has been found.` and 3 distinct states.

### Variants

The rows below use `Next == x < 2 /\ x' = x + 1` over the single variable `x`, with these
definitions:

```tla
F == [t \in {1} |-> x]
G == <<[t \in {1} |-> x]>>[1]
H == [f |-> [t \in {1} |-> x]]["f"]
K == <<F>>[1]
```

| Checked formula | TLC | Manyan |
| --- | --- | --- |
| `PROPERTY [][G' # G]_x` | no error | violated |
| `PROPERTY [][(<<[t \in {1} \|-> x]>>[1])' # <<[t \in {1} \|-> x]>>[1]]_x` | no error | violated |
| `PROPERTY [][K' # K]_x` | no error | violated |
| `PROPERTY [][H' = H]_x` | violated | no error |
| `PROPERTY [][G'[1] = G[1]]_x` | violated | no error |
| `PROPERTY [][FALSE]_H` | violated | no error |
| `PROPERTY [][x' = x]_G` | violated | no error |
| `PROPERTY [][F' # F]_x` | no error | no error |
| `PROPERTY [][FALSE]_([f \|-> [t \in {1} \|-> x]].f)` | violated | violated |
| `PROPERTY [][(Head(<<[t \in {1} \|-> x]>>))' # Head(<<[t \in {1} \|-> x]>>)]_x` | no error | no error |
| `PROPERTY [][([t \in {1} \|-> [u \in {2} \|-> x]][1])' # [t \in {1} \|-> [u \in {2} \|-> x]][1]]_x` | no error | no error |
| `INVARIANT G[1] = 0` | violated | violated |

The last row shows that `G` is evaluated correctly without a prime.

## Expected behavior

Manyan should evaluate a primed selection in the next state, as it does for `.f` and `Head`,
and check the rows above as TLC does.

## Impact

This is a soundness defect: Manyan misses violations and reports spurious ones. In
corpus94-manyan, a 250,000-entry pbt campaign, it decided 1 entry, `abd1778d`, whose property
is

```tla
Prop == []([FALSE]_([field2 |-> [terminalArg13 \in {<<1>>, <<2>>, <<3>>} |-> step]]["field2"]))
```

TLC reports that the action property is violated in the second state, where `step` changes;
Manyan reports no error. Few generated inputs prime such a selection, but specifications that
keep functions of variables in records or tuples and prime them, for example in
`UNCHANGED` or in a subscript, are affected.

## Resolution

Manyan fixed this in
[`f62184c`](https://github.com/soasme/manyan/commit/f62184c78dbecb42309ff33686c3a6c1f2c5d845),
"Fix model-checker-hardening issues manyan-015 through manyan-019", released in
[Manyan v0.20.3](https://github.com/soasme/manyan/releases/tag/v0.20.3) (soasme/manyan
`928f503ae8beb2b25ea358d7ba9e70a8fcf62954`, 2026-12-02), which `main` pins. Its parent
`8b29a2a` fails the reproduction and `f62184c` passes it; both were built with `make
manyan-build`.

Rechecked on 2026-12-02 with `v0.20.3` against TLC `40a7882`: the reproduction and every
variant row give TLC's exit status. FuzzTLA `faacb462`.
