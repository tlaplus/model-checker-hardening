---
state: closed
labels: [warpspec]
---

# WarpSpec stops on a constant invariant that fails to evaluate even when there is no initial state

## Summary

TLC computes the constant definitions of a module at startup and keeps a value it cannot
compute as an expression, to be evaluated where it is used. A constant-level `INVARIANT` whose
evaluation fails is therefore evaluated, and its error raised, only on the first state the
search finds. When `Init` has no state, TLC never evaluates the invariant: it reports `0 distinct
states found` and exits 0. WarpSpec's compiled pipeline raises the error before the search, with
exit 75 and "Evaluating the initial states failed: evaluating the invariant Inv raises TLC's
error", whether or not an initial state exists. Its hint, "TLC stops computing the initial states
with this error too", is wrong where there is none.

The compiled pipeline is the one the GPU runs, and on the CPU the Cranelift JIT
(`--cpu-backend jit`) and the rustc runner (`--cpu-backend rustc`). The default CPU backend,
`auto`, runs the interpreter on a cold check, and the interpreter follows TLC, except for the
errors it declines, such as comparing `Int` with `{}`, which it hands to the compiled pipeline.
With an initial state, both tools stop on the error with exit 75.

The cause is in `constant_value` (`crates/gen/src/startup.rs`), which turns a startup error into
a refusal of `Init` on the comment "TLC raises the error evaluating it at startup, before any
successor".

Observed with WarpSpec v0.4.0 (praveenperera/warpspec
`67b6b00dcc2d50fd059a29d8ca277471787706e9`, 2026-12-11, the head of `master` on 2026-12-13) on
an NVIDIA RTX A4000 in corpus106-warpspec-gpu, and reproduced on aarch64 Linux with the build of
`make warpspec-build` (cargo 1.99.1). The reference is TLC `308bdb6` (tlaplus/tlaplus
`308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `b8386c43`. No issue of praveenperera/warpspec
covers it on 2026-12-13, judged by issue titles.

## Reproduction

`ConstInvNoInit.tla`:

```tla
---- MODULE ConstInvNoInit ----
EXTENDS Integers
VARIABLE x
Init == x \in {}
Next == x' = x
Inv == CHOOSE b \in BOOLEAN : FALSE
====
```

`ConstInvNoInit.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
CHECK_DEADLOCK FALSE
```

```sh
warpspec check --cpu --cpu-backend jit --threads 1 ConstInvNoInit.tla ConstInvNoInit.cfg
```

WarpSpec exits 75:

```text
Error: Evaluating the initial states failed: evaluating the invariant Inv raises TLC's error: evaluation error: CHOOSE with no element that satisfies it.
hint: TLC stops computing the initial states with this error too; fix the expression Init evaluates
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -config ConstInvNoInit.cfg ConstInvNoInit` exits 0:

```text
Finished computing initial states: 0 distinct states generated at ...
Model checking completed. No error has been found.
```

`warpspec check --cpu` (`auto`) exits 0 too, with the interpreter.

### Variants

Each row replaces `Init` and `Inv` in the module above.

| `Init` | `Inv` | TLC | WarpSpec `auto` | WarpSpec `jit` |
| --- | --- | --- | --- | --- |
| `x \in {}` | `CHOOSE b \in BOOLEAN : FALSE` | 0 | 0 | 75 |
| `x = 0 /\ x = 1` | `CHOOSE b \in BOOLEAN : FALSE` | 0 | 0 | 75 |
| `x \in {1} \ {1}` | `<<1>>[2] = 1` | 0 | 0 | 75 |
| `x \in {}` | `CASE FALSE -> TRUE` | 0 | 0 | 75 |
| `x \in {}` | `Head(<<>>) = 1` | 0 | 0 | 75 |
| `x \in {}` | `Int = {}` | 0 | 75 | 75 |
| `x \in {}` | `x = CHOOSE b \in BOOLEAN : FALSE` | 0 | 0 | 1, refused |
| `x = 0` | `CHOOSE b \in BOOLEAN : FALSE` | 75 | 75 | 75 |

`--cpu-backend rustc` gives the exit status of `jit` on the first row. In the row with `Int = {}`,
the interpreter declines "comparing the set Int with {}, which TLC fails to compare or list", and
the compiled pipeline stops. The state-level invariant is refused by `jit`, not evaluated.

## Expected behavior

WarpSpec should raise the error of a constant invariant where TLC does, on the first state that
the search checks, and pass when there is none; or say in its message that TLC raises the error
only once an initial state exists.

## Impact

In corpus106-warpspec-gpu, 145 of the 487 aggregator deviations: TLC passes with no initial
state and WarpSpec exits 75. Every one has an unsatisfiable `Init`, such as `var0 \in S \ S`,
and a constant invariant that fails: a `CHOOSE` without a witness (49), a `CASE` without a true
arm (36), `Head(<<>>)` (18), an application outside the domain (28), `Int` compared with `{}`
(7, through `SetAllPositive(Int)` of the recursion library), and others (7). An example is
`001368c6`, `Inv == CHOOSE bound1 \in {Head(CHOOSE bound2 \in {<<TRUE>>, <<FALSE>>} : FALSE)} :
bound1`. On the CPU, `auto` agrees with TLC on 138 of them; `jit` reproduces all 145. A
specification with no initial state verifies nothing, so the defect affects a verdict rather
than a check; it matters to tools, such as FuzzTLA, that compare verdicts with TLC's.

## Resolution

WarpSpec fixed this between `22207ce` and `c10fd51`; the commit was not determined.
`checkers/warpspec` pins `fef03c7` (praveenperera/warpspec
`fef03c780c096c6319190effdb05e58911f00e65`).

Rechecked on 2026-12-23 with `fef03c7`, built by `make warpspec-build` on aarch64 Linux, against
TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16):
the reproduction and every variant row give TLC's exit status. So do three further models without
an initial state. FuzzTLA `53997db1`.
