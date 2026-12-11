---
state: open
labels: [tla-rs]
---

# tla-rs evaluates `0^0` and integers outside TLC's 32-bit range, where TLC stops

## Summary

TLC reports `0^0 is undefined.`, stops on arithmetic whose result leaves the range
-2^31..2^31-1 ("Overflow when computing 2^40"), and rejects integer literals outside that range
("TLC can't handle a number this big"), each with exit 75 or 255. tla-rs gives `0^0` the value 1
and computes with 64-bit integers, so it passes or finds a counterexample where TLC reports an
error. tla-rs stops with "integer overflow" only past 64 bits.

Observed with tla-rs `3d9db21` (fabracht/tla-rs `3d9db21cd3fb171e175f7ca89f7e4cacd15c782b`,
2026-12-10, version 0.24.13) in corpus104-tls-rs. It reproduces on `8713e0b` (fabracht/tla-rs
`8713e0bb4c279739202bd38192a4367ed904118c`, 2026-12-10, the head of `main`), with and without
`--symbolic-integers`; both were built with cargo 1.99.1 by `make tla-rs-build` on aarch64 Linux.
The reference is TLC `308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`,
tla2tools 2026-12-11) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved.
FuzzTLA `84debf75`. fabracht/tla-rs#330 covers numbers over 32 bits in `ASSUME` only.

## Reproduction

`ZeroPower.tla`:

```tla
---- MODULE ZeroPower ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == x^x >= 1
====
```

`ZeroPower.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
tla --allow-deadlock --config ZeroPower.cfg ZeroPower.tla
```

tla-rs reports "Model checking complete. No errors found." with 3 reachable states, and exits 0.

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config ZeroPower.cfg ZeroPower` exits 75:

```text
Error: 0^0 is undefined.
Error: The error occurred when TLC was evaluating the nested
expressions at the following positions:
0. Line 4, column 9 to line 4, column 13 in ZeroPower
1. Line 6, column 8 to line 6, column 15 in ZeroPower
```

### Variants

Each row replaces `Inv`. Both tla-rs revisions give the same result.

| `Inv` | TLC | tla-rs |
| --- | --- | --- |
| `x^x >= 1` | 75, `0^0 is undefined.` | 0 |
| `0^0 = 1` | 75, `0^0 is undefined.` | 0 |
| `2^40 > 0` | 75, overflow when computing `2^40` | 0 |
| `2147483647 + 1 > 0` | 75, overflow when computing `2147483647+1` | 0 |
| `2^62 * 4 > 0` | 75, overflow when computing `2^62` | 1, integer overflow in multiplication |

## Expected behavior

tla-rs should report `0^0` and integers outside TLC's range as errors, as TLC does. everystate
did the same for `0^0` until `v0.4.7`, which follows TLC
([zero-power-zero-everystate](../../conformance/zero-power-zero-everystate.md)); WarpSpec follows
TLC's integer range under `warpspec tlc`
([integer-outside-tlc-range](../../conformance/integer-outside-tlc-range.md#warpspec)).

## Impact

In corpus104-tls-rs, 15 entries where TLC failed or crashed on `0^0` passed in tla-rs, such as
`0c7b6602`, `Prop == [](step <= ((label15 :: step) * 1) ^ step)`, and 2 where TLC failed or
crashed on the integer range, `ea507020`, which squares `3263442`, and `8e3a88b5`, with the literal
`228862973835`. A specification checked with tla-rs that passes can fail in TLC.
