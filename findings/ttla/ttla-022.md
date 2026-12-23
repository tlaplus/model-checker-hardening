---
state: closed
labels: [ttla]
---

# ttla keeps a set that holds an infinite set, such as `[Int -> {3}]` or `Int`, in a state, which TLC cannot fingerprint

## Summary

A function set over a domain TLC cannot enumerate, such as `[Int -> {3}]`, cannot be part of a
state: TLC fails to fingerprint it and exits 75 with "Attempted to enumerate a set of the form
[D -> R],but the domain D: Int cannot be enumerated." ttla reports the same for `x = [Int -> {3}]`
and for a tuple that holds such a set, but it keeps `x = {[Int -> {3}]}`, a set that holds one,
and passes.

Observed with ttla `b0292c2` (voiys/tiger-tla `b0292c241a3d16e2aad0083da78f7b712c27a5a7`, after
`v0.16.0`, the head of `main` on 2026-12-21), built with `make ttla-build` on aarch64 Linux, and
with `v0.15.0` (`0af9205`), the version that `checkers/ttla` then pinned. No voiys/tiger-tla issue covers
it on 2026-12-21. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `cdcbc467`.

## Reproduction

`SetOfFcnSet.tla`:

```tla
---- MODULE SetOfFcnSet ----
EXTENDS Integers
VARIABLE x
Init == x = {[Int -> {3}]}
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == TRUE
====
```

`SetOfFcnSet.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
ttla -workers 1 -deadlock -config SetOfFcnSet.cfg SetOfFcnSet.tla
```

ttla exits 0: "Model checking completed. No error has been found."

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config SetOfFcnSet.cfg SetOfFcnSet` exits
75:

```text
Computing initial states...
Error: Attempted to enumerate a set of the form [D -> R],but the domain D:
Int
cannot be enumerated.
While working on the initial state:
x = {[Int -> {3}]}

Error: TLC was unable to fingerprint.
```

### Variants

Each row replaces `Init`.

| `Init` | TLC | ttla |
| --- | --- | --- |
| `x = {[Int -> {3}]}` | 75 | 0 |
| `x = [Int -> {3}]` | 75 | 75, "Attempted to compute the fingerprint of the non-enumerable" set |
| `x = <<[Nat -> {1}]>>` | 75 | 75 |
| `x = {Int}` | 75 | 0 |
| `x = {{Int}}` | 75 | 0 |
| `x = {Int, Nat}` | 75 | 0 |
| `x = {Seq({1})}`, with `Sequences` | 75 | 0 |
| `x = {STRING}` | 75 | 0 |
| `x = Int` | 75 | 75 |
| `x = <<{Int}>>` | 75 | 75 |

The rows from `x = {Int}` on were added on 2026-12-22, with TLC `7c00e6c`, ttla `b0292c2` and FuzzTLA
`014eea7d`. `x = {Int}` is the regression test `irontla-024-v5`. In `Next`, `x' = {Int}` is reported.

## Expected behavior

ttla should report the fingerprint error and exit 75, as it does for the set alone.

## Impact

Found by running the regression tests of `manyan-031` on ttla, in the second pass of the
[cross-check](../../docs/reports/cross-check-generic-checkers.md#5-second-pass-manyan-030-to-manyan-036):
`manyan-031-v3`.

## Resolution

ttla fixed this in [`7f8ce25`](https://github.com/voiys/tiger-tla/commit/7f8ce2546de512361d8ea470790918fdf609d9f5),
released in `v0.17.0` (`a88c51798672a8cd686c47cfecefb45d43195422`). Rechecked on 2026-12-23
against TLC `7c00e6c` with FuzzTLA `6c35221ec24cb6b6d1355b8535e6be4e82087d0c`: every recorded
variant gives TLC's exit status. The additional `irontla-024-v5` and `manyan-031-v3` probes also
exit 75 as TLC does. `checkers/ttla` now pins the fixed version.
