---
state: open
labels: [irontla]
---

# IronTLA evaluates `0^0`, negative exponents and integers outside TLC's range

## Summary

TLC stops with an evaluation error on `0^0` ("0^0 is undefined."), on a negative exponent ("The
second argument of ^ should be a natural number"), and on an arithmetic result outside its
32-bit range ("Overflow when computing 2^31", or "TLC can't handle a number this big."). IronTLA
evaluates all of them without an error: `0^0` is 1, `2^(-1)` is 0, and integers are 64-bit.
A specification that TLC rejects with exit 75 or 255 then passes or yields a counterexample in
IronTLA. [`tla-rs-004`](../tla-rs/tla-rs-004.md) is the tla-rs counterpart.

Observed with IronTLA `5b91dac` (miolini/irontla `5b91dac5f619cbd7f8817953617c332ed7201331`,
v0.17.1, 2026-12-09) in corpus105-irontla, as the static x86-64 build of `make irontla-build`
(LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1 -deadlock`. The head of
`main`, `8909a10` (2026-12-10), changes only `README.md` and `PROGRESS.md`. The reference is TLC
`308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on
OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `91a90292`. No issue
of miolini/irontla covers it on 2026-12-11.

Partly fixed in [`v1.0.11`](https://github.com/miolini/irontla/releases/tag/v1.0.11) (`7895464e`),
checked against TLC `7c00e6c` on 2026-12-22. Arithmetic is checked as in TLC, but integer literals
beyond 32 bits are still accepted: `x < 3000000000` passes, where TLC exits 255.

## Reproduction

`ZeroPower.tla`:

```tla
---- MODULE ZeroPower ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == x^0 = 1
====
```

`ZeroPower.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config ZeroPower.cfg ZeroPower.tla
```

IronTLA exits 0, "Model checking completed. No error has been found." with 3 distinct states.
`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config ZeroPower.cfg ZeroPower` stops in
the initial state with "Error: 0^0 is undefined." and exits 75.

### Variants

Each row replaces `Inv`, with `Init == x = 0`.

| `Inv` | TLC | IronTLA |
| --- | --- | --- |
| `0^0 = 1` | 75, "0^0 is undefined." | 0 |
| `2^(-1) = 0` | 75, "should be a natural number" | 0 |
| `2^31 > 0` | 75, "Overflow when computing 2^31" | 0 |
| `2147483647 * 2 > 0` | 75, overflow | 0 |
| `1000000 * 1000000 > 0` | 75, overflow | 0 |
| `-2147483648 - 1 < 0` | 255, "TLC can't handle a number this big." | 0 |
| `5 % 0 = 0` | 75 | 76, "Division by zero" |
| `10 \div 0 = 0` | 75 | 76, "Division by zero" |

### Left on v1.0.11

These variants still differ on `7895464e`; both columns give the exit status.

| Definitions | TLC | IronTLA |
| --- | --- | --- |
| `Inv == x < 3000000000` | 255 | 0 |

### Rows at `v1.1.1`

Checked on 2026-12-23 with `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`),
the static x86-64 build of `make irontla-build` run on aarch64 Linux, against TLC `7c00e6c`;
FuzzTLA `53997db1`. `v1.1.0` rejects the integers and operations above; the exit status in two rows
is 75 where TLC's parser exits 255. The literal `-2147483648`, whose digits exceed 32 bits before
the minus sign applies, is still accepted:

| Definitions | TLC | IronTLA `v1.0.11` | IronTLA `v1.1.1` |
| --- | --- | --- | --- |
| `Inv == -2147483648 < x` | 255 | 0 | 0 |

The rows are the regression tests `irontla-007-v10`. They use `EXTENDS Integers, Sequences,
FiniteSets`, and `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` and `Spec == Init /\ [][Next]_x`
where a row does not define them.

## Expected behavior

IronTLA should report `0^0` and a negative exponent as evaluation errors, and stop on integers
outside TLC's range as TLC does, or offer that as a TLC-compatible mode.

## Impact

In corpus105-irontla, 83 of the 4,397 aggregator deviations are these errors in TLC: IronTLA
reports a counterexample on 67 and passes on 16, such as `389ae723`. 12 more occur where TLC
crashed.
