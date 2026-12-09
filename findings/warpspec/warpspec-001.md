---
state: closed
labels: [warpspec]
---

# WarpSpec evaluates `Tail` and `SubSeq` of constant sequences outside their domain

## Summary

When the argument of `Tail` or `SubSeq` is a constant sequence, WarpSpec evaluates it while
it generates the model, and there it does not check the domain: `Tail(<<>>)` is `<<>>`, and
`SubSeq(s, m, n)` keeps the elements of `s` between `m` and `n` that exist. In TLA+ both
expressions are undefined, and TLC stops with an evaluation error and exit 75 ("Attempted to
apply Tail to the empty sequence", "The second argument of SubSeq must be in the domain of its
first argument"). By the definition in `Sequences`, `SubSeq(<<1>>, 1, 3)` has length 3, but
WarpSpec gives it length 1. WarpSpec therefore passes specifications that TLC rejects, and
reports violations of invariants that are undefined.

The run-time evaluator checks the domain: with `x = <<>>`, `Tail(x)` and `SubSeq(x, 1, 2)` in
an invariant stop WarpSpec with exit 76, as TLC does. `Head(<<>>)` is checked while generating
the model, and WarpSpec refuses it with exit 1. The two unchecked cases are in
`gen/src/stage.rs` of warpspec `0fe8c52` (lines 6654 and 6685; 5124 and 5155 in `6ba9097`): for
a value that is not a symbolic sequence, `Tail` skips the first element of the value's graph,
and `SubSeq` skips `m - 1` elements and takes `n - m + 1`, without comparing `m` and `n` with
the length.

Observed with WarpSpec `6ba9097` (praveenperera/warpspec
`6ba9097e5be6f13ccf717d711c2acc7022a17bef`, 2026-12-03), built with cargo 1.99.1 by
`make warpspec-build` on aarch64 Linux; corpus98-warpspec ran an x86-64 build of the same
revision. It reproduces on praveenperera/warpspec `0fe8c526abf33be6f874c0d407ff142f2ca218fb`
(2026-12-03, the head of the default branch). The reference is TLC `faafd17`
(tlaplus/tlaplus `faafd1753ce53f89ea378419a697cfd2c905f3b7`, tla2tools 2026-12-01) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `96d57053`.

Fixed in WarpSpec by `3407a6e8`; WarpSpec `3ba4f18` gives TLC's exit status on the
reproduction.

## Reproduction

`ConstantTail.tla`:

```tla
---- MODULE ConstantTail ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == Tail(<<>>) = <<>>
====
```

`ConstantTail.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
warpspec check --cpu --threads 1 ConstantTail.tla ConstantTail.cfg
```

WarpSpec exits 0:

```text
warpspec 0.1.0: checking ConstantTail.tla with ConstantTail.cfg on the CPU (1 thread) with the Cranelift JIT
Model checking completed. No error has been found.
2 states generated, 1 distinct states found, 0 states left on queue.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config ConstantTail.cfg ConstantTail`
exits 75:

```text
Error: Attempted to apply Tail to the empty sequence.
Error: The error occurred when TLC was evaluating the nested
expressions at the following positions:
0. Line 4, column 9 to line 4, column 13 in ConstantTail
1. Line 7, column 8 to line 7, column 24 in ConstantTail
```

### Variants

Each row replaces one definition of the module above. Both WarpSpec revisions give the same
result on every row.

| Definition | TLC | WarpSpec |
| --- | --- | --- |
| `Inv == Tail(<<>>) = <<>>` | exit 75, `Tail` error | exit 0 |
| `Inv == Tail(<<>>) # <<>>` | exit 75, `Tail` error | exit 12, invariant violated by the initial state |
| `Inv == Len(SubSeq(<<>>, 1, 1)) = 0` | exit 75, `SubSeq` error | exit 0 |
| `Inv == Len(SubSeq(<<1>>, 1, 3)) = 1` | exit 75, `SubSeq` error | exit 0 |
| `Inv == SubSeq(<<1, 2>>, 0, 1) = <<>>` | exit 75, `SubSeq` error | exit 0 |
| `Inv == SubSeq(<<1, 2>>, -1, 1) = <<>>` | exit 75, `SubSeq` error | exit 0 |
| `Init == x = Tail(<<>>)` | exit 75, `Tail` error | exit 0 |
| `Next == \E p \in {Tail(<<>>)} : x' = 1` | exit 255, `Tail` error | exit 0 |
| `Inv == Head(<<>>) = 0` | exit 75, `Head` error | exit 1, refused: "Head of <<>>" |
| `Init == x \in {<<>>, <<1>>}`, `Inv == Len(Tail(x)) = 0` | exit 75, `Tail` error | exit 76, evaluating `Inv` failed |
| `Init == x \in {<<>>, <<1>>}`, `Inv == Len(SubSeq(x, 1, 2)) <= 1` | exit 75, `SubSeq` error | exit 76, encoding overflow evaluating `Inv` |

The last two rows are the run-time evaluator, which checks the domain.

## Expected behavior

WarpSpec should treat `Tail(<<>>)` and a `SubSeq` whose bounds are outside the domain of a
constant sequence as it treats `Head(<<>>)`, or as its run-time evaluator does: stop with an
evaluation error, not produce a value.

## Impact

In corpus98-warpspec, a 100,000-entry pbt campaign of TLC against WarpSpec, 13 entries on
which TLC stopped with one of these errors got a verdict from WarpSpec: 7 passed, such as
`0bd526bf`, `5e3b2104` and `15826c86`, and 6 reported a counterexample, such as `320058b8`
and `c9a7051f`. In `320058b8` the invariant is `{CASE step <= step -> Tail(<<>>) [] ...} \in
{...}`, and WarpSpec reports its violation in the initial state. Because these expressions
are folded before the search, WarpSpec gives a verdict, pass or violation, for a specification
whose invariant or next-state relation is undefined, where a TLC user gets an error that
points to the expression.

## Resolution

WarpSpec fixed this in `3407a6e8` (praveenperera/warpspec
`3407a6e8e1f25bb5045044c1d5b2356141639525`, "Fail constant Tail and SubSeq out of range as
TLC", 2026-12-03). Its parent `43763537` still gives a verdict on the first eight rows of
[Variants](#variants), and `3407a6e8` stops on all of them with an evaluation error. Both were
built with `make warpspec-build`.

Rechecked on 2026-12-05 with WarpSpec `3ba4f18` (`3ba4f184237c3b3e96182acbe61adf54e111a912`,
the head of the default branch) against TLC `5073dc5` (tlaplus/tlaplus
`5073dc59fc5b1e90558b178f034f910a0d1aab2d`), with `warpspec check` and with `warpspec tlc`:
the reproduction and the `Inv` rows exit 75, as TLC does. The `Init` row, checked with
`Inv == TRUE`, exits 75 with TLC. The `Next` row exits 75 where TLC exits 255, which is TLC's
[`tlc-002`](../TLC/tlc-002.md). In corpus99-warpspec-gpu, `3ba4f18` exits 75 on all 14 entries
that `6ba9097` passed or reported a violation on. The last variant row, `SubSeq` of a variable
in an invariant, is the run-time evaluator, not this defect. It still exits 76, with "Encoding
overflow evaluating invariant Inv", where TLC exits 75; that is [`warpspec-006`](warpspec-006.md). FuzzTLA `d6ce11e4`.

Rechecked on 2026-12-09 with WarpSpec `e9becb8b` (praveenperera/warpspec
`e9becb8b3eddc1b08e9b7204644ec5216f7d6720`, the head of `master` after v0.3.2), which `main`
pins, against TLC `ee917f6` (tlaplus/tlaplus `ee917f66ce5cd75fe18845f5fdd9aa0dbdf41e9c`,
tla2tools 2026-12-06), with the CPU preset (`--cpu-backend auto`) and with
`--cpu-backend jit`: the reproduction and every variant row give TLC's exit status. The `Next`
row now exits 255, as TLC does, and the last row 75, since `warpspec-006` is fixed. All 7
corpus98-warpspec aggregator entries of this finding give TLC's exit status. FuzzTLA
`918a990f`.
