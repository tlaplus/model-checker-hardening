---
state: closed
labels: [irontla]
---

# IronTLA does not evaluate `S` in `{} \subseteq S`

## Summary

`{} \subseteq S` is `TRUE` for every set `S`, but TLC evaluates `S`, and stops when `S` cannot
be evaluated. IronTLA returns `TRUE` without evaluating `S`, so the error is not reported. The
other set operators that were tried, such as `\cap`, `\in` and `=`, evaluate both operands in
IronTLA.

Observed with IronTLA `5b91dac` (miolini/irontla `5b91dac5f619cbd7f8817953617c332ed7201331`,
v0.17.1, 2026-12-09) in corpus105-irontla, as the static x86-64 build of `make irontla-build`
(LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1 -deadlock`. The head of
`main`, `8909a10` (2026-12-10), changes only `README.md` and `PROGRESS.md`. The reference is TLC
`308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on
OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `91a90292`. No issue
of miolini/irontla covers it on 2026-12-11.

Partly fixed in [`v1.0.11`](https://github.com/miolini/irontla/releases/tag/v1.0.11) (`7895464e`),
checked against TLC `7c00e6c` on 2026-12-22. `{} \subseteq {<<1>>[x + 2]}` still passes.

## Reproduction

`EmptySubseteq.tla`:

```tla
---- MODULE EmptySubseteq ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == {} \subseteq {<<1>>[x + 2]}
====
```

`EmptySubseteq.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config EmptySubseteq.cfg EmptySubseteq.tla
```

IronTLA exits 0, "Model checking completed. No error has been found." with 3 distinct states.
`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config EmptySubseteq.cfg EmptySubseteq`
stops with "Attempted to access index 2 of tuple" and exits 75.

### Variants

Each row replaces `Inv`.

| `Inv` | TLC | IronTLA |
| --- | --- | --- |
| `{} \subseteq {<<1>>[x + 2]}` | 75 | 0 |
| `{<<1>>[x + 2]} \cap {} = {}` | 75 | 76, "Function applied off-dom" |
| `{} = {<<1>>[x + 2]} \cap {}` | 75 | 76, "Function applied off-dom" |
| `x \in {x, <<1>>[x + 2]}` | 75 | 76, "Function applied off-dom" |

## Expected behavior

IronTLA should evaluate both operands of `\subseteq`, as TLC does, or document the shortcut.

## Impact

In corpus105-irontla, 9 of the 4,397 aggregator deviations, where TLC failed, contain
`{} \subseteq S` with an error in `S`; 3 were checked by hand, such as `ac70bff9`,
`Inv == {} \subseteq { ... [terminalArg7 \in {TRUE} |-> {TRUE}][FALSE] ... } <=> FALSE`, where
IronTLA reports the invariant violated.

## Resolution

IronTLA fixed this in
[`bc0a9d4a`](https://github.com/miolini/irontla/commit/bc0a9d4a1ca0e1f5fc7af59b77eddff3ec4ba4f3),
released as `v1.1.0`. `v1.0.11` fails the tests of this finding and `v1.1.0` passes them.
`checkers/irontla` pins `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`).

Rechecked on 2026-12-23 with `v1.1.1`, the static x86-64 build of `make irontla-build` run on
aarch64 Linux, against TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`,
tla2tools 2026-12-16): the reproduction and every variant row give TLC's exit status. So do `{}
\subseteq {Head(<<>>)}` and unions and differences that are empty. FuzzTLA `53997db1`.
