---
state: closed
labels: [irontla]
---

# IronTLA reports `Nat` and `Int` as undefined identifiers when used as values

## Summary

IronTLA evaluates `x \in Nat`, `x \in Int` and `S \subseteq Nat`, but any other use of `Nat` or
`Int` as a value, such as `Int \cap {1, 2}`, `{1, 2} \cap Nat` or `Nat = Nat`, stops it with
"Undefined identifier" and exit 76. TLC evaluates these expressions: it intersects an infinite
set with a finite one and compares `Nat` with itself, and it reports an error only where it has
to enumerate the infinite set.

Observed with IronTLA `5b91dac` (miolini/irontla `5b91dac5f619cbd7f8817953617c332ed7201331`,
v0.17.1, 2026-12-09) in corpus105-irontla, as the static x86-64 build of `make irontla-build`
(LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1 -deadlock`. The head of
`main`, `8909a10` (2026-12-10), changes only `README.md` and `PROGRESS.md`. The reference is TLC
`308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on
OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `91a90292`. No issue
of miolini/irontla covers it on 2026-12-11.

Fixed in [IronTLA v1.0.8](https://github.com/miolini/irontla/releases/tag/v1.0.8), by
[`4d4e59f5`](https://github.com/miolini/irontla/commit/4d4e59f546fa6ab8b8fd3b8cc22f42dc70dbe06b),
and verified on [`v1.0.11`](https://github.com/miolini/irontla/releases/tag/v1.0.11) (`7895464e`)
on 2026-12-22: every reproduction and variant gives the exit status of TLC `7c00e6c`. Other
defects with infinite sets remain: [`irontla-024`](irontla-024.md),
[`irontla-032`](irontla-032.md) and [`irontla-035`](irontla-035.md).

## Reproduction

`NatValue.tla`:

```tla
---- MODULE NatValue ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == Int \cap {x} = {x}
====
```

`NatValue.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config NatValue.cfg NatValue.tla
```

IronTLA exits 76:

```text
Error: Undefined identifier (line 6)
Error: Failed to evaluate invariant.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config NatValue.cfg NatValue` reports
"Model checking completed. No error has been found." and exits 0.

### Variants

Each row replaces `Inv`.

| `Inv` | TLC | IronTLA |
| --- | --- | --- |
| `Int \cap {1, 2} = {1, 2}` | 0 | 76, "Undefined identifier" |
| `{1, 2} \cap Nat = {1, 2}` | 0 | 76, "Undefined identifier" |
| `Nat = Nat` | 0 | 76, "Undefined identifier" |
| `{n \in Nat : n < 0} = {}` | 75, cannot enumerate | 76, "Undefined identifier" |
| `1 \in Nat` | 0 | 0 |
| `x \in Int` | 0 | 0 |
| `{x} \subseteq Nat` | 0 | 0 |

## Expected behavior

IronTLA should accept `Nat` and `Int` as values wherever TLC does, and report an error only where
the set has to be enumerated, as TLC does.

## Impact

In corpus105-irontla, 13 of the 4,397 aggregator deviations stop IronTLA with "Undefined
identifier": TLC passed on 7 and found a counterexample on 6, such as `2644a591`,
`Init == var0 \in Int \intersect { 1, 2, 3 } /\ step = 0`. 383 more are hidden where TLC also
failed, mostly where TLC cannot enumerate `Nat` or `Int`, compare them with a finite set, or
keep them in a state, and 12 occur where TLC crashed.
