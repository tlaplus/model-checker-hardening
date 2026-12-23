---
state: closed
labels: [irontla]
---

# IronTLA evaluates operator arguments that the operator does not use

## Summary

The arguments of a TLA+ operator are substituted into its body, so an argument that the body
does not use, or does not reach, is never evaluated. TLC follows this and checks
`Op(a) == TRUE` applied to `<<1>>[3]` without an error. IronTLA evaluates every argument before
the call and stops with the argument's evaluation error, exit 76 in an invariant and 75 in an
action. An unused `LET` definition is not evaluated, as in TLC.

Observed with IronTLA `5b91dac` (miolini/irontla `5b91dac5f619cbd7f8817953617c332ed7201331`,
v0.17.1, 2026-12-09) in corpus105-irontla, as the static x86-64 build of `make irontla-build`
(LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1 -deadlock`. The head of
`main`, `8909a10` (2026-12-10), changes only `README.md` and `PROGRESS.md`. The reference is TLC
`308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on
OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `91a90292`. No issue
of miolini/irontla covers it on 2026-12-11.

Partly fixed in [`v1.0.11`](https://github.com/miolini/irontla/releases/tag/v1.0.11) (`7895464e`),
checked against TLC `7c00e6c` on 2026-12-22. Unused arguments are no longer evaluated in an
invariant, but still in an action: `Next == x < 2 /\ Act(<<1>>[2])` stops with exit 75.

## Reproduction

`EagerArg.tla`:

```tla
---- MODULE EagerArg ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Op(a) == TRUE
Inv == Op(<<1>>[x + 2])
====
```

`EagerArg.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config EagerArg.cfg EagerArg.tla
```

IronTLA exits 76:

```text
Error: Function applied off-dom (line 7)
Error: Failed to evaluate invariant.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config EagerArg.cfg EagerArg` reports
"Model checking completed. No error has been found." and exits 0.

### Variants

| Definitions | TLC | IronTLA |
| --- | --- | --- |
| `Op(a) == TRUE`, `Inv == Op(<<1>>[2])` | 0 | 76, "Function applied off-dom" |
| `Op(a) == IF x > 5 THEN a ELSE TRUE`, `Inv == Op(<<1>>[2])` | 0 | 76, "Function applied off-dom" |
| `Act(a) == x' = x + 1`, `Next == x < 2 /\ Act(<<1>>[2])` | 0 | 75, "Function applied off-dom" |
| `Inv == LET a == <<1>>[2] IN TRUE` | 0 | 0 |

## Expected behavior

IronTLA should evaluate an operator argument only where the body uses it, as TLC does, or defer
an argument's evaluation error to its first use.

## Impact

In corpus105-irontla, 42 of the 4,397 aggregator deviations stop IronTLA on an error inside an
argument of a user-defined operator: TLC found a counterexample on 26 and passed on 16. An
example is `81c56a59`, whose `Next` calls `Act5` with an `EXCEPT` at the label
`(CASE FALSE /= FALSE -> <<FALSE>>)`, a `CASE` without a true arm; `Act5` does not use its
parameter. The count is a lower bound: it covers errors whose position lies textually inside an
argument.

## Resolution

IronTLA fixed this in
[`bc0a9d4a`](https://github.com/miolini/irontla/commit/bc0a9d4a1ca0e1f5fc7af59b77eddff3ec4ba4f3),
released as `v1.1.0`. `v1.0.11` fails the tests of this finding and `v1.1.0` passes them.
`checkers/irontla` pins `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`).

Rechecked on 2026-12-23 with `v1.1.1`, the static x86-64 build of `make irontla-build` run on
aarch64 Linux, against TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`,
tla2tools 2026-12-16): the reproduction and every variant row give TLC's exit status. So do five
further operators, such as one with an operator parameter, a recursive one and one in a `LET`.
FuzzTLA `53997db1`.
