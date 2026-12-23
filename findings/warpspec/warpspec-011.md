---
state: closed
labels: [warpspec]
---

# WarpSpec evaluates the body of a function constructor under `DOMAIN` where TLC does not

## Summary

`DOMAIN [x \in S |-> e]` is `S`; TLC computes it from the constructor without evaluating `e`,
unless it fingerprints the constructor. In the reproductions below, TLC fingerprints it, and
stops on an undefined `e`, where the `DOMAIN` expression stands directly in an equation, in a
record field or in a `LET` definition; where it is an element of a tuple, TLC never evaluates
`e` and passes. WarpSpec evaluates `e` in every case and stops with an evaluation error, exit 75,
and the hint "TLC stops computing the initial states with this error too".

WarpSpec's interpreter knows the rule: it declines such a model with "an error in [x \in S |->
e]'s e, which TLC evaluates only where it is used", and the compiled pipeline then stops on the
error. The Cranelift JIT, the rustc runner and, in the campaign, the GPU stop the same way.
[`warpspec-003`](warpspec-003.md), closed, is the same deferral for a constructor in a tuple or
a record field; WarpSpec `92bd27d2` fixed that case but not the constructor under `DOMAIN`.

Observed with WarpSpec v0.4.0 (praveenperera/warpspec
`67b6b00dcc2d50fd059a29d8ca277471787706e9`, 2026-12-11, the head of `master` on 2026-12-13) on
an NVIDIA RTX A4000 in corpus106-warpspec-gpu, and reproduced on aarch64 Linux with the build of
`make warpspec-build` (cargo 1.99.1), with `--cpu-backend auto`, `jit` and `rustc`. The
reference is TLC `308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`,
tla2tools 2026-12-11) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved.
FuzzTLA `b8386c43`. No issue of praveenperera/warpspec covers it on 2026-12-13, judged by issue
titles.

## Reproduction

`DomainInTuple.tla`:

```tla
---- MODULE DomainInTuple ----
EXTENDS Integers
VARIABLE x
Init == x = <<DOMAIN [a \in {1} |-> CHOOSE b \in {a} : FALSE]>>[1]
Next == x' = x
Inv == TRUE
====
```

`DomainInTuple.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
CHECK_DEADLOCK FALSE
```

```sh
warpspec check --cpu --threads 1 DomainInTuple.tla DomainInTuple.cfg
```

WarpSpec exits 75:

```text
warpspec: interpreter declined: an error in [x \in S |-> e]'s e, which TLC evaluates only where it is used: Attempted to compute the value of an expression of form CHOOSE x \in S: P, but no element of S satisfied P (S = {1})
Error: Evaluating Init failed: evaluation error: CHOOSE with no element that satisfies it.
hint: TLC stops computing the initial states with this error too; fix the expression Init evaluates
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -config DomainInTuple.cfg DomainInTuple` exits 0
after 1 distinct state.

### Variants

Each row replaces `Init` or `Inv` in the module above. `F` stands for
`[a \in {1} |-> CHOOSE b \in {a} : FALSE]`. WarpSpec gives the same exit status with
`--cpu-backend auto`, `jit` and `rustc`.

| `Init` | `Inv` | TLC | WarpSpec |
| --- | --- | --- | --- |
| `x = <<DOMAIN F>>[1]` | `TRUE` | 0 | 75 |
| `x = <<1, DOMAIN F>>[1]` | `TRUE` | 0 | 75 |
| `x = <<1 \in DOMAIN F>>[1]` | `TRUE` | 0 | 75 |
| `x = <<\A q \in DOMAIN F : FALSE>>[1]` | `TRUE` | 0 | 75 |
| `x = 0` | `<<DOMAIN F>>[1] = {1}` | 0 | 75 |
| `x = 0` | `<<DOMAIN [a \in {x} \|-> CHOOSE b \in {a} : FALSE]>>[1] = {0}` | 0 | 75 |
| `x = 0` | `DOMAIN F = {1}` | 75 | 75 |
| `x = [f \|-> DOMAIN F].f` | `TRUE` | 75 | 75 |
| `x = LET d == DOMAIN F IN d` | `TRUE` | 75 | 75 |
| `x = <<F>>[1]` | `TRUE` | 75 | 75 |

In the three rows where TLC stops under `DOMAIN`, it reports the error with "TLC was unable to
fingerprint". In the last row, `x` is the constructor itself, and TLC evaluates `e` to
fingerprint the state.

## Expected behavior

WarpSpec should evaluate the body of a constructor under `DOMAIN` only where TLC does, so that
the second element of a tuple, or a `DOMAIN` taken inside a tuple, gives no error that TLC does
not raise; or document the cases in which it is stricter than TLC.

## Impact

In corpus106-warpspec-gpu, one aggregator deviation, `5e75a197`: TLC reports a violation by an
initial state, exit 12, and WarpSpec stops on the error in `Init`, exit 75. Abridged, its `Init`
is `var0 = {FunIncrementAllFun([[t \in {"1", "2", "3"} |-> 1] EXCEPT ![<<IF \A q \in DOMAIN
[arg \in {<<>>} |-> e] : FALSE THEN "" ELSE "">>[1]] = 1])} /\ ...`, where `e` fails on a
`CHOOSE` without a witness. The pattern needs an undefined constructor body under `DOMAIN`, so it
is rare in hand-written specifications.

## Resolution

WarpSpec fixed this between `67b6b00` and `22207ce`; the commit was not determined.
`checkers/warpspec` pins `fef03c7` (praveenperera/warpspec
`fef03c780c096c6319190effdb05e58911f00e65`).

Rechecked on 2026-12-23 with `fef03c7`, built by `make warpspec-build` on aarch64 Linux, against
TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16):
the reproduction and all rows but the last give TLC's exit status. So do four further contexts,
such as a set, a record field and `Cardinality`. In the last row, `x = <<F>>[1]`, WarpSpec refuses
the model with "unsupported", exit 1, instead of reporting the error; it gives no verdict. FuzzTLA
`53997db1`.
