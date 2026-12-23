---
state: closed
labels: [manyan]
---

# Manyan crashes with a segmentation fault when an action conjunct fails after an `\A` over a large set

## Summary

In the next-state relation `(\A i \in 1 .. 100000 : TRUE) /\ x' = CHOOSE n \in {} : TRUE`,
the second conjunct has no value: `CHOOSE` finds no witness. Manyan exhausts its stack and dies
of a segmentation fault, exit 139, without output. With 50,000 elements, or with a 256 MB stack
(`ulimit -s 262144`), it reports TLC's `CHOOSE` error and exits 75. When the later conjunct
evaluates, as `x' = 1`, Manyan passes, also with 1,000,000 elements; when the failing conjunct
comes first, Manyan reports the error.

gdb shows the crash in `frames_push` on top of a chain of `gen_cont` frames that grows with the
bound: Manyan appears to generate the successors of `\A i \in S : A` by a continuation per
element, and the error path pushes one frame more on a stack already near its 8 MB limit.

TLC overflows its own stack on the same relation, from 4,096 elements (`SUBSET (1 .. 12)`), and
reports "This was a Java StackOverflowError", exit 255. With `-Xss64m` TLC reports the `CHOOSE`
error, exit 75. A segmentation fault is worse than either: it prints no diagnostic, and a check
that only reads the exit status cannot tell it from a crash of the tool itself.

Observed with Manyan `v0.30.1` (soasme/manyan `2b31769dbc86ae6edd67c404c53195c6cbb8441a`,
2026-12-19), built with `make manyan-build` on aarch64 Linux; corpus115-manyan runs an x86-64
build of the same revision. It reproduces on `v0.27.0` (`faa057b`), on `v0.31.0` (`0d4916a`), the
version that `checkers/manyan` pins, and on soasme/manyan
`7f00845164cbf26ad6257133ddcd0467dd48853f` (0.32.3), the head of `main` on 2026-12-21. No
soasme/manyan issue covers it on 2026-12-21. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `1c287b17`.

## Reproduction

`ForallThenError.tla`:

```tla
---- MODULE ForallThenError ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == (\A i \in 1 .. 100000 : TRUE) /\ x' = CHOOSE n \in {} : TRUE
====
```

`ForallThenError.cfg`:

```text
INIT Init
NEXT Next
```

```sh
manyan -workers 1 -deadlock -config ForallThenError.cfg ForallThenError.tla
```

Manyan exits 139, a segmentation fault, after:

```text
manyan version 0.32.3
Finished computing initial states: 1 distinct state generated.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config ForallThenError.cfg
ForallThenError` exits 255:

```text
Computing initial states...
Finished computing initial states: 1 distinct state generated at 2026-12-21 19:29:13.
Error: This was a Java StackOverflowError. It was probably the result
of an incorrect recursive function definition that caused TLC to enter
an infinite loop when trying to compute the function or its application
to an element in its putative domain.
Error: The behavior up to this point is:
State 1: <Initial predicate>
x = 0
```

With `java -Xss64m`, TLC exits 75: "TLC threw an unexpected exception", "Attempted to compute the
value of an expression of form CHOOSE x \in S: P, but no element of S satisfied P."

### Variants

Each row replaces `Next`. The Manyan result is the same on `v0.27.0`, `v0.30.1` and `7f00845`.

| `Next` | TLC | Manyan |
| --- | --- | --- |
| `(\A i \in 1 .. 100000 : TRUE) /\ x' = CHOOSE n \in {} : TRUE` | 255, stack overflow | 139 |
| `(\A i \in 1 .. 50000 : TRUE) /\ x' = CHOOSE n \in {} : TRUE` | 255 | 75, the `CHOOSE` error |
| `(\A s \in SUBSET (1 .. 17) : TRUE) /\ x' = CHOOSE n \in {} : TRUE` | 255 | 139 |
| `(\A s \in SUBSET (1 .. 16) : TRUE) /\ x' = CHOOSE n \in {} : TRUE` | 255 | 75 |
| `(\A s \in SUBSET (1 .. 19) : TRUE) /\ x' = 1 \div 0` | 255 | 139 |
| `(\A s \in SUBSET (1 .. 19) : TRUE) /\ x' = 1` | 255 | 0 |
| `(\A i \in 1 .. 1000000 : TRUE) /\ x' = 1` | 255 | 0 |
| `x' = CHOOSE n \in {} : TRUE /\ (\A s \in SUBSET (1 .. 19) : TRUE)` | 75 | 75 |
| `(\E s \in SUBSET (1 .. 19) : s = 1 .. 19) /\ x' = CHOOSE n \in {} : TRUE` | 75 | 75 |
| the first row, Manyan under `ulimit -s 262144` | | 75 |

## Expected behavior

Manyan should report the `CHOOSE` error and exit 75, as it does for smaller bounds. If the
stack is exhausted, it should report that and exit with TLC's status for a crash, 255, rather
than die of a signal.

## Impact

Not met in a corpus. Found while building the module of
[tlc-periodic-liveness-check](../../conformance/tlc-periodic-liveness-check.md), whose first
draft slowed each step with `\A s \in SUBSET (x + 1 .. x + 19) : Cardinality(s) >= 0` before
an action that fails.

## Resolution

Manyan fixed this in
[`d89f3d31`](https://github.com/soasme/manyan/commit/d89f3d319552d3ea216bc864bd045b8dcea83e04),
"The generator's own recursion past the stack is TLC's StackOverflowError with the behavior, not a
crash", released in `v0.33.1`. Its parent `30db473` crashes on the reproduction. TLC itself
overflows its stack on the rows with a large `\A` and exits 255. Where Manyan has enough stack, it
reports the error of the conjunct, exit 75; otherwise it reports the overflow as TLC does.
`checkers/manyan` pins `v0.34.0` (soasme/manyan `81f8aeaf296bb0081879da60eaa384fcaee1913e`).

Rechecked on 2026-12-23 with `v0.34.0`, built by `make manyan-build` on aarch64 Linux, against TLC
`7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16):
Manyan no longer crashes on the reproduction and the variant rows. FuzzTLA `53997db1`.
