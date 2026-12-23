---
state: closed
labels: [irontla]
---

# IronTLA keeps `[Int -> {3}]` in a state, which TLC cannot fingerprint

## Summary

A function set over a domain TLC cannot enumerate, such as `[Int -> {3}]`, cannot be part of a
state: TLC fails to fingerprint it and exits 75 with "Attempted to enumerate a set of the form
[D -> R],but the domain D: Int cannot be enumerated." IronTLA keeps it in the state and passes,
also inside a set or a tuple. IronTLA `v0.17.1` stopped on `Int` as an undefined identifier
([`irontla-008`](irontla-008.md)), exit 75; the head of `main` evaluates `Int` and keeps the
value.

Observed with IronTLA `0f5c53f` (miolini/irontla `0f5c53fcce70cc42bc23f6c4ba0e1013b5ecd348`, after
`v1.0.8`, the head of `main` on 2026-12-21), the static x86-64 build of `make irontla-build`. No
miolini/irontla issue covers it on 2026-12-21. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `cdcbc467`.

Partly fixed in [`v1.0.11`](https://github.com/miolini/irontla/releases/tag/v1.0.11) (`7895464e`),
checked against TLC `7c00e6c` on 2026-12-22. `[Int -> {3}]` is rejected as in TLC, but `x = Int`,
`x = {Int}` and `x = <<Int>>` are still kept in the state, where TLC exits 75.

## Reproduction

`FcnSetState.tla`:

```tla
---- MODULE FcnSetState ----
EXTENDS Integers
VARIABLE x
Init == x = [Int -> {3}]
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == TRUE
====
```

`FcnSetState.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config FcnSetState.cfg FcnSetState.tla
```

IronTLA exits 0: "Model checking completed. No error has been found."

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config FcnSetState.cfg FcnSetState` exits
75:

```text
Computing initial states...
Error: Attempted to enumerate a set of the form [D -> R],but the domain D:
Int
cannot be enumerated.
While working on the initial state:
x = [Int -> {3}]

Error: TLC was unable to fingerprint.
```

### Variants

Each row replaces `Init`.

| `Init` | TLC | IronTLA `0f5c53f` | IronTLA `v0.17.1` |
| --- | --- | --- | --- |
| `x = [Int -> {3}]` | 75 | 0 | 75, undefined identifier |
| `x = {[Int -> {3}]}` | 75 | 0 | |
| `x = <<[Nat -> {1}]>>` | 75 | 0 | |

### Left on v1.0.11

These variants still differ on `7895464e`; both columns give the exit status.

| Definitions | TLC | IronTLA |
| --- | --- | --- |
| `Init == x = Int` | 75 | 0 |
| `Init == x = {Int}` | 75 | 0 |
| `Init == x = <<Int>>` | 75 | 0 |

## Expected behavior

IronTLA should report the fingerprint error and exit 75, as TLC does.

## Impact

Found by running the regression tests of `manyan-031` on IronTLA, in the second pass of the
[cross-check](../../docs/reports/cross-check-generic-checkers.md#5-second-pass-manyan-030-to-manyan-036):
all 7 tests of `manyan-031` pass in IronTLA's head, where TLC exits 75.

In corpus117-irontla, 83 entries keep `Int` or `Nat` in a state on `v1.0.11`, where TLC stops, such as
`e44a193d`.

## Resolution

IronTLA fixed this in
[`bc0a9d4a`](https://github.com/miolini/irontla/commit/bc0a9d4a1ca0e1f5fc7af59b77eddff3ec4ba4f3),
released as `v1.1.0`. `v1.0.11` fails the tests of this finding and `v1.1.0` passes them.
`checkers/irontla` pins `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`).

Rechecked on 2026-12-23 with `v1.1.1`, the static x86-64 build of `make irontla-build` run on
aarch64 Linux, against TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`,
tla2tools 2026-12-16): the reproduction and every variant row give TLC's exit status. So do ten
further values, such as `{Nat}`, `[a |-> Int]`, `SUBSET Int` and `STRING`. FuzzTLA `53997db1`.
