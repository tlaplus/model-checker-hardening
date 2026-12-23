---
state: closed
labels: [warpspec]
---

# WarpSpec does not reject a constant `FALSE` invariant over a set of functions

## Summary

TLC evaluates a constant-level `INVARIANT` at startup and rejects one whose value is not `TRUE`
with "The invariant of Inv is equal to FALSE" and exit 151, before it computes an initial state.
WarpSpec makes the same check, but not when the invariant builds a set whose elements are
functions, such as `{[i \in {1} |-> 1]} = {}` or `{(1 :> 1)} = {}`. It then checks the
invariant on the states: it reports a violation by the first initial state, exit 12, or, when
`Init` fails, the error of `Init`, exit 75. A function that is not inside a set, such as
`[i \in {1} |-> 1] \in {}`, and sets of tuples, records or sets are rejected as TLC rejects them.

On the default CPU backend, `auto`, the interpreter finds the value and declines the check with
"interpreter declined: The invariant of Inv is equal to FALSE", and the Cranelift JIT that takes
over reports the violation. The JIT, the rustc runner and, in the campaign, the GPU behave alike.

Observed with WarpSpec v0.4.0 (praveenperera/warpspec
`67b6b00dcc2d50fd059a29d8ca277471787706e9`, 2026-12-11, the head of `master` on 2026-12-13) on
an NVIDIA RTX A4000 in corpus106-warpspec-gpu, and reproduced on aarch64 Linux with the build of
`make warpspec-build` (cargo 1.99.1), with `--cpu-backend auto`, `jit` and `rustc`. The
reference is TLC `308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`,
tla2tools 2026-12-11) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved.
FuzzTLA `b8386c43`. No issue of praveenperera/warpspec covers it on 2026-12-13, judged by issue
titles.

## Reproduction

`ConstFalseFun.tla`:

```tla
---- MODULE ConstFalseFun ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' = x
Inv == {[i \in {1} |-> 1]} = {}
====
```

`ConstFalseFun.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
CHECK_DEADLOCK FALSE
```

```sh
warpspec check --cpu --threads 1 ConstFalseFun.tla ConstFalseFun.cfg
```

WarpSpec exits 12:

```text
warpspec: interpreter declined: The invariant of Inv is equal to FALSE
warpspec 0.4.0: checking ConstFalseFun.tla with ConstFalseFun.cfg on the CPU (1 thread) with the Cranelift JIT
Error: Invariant Inv is violated by the initial state:
x = 0
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -config ConstFalseFun.cfg ConstFalseFun` exits 151:

```text
Error: The invariant of Inv is equal to FALSE
```

### Variants

Each row replaces `Init` or `Inv` in the module above; the row with `:>` extends `TLC`.
WarpSpec gives the same exit status with `--cpu-backend auto`, `jit` and `rustc`.

| `Init` | `Inv` | TLC | WarpSpec |
| --- | --- | --- | --- |
| `x = 0` | `{[i \in {1} \|-> 1]} = {}` | 151 | 12 |
| `x = 0` | `{[i \in {1} \|-> 1]} /= {[i \in {1} \|-> 1]}` | 151 | 12 |
| `x = 0` | `{(1 :> 1)} = {}` | 151 | 12 |
| `x = 0` | `{[i \in {1, 2} \|-> i]} = {}` | 151 | 12 |
| `x = 0` | `{<<[i \in {1} \|-> 1]>>} = {}` | 151 | 12 |
| `x = 0` | `{[a \|-> [i \in {1} \|-> 1]]} = {}` | 151 | 12 |
| `x = 0` | `{{[i \in {1} \|-> 1]}} = {}` | 151 | 12 |
| `x = 0` | `{[i \in {1} \|-> 1], [i \in {2} \|-> 2]} \subseteq {}` | 151 | 12 |
| `x = CHOOSE b \in BOOLEAN : FALSE` | `{[i \in {1} \|-> 1]} = {}` | 151 | 75 |
| `x = 0` | `[i \in {1} \|-> 1] \in {}` | 151 | 151 |
| `x = 0` | `~([i \in {1} \|-> 1] \in {[i \in {1} \|-> 1]})` | 151 | 151 |
| `x = 0` | `[i \in {1} \|-> 1] /= [i \in {1} \|-> 1]` | 151 | 151 |
| `x = 0` | `{<<1>>} /= {<<1>>}`, `{[a \|-> 1]} /= {[a \|-> 1]}` or `{{1}} /= {{1}}` | 151 | 151 |
| `x = CHOOSE b \in BOOLEAN : FALSE` | `{1} = {}` | 151 | 151 |

With `x \in {}` as `Init`, `auto` rejects the first invariant with exit 151, and `jit` and
`rustc` refuse the model with exit 1, since they can infer no type for `x`.

## Expected behavior

WarpSpec should reject every constant-level invariant whose value is not `TRUE` with TLC's
message and exit 151, before it computes an initial state, whatever values the invariant
builds. Where the interpreter has found the value, it should report the rejection instead of
declining.

## Impact

In corpus106-warpspec-gpu, 82 entries: 50 aggregator deviations where TLC exits 151 and WarpSpec
reports a violation, and 32 where WarpSpec exits 75 on an error in `Init`, which pass the
aggregator because it does not compare failure codes. Every one is a constant `FALSE` invariant
over sets of the functions `[indexedArg \in {k} |-> k]`, written in the invariant (79) or in an
operator it applies (3), such as `17d71610`, `Inv == {{f1}, {f2}, {f3}} /= {{f1}, {f2}, {f3}}`
with `fk == [indexedArg \in {k} |-> k]`. TLC's rejection is documented in
[constant-false-invariant](../../conformance/constant-false-invariant.md); WarpSpec follows it
since `3ba4f18` except for these sets.

## Resolution

WarpSpec fixed this between `22207ce` and `c10fd51`; the commit was not determined.
`checkers/warpspec` pins `fef03c7` (praveenperera/warpspec
`fef03c780c096c6319190effdb05e58911f00e65`).

Rechecked on 2026-12-23 with `fef03c7`, built by `make warpspec-build` on aarch64 Linux, against
TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16):
the reproduction and every variant row give TLC's exit status. So do six further constant formulas,
such as `Cardinality({[i \in {1} |-> 1]}) = 2`. FuzzTLA `53997db1`.
