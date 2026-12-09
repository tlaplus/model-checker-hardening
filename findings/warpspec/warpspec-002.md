---
state: closed
labels: [warpspec]
---

# WarpSpec keeps the domain of a tuple or record from Init and stops when Next changes it

## Summary

Without a `TypeOK` conjunct of the form `x \in S`, WarpSpec infers the encoding of a variable
from the values `Init` gives it, and reports the type as "inferred from Init and widened from
Next". The widening adds the atoms that `Next` produces to the universes of the type, but the
domain of a tuple or record stays the one of `Init`. When `Next` assigns a tuple of another
length or a record with other fields, the successor does not fit the encoding, and WarpSpec
stops with "Encoding overflow" and exit 75. TLC checks these specifications without error.
Exit 75 is TLC's status for an evaluation error, so a caller that follows the TLC
compatibility that WarpSpec claims reads a failure of the specification.

The hint that WarpSpec prints names only integer ranges ("an integer outgrew its inferred
range: bound it in TypeOK or rerun with a larger --int-bits"). `--int-bits 32` does not help.
A `TypeOK` such as `x \in Seq(Nat)` does, and so does an empty tuple in `Init`, which WarpSpec
types as a sequence. Next's values reach the inferred type through the `extra` universes of
`compile` in `gen/src/main.rs`, which hold atoms, not shapes.

Observed with WarpSpec `6ba9097` (praveenperera/warpspec
`6ba9097e5be6f13ccf717d711c2acc7022a17bef`, 2026-12-03), built with cargo 1.99.1 by
`make warpspec-build` on aarch64 Linux; corpus98-warpspec ran an x86-64 build of the same
revision. It reproduces on praveenperera/warpspec `0fe8c526abf33be6f874c0d407ff142f2ca218fb`
(2026-12-03, the head of the default branch), which names the action and prints the trace. The
reference is TLC `faafd17` (tlaplus/tlaplus `faafd1753ce53f89ea378419a697cfd2c905f3b7`,
tla2tools 2026-12-01) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved.
FuzzTLA `96d57053`.

WarpSpec `3ba4f18` (praveenperera/warpspec `3ba4f184237c3b3e96182acbe61adf54e111a912`,
2026-12-05) fixes the reproduction below and the other rows of its table, but not a tuple of
sets that `Next` lengthens with `\o` or `Append`: such a variable keeps the domain of `Init`,
and the successor still overflows. corpus99-warpspec-gpu, which ran `6ba9097` on the GPU,
found the defect again (see [At `3ba4f18`](#at-3ba4f18)).

Fixed in WarpSpec by `d97b3df5`; WarpSpec `e9becb8b` gives TLC's exit status on the
reproduction and on every row of both tables.

## Reproduction

`TupleLength.tla`:

```tla
---- MODULE TupleLength ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = <<TRUE, FALSE>>
Next == x' = <<TRUE, FALSE, FALSE>>
Spec == Init /\ [][Next]_x
Inv == TRUE
====
```

`TupleLength.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
warpspec check --cpu --threads 1 TupleLength.tla TupleLength.cfg
```

WarpSpec `0fe8c52` exits 75:

```text
warpspec: note: x: type inferred from Init and widened from Next ([2 keys -> BOOLEAN])
warpspec 0.1.0: checking TupleLength.tla with TupleLength.cfg on the CPU (1 thread) with the Cranelift JIT
Error: Encoding overflow computing a successor of state 1 with action Next.
Error: The behavior up to this point is:
State 1: <Initial predicate>
x = <<TRUE, FALSE>>
hint: if TLC accepts the spec, an integer outgrew its inferred range: bound it in TypeOK or rerun with a larger --int-bits
```

WarpSpec `6ba9097` exits 75 with "Encoding overflow: a successor holds a value outside the
state encoding, or evaluating an action failed." `java -cp tla2tools.jar tlc2.TLC -workers 1
-deadlock -config TupleLength.cfg TupleLength` exits 0 with `Model checking completed. No
error has been found.` after 2 distinct states.

### Variants

Each row replaces `Init`, `Next` and `Inv` in the module above. Both WarpSpec revisions give
the same exit status on every row.

| `Init` | `Next` | `Inv` | TLC | WarpSpec |
| --- | --- | --- | --- | --- |
| `x = <<1, 2>>` | `x' = <<1, 2, 3>>` | `TRUE` | exit 0 | exit 75 |
| `x = <<1, 2>>` | `x' = <<1>>` | `TRUE` | exit 0 | exit 75 |
| `x = <<1>>` | `x' = <<>>` | `TRUE` | exit 0 | exit 75 |
| `x = [a \|-> 1]` | `x' = [a \|-> 1, b \|-> 2]` | `TRUE` | exit 0 | exit 75 |
| `x = <<1, 2>>` | `x' = Append(x, 3)` | `Len(x) <= 3` | exit 12, `Inv` violated | exit 75 |
| `x = <<1, 2>>` | `x' = <<3, 4>>` | `TRUE` | exit 0 | exit 0 |
| `x = <<>>` | `x' = <<1>>` | `TRUE` | exit 0 | exit 0 |
| `x = {1}` | `x' = {1, 2}` | `TRUE` | exit 0 | exit 0 |
| `x = <<1, 2>>` | `x' = <<1, 2, 3>>` | `x \in Seq(Nat)` | exit 0 | exit 0 |

In the `Append` row, TLC reports a violation that WarpSpec does not reach.

### At `3ba4f18`

Each row is a module with `EXTENDS Integers, Sequences`, `VARIABLE x` and
`CHECK_DEADLOCK FALSE`, run against TLC `5073dc5` (tlaplus/tlaplus
`5073dc59fc5b1e90558b178f034f910a0d1aab2d`). `6ba9097` and `0fe8c52` exit 75 on every row.

| `Init` | `Next` | `Inv` | TLC | WarpSpec `3ba4f18` |
| --- | --- | --- | --- | --- |
| `x = <<{TRUE}>>` | `Len(x) < 3 /\ x' = x \o <<{FALSE}>>` | `TRUE` | exit 0 | exit 75 |
| `x = <<{TRUE}>>` | `Len(x) < 3 /\ x' = Append(x, {TRUE})` | `TRUE` | exit 0 | exit 75 |
| `x = <<{TRUE}>>` | `Len(x) < 3 /\ x' = x \o <<{TRUE}, {FALSE}>>` | `Len(x) < 3` | exit 12, `Inv` violated | exit 75 |
| `x = <<{TRUE}>>` | `x' = <<{TRUE}, {FALSE}>>` | `TRUE` | exit 0 | exit 0 |
| `x = <<TRUE>>` | `Len(x) < 3 /\ x' = Append(x, TRUE)` | `TRUE` | exit 0 | exit 0 |
| `x = <<1>>` | `Len(x) < 3 /\ x' = x \o <<2>>` | `TRUE` | exit 0 | exit 0 |
| `x = [a \|-> 1]` | `x' = [a \|-> 1, b \|-> 2]` | `TRUE` | exit 0 | exit 0 |
| `x = <<1, 2>>` | `x' = Append(x, 3)` | `Len(x) <= 3` | exit 12, `Inv` violated | exit 12, `Inv` violated |

For the first three rows, `3ba4f18` prints `type inferred from Init and widened from Next ([1
keys -> subset of 1 values])`, a tuple of length 1; for the others, a sequence or a record of
the fields that `Next` assigns.

## Expected behavior

WarpSpec should widen the domain of a tuple or record by the values that `Next` assigns, as it
widens the universes of atoms, or encode a tuple whose length changes as a sequence. Where it
cannot, it should refuse the specification with its refusal status, exit 1, and name the
variable, rather than exit 75 after the search has started.

## Impact

In corpus98-warpspec, a 100,000-entry pbt campaign of TLC against WarpSpec, WarpSpec failed
on 429 entries that TLC passed and on 92 on which TLC reported a counterexample. A rerun of
120 of the 429 and all 92 showed the encoding overflow on all but 3, which are a difference
in check order. Of the 256 overflowing entries rerun with `--int-bits 32`, none passed. For
30 of them, such as `7097f820` and `40da8d6b`, a `TypeOK` listing the values TLC reaches made
WarpSpec pass with TLC's number of distinct states. On the 92 entries, WarpSpec hides a
counterexample behind the overflow. The defect affects any specification without a `TypeOK`
whose tuples or records change shape, a common pattern for queues and messages.

In corpus99-warpspec-gpu, a 100,000-entry pbt campaign of TLC against WarpSpec `6ba9097` on an
NVIDIA GPU, WarpSpec stopped with the overflow and exit 75 on 264 entries that TLC passed and on
29 on which TLC reported a counterexample. All 293 reproduce on the CPU. On `3ba4f18`, 243 of
them pass with TLC's number of distinct states and 25 report a counterexample, as TLC does; 23
are refused with exit 1; one, `06ab5186`, is an evaluation error that TLC does not reach
([`warpspec-003`](warpspec-003.md)); and
one, `1719fcca`, still overflows, a tuple of sets lengthened by `\o` on which TLC reports a
counterexample.

## Resolution

WarpSpec fixed this in `d97b3df5` (praveenperera/warpspec
`d97b3df50a491672fc6ebb83e9bf4a474efc5f17`, "Add the tier-0 interpreter and drop rustc from
auto", #128, 2026-12-07). From it on, the default CPU backend, `--cpu-backend auto`, checks a
cold model with an interpreter that has no state encoding to outgrow. The parent `3406db33`
still exits 75 on the first three rows of [At `3ba4f18`](#at-3ba4f18), and `d97b3df5` gives
TLC's exit status on every row. Both were built with `cargo build --release --locked -p
warpspec` on aarch64 Linux. Since v0.3.0, a value that outgrows the encoding past every
widening stops the check with exit 1, WarpSpec's refusal status, as
[Expected behavior](#expected-behavior) asks.

Rechecked on 2026-12-09 with WarpSpec `e9becb8b` (praveenperera/warpspec
`e9becb8b3eddc1b08e9b7204644ec5216f7d6720`, the head of `master` after v0.3.2), which `main`
pins, against TLC `ee917f6` (tlaplus/tlaplus `ee917f66ce5cd75fe18845f5fdd9aa0dbdf41e9c`,
tla2tools 2026-12-06): the reproduction and every row of both tables give TLC's exit status
and number of distinct states, with the CPU preset and with `--cpu-backend jit`, the compiled
pipeline. Of the 521 corpus98-warpspec entries of this finding, rerun with the CPU preset,
none stops with an encoding overflow:

- 282 give TLC's exit status: 207 pass with TLC's number of distinct states, and 75 report a
  counterexample;
- 238 are refused with exit 1 while generating the model, 222 of them passed by TLC. In 231,
  the interpreter declines a `PROPERTY` whose temporal formula folds to `TRUE` ("which TLC may
  refuse as a tautology"), and the generator then refuses the model, in 209 of them because a
  variable has no `TypeOK` type and `Init` does not enumerate it;
- 1, `203058c9`, differs in which property WarpSpec checks during the search, which is
  [`warpspec-007`](warpspec-007.md).

corpus99-warpspec-gpu was not rerun. FuzzTLA `918a990f`.
