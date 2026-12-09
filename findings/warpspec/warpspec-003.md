---
state: closed
labels: [warpspec]
---

# WarpSpec evaluates the body of a function constructor that TLC never evaluates

## Summary

TLC keeps a function constructor `[x \in S |-> e]` unevaluated while it is an element of a
tuple or a field of a record and nothing applies it. When `e` is undefined, for example a
function applied outside its domain, TLC therefore never reports it. WarpSpec evaluates `e`
when it builds the constructor and stops with an evaluation error, exit 75 in an action. So
WarpSpec fails specifications that TLC checks without error. The hint it prints, "TLC stops
with this error too", is wrong for these specifications. The same holds for an operator
argument that only such a constructor reads. An argument that nothing reads is not evaluated,
as in TLC.

Observed with WarpSpec `6ba9097` (praveenperera/warpspec
`6ba9097e5be6f13ccf717d711c2acc7022a17bef`, 2026-12-03) on an NVIDIA GPU in
corpus99-warpspec-gpu, and reproduced on the CPU with `6ba9097`, `0fe8c52`
(`0fe8c526abf33be6f874c0d407ff142f2ca218fb`) and `3ba4f18`
(`3ba4f184237c3b3e96182acbe61adf54e111a912`, 2026-12-05, the head of the default branch),
including `warpspec tlc`, the TLC-compatible command line of `3ba4f18`. `6ba9097` and `0fe8c52`
report the error as "Encoding overflow". The reference is TLC `5073dc5` (tlaplus/tlaplus
`5073dc59fc5b1e90558b178f034f910a0d1aab2d`, tla2tools 2026-12-03) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `d6ce11e4`.

Fixed in WarpSpec by `92bd27d2`; WarpSpec `e9becb8b` gives TLC's exit status on the
reproduction and every variant row.

## Reproduction

`LazyInTuple.tla`:

```tla
---- MODULE LazyInTuple ----
EXTENDS Integers, TLC
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = <<x + 1, [t \in BOOLEAN |-> (1 :> 1)[2]]>>[1]
Inv == TRUE
====
```

`LazyInTuple.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
CHECK_DEADLOCK FALSE
```

```sh
warpspec check --cpu --threads 1 LazyInTuple.tla LazyInTuple.cfg
```

WarpSpec `3ba4f18` exits 75:

```text
warpspec: note: 1 slots raise an evaluation error and stop the run if enabled, as TLC does:  (cannot apply <<1>> to 2)
Error: Evaluating action Next failed computing a successor of state 1.
Error: The behavior up to this point is:
hint: TLC stops with this error too, such as a function applied outside its domain or a division by zero
```

`warpspec tlc -workers 1 LazyInTuple` exits 75 with "Evaluating Next failed computing a
successor with action Next.". `java -cp tla2tools.jar tlc2.TLC -workers 1 -config
LazyInTuple.cfg LazyInTuple` exits 0 after 3 distinct states.

### Variants

Each row replaces the second conjunct of `Next`, or `Inv` with `Next == UNCHANGED x`; an
operator `Op` is defined in its row. The three WarpSpec revisions give the same exit status,
except in the last row.

| Expression | TLC | WarpSpec |
| --- | --- | --- |
| `x' = <<x + 1, [t \in BOOLEAN \|-> (1 :> 1)[2]]>>[1]` | exit 0 | exit 75 |
| `x' \in [a \|-> {x + 1}, b \|-> [t \in BOOLEAN \|-> (1 :> 1)[2]]]["a"]` | exit 0 | exit 75 |
| `Op(x + 1, (1 :> 1)[2])`, `Op(v, p) == x' \in [a \|-> {v}, b \|-> [t \in BOOLEAN \|-> p]]["a"]` | exit 0 | exit 75 |
| `Op(x + 1, (1 :> 1)[2])`, `Op(v, p) == x' = v` | exit 0 | exit 0 |
| `x' \in [a \|-> {x + 1}, b \|-> [t \in BOOLEAN \|-> (1 :> 1)[2]]].a` | exit 75 | exit 75 |
| `x' = IF <<[t \in BOOLEAN \|-> (1 :> 1)[2]]>> # <<>> THEN x + 1 ELSE x` | exit 75 | exit 75 |
| `Inv == DOMAIN <<x, [t \in BOOLEAN \|-> (1 :> 1)[2]]>>[2] = BOOLEAN` | exit 0 | `6ba9097` exit 1 (refused), `0fe8c52` exit 76, `3ba4f18` exit 75 |

TLC evaluates the field `b` when the record is selected with `.a`, but not with `["a"]`. The
two rows with exit 75 in both tools are where TLC compares or fingerprints the constructor.

## Expected behavior

WarpSpec should leave a function constructor's body unevaluated wherever TLC does, and raise
the error only where TLC applies, compares or fingerprints the function. A comparable
deferral is documented for everystate in
[lazy-function-constructor](../../conformance/lazy-function-constructor.md).

## Impact

In corpus99-warpspec-gpu, a 100,000-entry pbt campaign of TLC against WarpSpec, one aggregator
deviation is of this kind: in `06ab5186`, TLC passes with 18 distinct states, and WarpSpec
exits 75. Its action is `Act3(arg, FALSE)` with `Act3(a1, a2) == var0' \in [field0 |-> S,
field1 |-> [t \in BOOLEAN |-> a1]]["field0"]`, where `arg` applies a function outside its
domain. On `6ba9097` the error looks like the encoding overflow of
[`warpspec-002`](warpspec-002.md). The pattern is rare in generated specifications. In
hand-written ones it arises where a record or tuple carries a function that is applied only
on some paths, such as a handler table whose unused entries are partial.

## Resolution

WarpSpec fixed this in `92bd27d2` (praveenperera/warpspec
`92bd27d20821c634aaf7c59dd7803ddc0b2eb4a2`, "Stop on encoding limits and fix FuzzTLA bugs",
#176, 2026-12-07). The parent `47d755e9` still exits 75 on the reproduction and on the
`DOMAIN` row, and refuses the second and third rows with exit 1; `92bd27d2` gives TLC's exit
status on every row. Both were built with `cargo build --release --locked -p warpspec` on
aarch64 Linux and run with the CPU preset (`check --cpu`, `--cpu-backend auto`).

Rechecked on 2026-12-09 with WarpSpec `e9becb8b` (praveenperera/warpspec
`e9becb8b3eddc1b08e9b7204644ec5216f7d6720`, the head of `master` after v0.3.2), which `main`
pins, against TLC `ee917f6` (tlaplus/tlaplus `ee917f66ce5cd75fe18845f5fdd9aa0dbdf41e9c`,
tla2tools 2026-12-06), with the CPU preset and with `--cpu-backend jit`: the reproduction and
every variant row give TLC's exit status, and the rows that pass reach TLC's number of
distinct states. The interpreter declines every row whose constructor body fails ("an error in
`[x \in S |-> e]`'s `e`, which TLC evaluates only where it is used"), and the Cranelift JIT
answers each as TLC does. corpus99-warpspec-gpu, which holds `06ab5186`, was not rerun.
FuzzTLA `918a990f`.
