---
state: closed
labels: [ttla]
---

# ttla finds a set in a set that holds `Nat` without comparing it with `Nat`

## Summary

TLC cannot compare `Nat` with a finite set: `{1} \in {Nat, {1}}` stops it with "Attempted to
compare overridden value Nat with non-overridden value", exit 75. ttla evaluates the membership
to `TRUE` and passes. The same holds for applying a function whose domain holds `Nat` to `{1}`,
as in `[e \in {Nat, {1}} |-> TRUE][{1}]`. Where ttla compares `Nat` with the finite set itself, as
in `Nat # {1}` or in building `{Nat, {1}}`, it reports the error as TLC does.

This is the other side of [`manyan-033`](../manyan/manyan-033.md): Manyan cannot look up `Nat`
where TLC can, and ttla looks up `{1}` where TLC cannot.

Observed with ttla `b0292c2` (voiys/tiger-tla `b0292c241a3d16e2aad0083da78f7b712c27a5a7`, after
`v0.16.0`, the head of `main` on 2026-12-21), built with `make ttla-build` on aarch64 Linux, and
with `v0.15.0` (`0af9205`), the version that `checkers/ttla` then pinned. No voiys/tiger-tla issue covers
it on 2026-12-21. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `cdcbc467`.

## Reproduction

`NatMember.tla`:

```tla
---- MODULE NatMember ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == {1} \in {Nat, {1}}
====
```

`NatMember.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
ttla -workers 1 -deadlock -config NatMember.cfg NatMember.tla
```

ttla exits 0: "Model checking completed. No error has been found."

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config NatMember.cfg NatMember` exits 75:

```text
Computing initial states...
Error: Attempted to compare overridden value Nat with non-overridden value:
{1}
While working on the initial state:
x = 0

Error: TLC was unable to fingerprint.
```

### Variants

Each row replaces `Inv`.

| `Inv` | TLC | ttla |
| --- | --- | --- |
| `{1} \in {Nat, {1}}` | 75 | 0 |
| `[e \in {Nat, {1}} \|-> TRUE][{1}]` | 75 | 0 |
| `[e \in {Nat, {1}} \|-> TRUE][Nat]` | 0 | 0 |
| `Nat # {1}` | 75 | 75 |
| `{Nat, {1}} # {}` | 75 | 75 |
| `1 \in UNION {Int, {1}}` | 75 | 0 |
| `-1 \in UNION {Nat, {1}}` | 75 | 151, equal to `FALSE` |
| `UNION {Int, {1}} = Int` | 75 | 75 |

The last three rows were added on 2026-12-22, with TLC `7c00e6c`, ttla `b0292c2` and FuzzTLA `014eea7d`:
TLC builds `{Int, {1}}` and stops, and ttla tests the membership in each element of the set without
building it. The first of them is the regression test `irontla-023-v12`.

## Expected behavior

ttla should report the comparison error and exit 75, as it does for `Nat # {1}`.

## Impact

Found by running the regression tests of `manyan-033` on ttla, in the second pass of the
[cross-check](../../docs/reports/cross-check-generic-checkers.md#5-second-pass-manyan-030-to-manyan-036):
`manyan-033-v11`, `[e \in {Nat, {1}} |-> x = 0][{1}]`.

## Resolution

ttla fixed this in [`7f8ce25`](https://github.com/voiys/tiger-tla/commit/7f8ce2546de512361d8ea470790918fdf609d9f5),
released in `v0.17.0` (`a88c51798672a8cd686c47cfecefb45d43195422`). Rechecked on 2026-12-23
against TLC `7c00e6c` with FuzzTLA `6c35221ec24cb6b6d1355b8535e6be4e82087d0c`: the reproduction
and every variant give TLC's exit status. So do the additional `irontla-023-v11`,
`irontla-023-v12` and `tla-rs-003-v3` probes. `checkers/ttla` now pins the fixed version.
