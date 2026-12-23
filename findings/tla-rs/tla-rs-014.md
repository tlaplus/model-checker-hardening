---
state: closed
labels: [tla-rs]
---

# tla-rs cannot evaluate a function set with an empty range over an infinite domain

## Summary

`[D -> {}]` is the empty set when `D` is not empty, also when `D` is infinite, and TLC evaluates
it so: `x' \in [STRING -> {}] \union {1}` assigns `1`. tla-rs tries to enumerate `D` and stops with
"cannot enumerate the infinite set STRING", exit 75, where TLC passes. With a finite domain both
tools agree.

This is the defect of [`manyan-020`](../manyan/manyan-020.md), fixed in Manyan v0.21.0.

Observed with tla-rs `ddadc76` (fabracht/tla-rs `ddadc76ad31db8bb522819be0ab6a232f83c281a`,
2026-12-17, the head of `main`), built natively on aarch64 Linux by `make tla-rs-build`, with the
arguments of `generic/tla-rs.toml`. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `b5e72e3a`. No fabracht/tla-rs issue covers it on
2026-12-18.

## Reproduction

`EmptyRange.tla`:

```tla
---- MODULE EmptyRange ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x' \in [STRING -> {}] \union {1}
Spec == Init /\ [][Next]_x
====
```

`EmptyRange.cfg`:

```text
SPECIFICATION Spec
```

```sh
tla --allow-deadlock --config EmptyRange.cfg EmptyRange.tla
```

tla-rs exits 75:

```text
error: cannot enumerate the infinite set STRING
   |
   = note: error occurred while evaluating Next

State when error occurred:
State 0
  x = 0
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config EmptyRange.cfg EmptyRange` exits 0:

```text
Model checking completed. No error has been found.
```

### Variants

The rows of `manyan-020`; each replaces `Next`, the reproduction is the first.

| `Next` | TLC | tla-rs |
| --- | --- | --- |
| `x' \in [STRING -> {}] \union {1}` | 0 | 75 |
| `x' \in [Nat -> {}] \union {1}` | 0 | 0 |
| `x' \in [STRING -> {}]` | 0 | 75 |
| `\E f \in [STRING -> {}] : x' = 1` | 0 | 75 |
| `x' = IF [STRING -> {}] = {} THEN 1 ELSE 2` | 0 | 75 |
| `x' = Cardinality([STRING -> {}])` | 0 | 75 |
| `x' \in [{1, 2} -> {}] \union {1}` | 0 | 0 |

`[Nat -> {}]` passes because tla-rs bounds `Nat` to `0..100` by default; with `--symbolic-integers`
it fails as `STRING` does.

## Expected behavior

tla-rs should evaluate `[D -> {}]` as the empty set without enumerating `D`, as TLC does.

## Impact

Found by running the reproductions of the other generic checkers' findings on tla-rs ([cross-check
report](../../docs/reports/cross-check-generic-checkers.md)). The reproduction of `manyan-020` fails
on tla-rs.

## Resolution

tla-rs fixed this in
[`70d2082b`](https://github.com/fabracht/tla-rs/commit/70d2082bd304fef3f67001d900d5f2cbdbdf4028),
"make set operations on Nat and Int exact". `07c9ed2`, four commits earlier, fails the tests of
this finding. `checkers/tla-rs` pins `527d764` (fabracht/tla-rs
`527d764478527f3fd1d6e083331b664e86a2f49a`).

Rechecked on 2026-12-23 with `527d764`, built by `make tla-rs-build` on aarch64 Linux, against TLC
`7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16): the
reproduction and every variant row give TLC's exit status. So do eight further function sets, such
as `[Nat \X Nat -> {}]`, `[Seq({1}) -> {}]` and a filter over one. FuzzTLA `53997db1`.
