---
state: closed
labels: [manyan]
---

# Manyan exits 255 on a state value `[D -> {v}]` over an infinite domain where TLC exits 75

## Summary

A function set over a domain that TLC cannot enumerate, such as `[Int -> {3}]`, cannot be part
of a state: TLC fails to fingerprint it, prints "TLC was unable to fingerprint." with the reason
"Attempted to enumerate a set of the form [D -> R],but the domain D: Int cannot be enumerated.",
and exits 75. When the range has one element, Manyan prints the same reason as "TLC threw an
unexpected exception." and exits 255, TLC's status for a crash. With a range of two or more
elements, or an infinite range, Manyan gives TLC's message and exit 75.

[`manyan-019`](manyan-019.md) was the same status difference for a standard-module error in a
function value of the next state; it is fixed.

Observed with Manyan `v0.27.0` (soasme/manyan `faa057ba01223cb2b23511bc136f6e598b12036e`,
2026-12-14), the version that corpus114-manyan runs as an x86-64 build, and rerun on aarch64
builds of `make manyan-build`. It reproduces on soasme/manyan
`29cd986ca668d40356ae45b575b981aaa72a2da6` (after `v0.30.1`, the head of `main` on 2026-12-19),
and on `v0.30.1` (`2b31769`), the version that `checkers/manyan` pins.
No soasme/manyan issue covers it on 2026-12-19. The reference is TLC `7c00e6c`
(tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `b5e72e3a`.

Fixed in [Manyan v0.31.0](https://github.com/soasme/manyan/releases/tag/v0.31.0), by
[`cc0a3a00`](https://github.com/soasme/manyan/commit/cc0a3a00): a set `[D -> {v}]` over a `D` that
cannot be enumerated, which TLC takes for finite, is printed as written and reported as a value TLC
cannot fingerprint. Every row of the variants table gives TLC's exit status.

## Reproduction

`SingletonFcnSet.tla`:

```tla
---- MODULE SingletonFcnSet ----
EXTENDS Integers
VARIABLE x
Init == x = [Int -> {3}]
Next == UNCHANGED x
====
```

`SingletonFcnSet.cfg`:

```text
INIT Init
NEXT Next
```

```sh
manyan -workers 1 -deadlock -config SingletonFcnSet.cfg SingletonFcnSet.tla
```

Manyan exits 255:

```text
Error: TLC threw an unexpected exception.
This was probably caused by an error in the spec or model.
See the User Output or TLC Console for clues to what happened.
The exception was a java.lang.RuntimeException
: Attempted to enumerate a set of the form [D -> R],but the domain D:
Int
cannot be enumerated.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config SingletonFcnSet.cfg
SingletonFcnSet` exits 75:

```text
Computing initial states...
Error: Attempted to enumerate a set of the form [D -> R],but the domain D:
Int
cannot be enumerated.
While working on the initial state:
x = [Int -> {3}]

Error: TLC was unable to fingerprint.

Fingerprint Stack Trace:
0) line 4, col 13 to line 4, col 24 of module SingletonFcnSet

Reason:
Attempted to enumerate a set of the form [D -> R],but the domain D:
Int
cannot be enumerated.
1 states generated, 0 distinct states found, 0 states left on queue.
```

### Variants

Each row replaces `Init`, or `Next` where stated. The result is the same on `v0.27.0` and
`29cd986`.

| `Init` | TLC | Manyan |
| --- | --- | --- |
| `x = [Int -> {3}]` | 75, unable to fingerprint | 255, unexpected exception |
| `x = [Nat -> {3}]`, `x = [STRING -> {3}]` | 75 | 255 |
| `x = {[Int -> {3}]}`, `x = <<[Nat -> {1}]>>` | 75 | 255 |
| `x = [Int -> {3, 4}]`, `x = [Int -> Int]` | 75 | 75 |
| `x = [{1} -> Int]` | 75, the range cannot be enumerated | 75 |
| `x = Int`, `x = Seq({1})` | 75, a variable contains `Int` or `Seq({1})` | 75 |
| `x = 0`, `Next == x' = [Int -> {3}]` | 75, unexpected exception | 75 |

## Expected behavior

Manyan should report the fingerprint error and exit 75, as it does for a range of more than one
element.

## Impact

In corpus114-manyan, 1 of the Manyan crashes where TLC did not crash, at 1,001,101 entries:
`0e9cd46b`, whose initial predicate assigns `var0 = [Int -> {3}]`. Exit 255 marks a crash in
TLC's conventions, so FuzzTLA files the entry as a Manyan crash.
