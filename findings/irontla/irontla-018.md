---
state: closed
labels: [irontla]
---

# IronTLA evaluates the body of a function constructor that TLC never evaluates

## Summary

TLC keeps a function constructor `[i \in S |-> e]` unevaluated while it is an element of a tuple
and only its domain or another element is needed, and while it evaluates the function of an
application; FuzzTLA's `Variant(tag, v)` is such a constructor
([lazy-function-constructor](../../conformance/lazy-function-constructor.md)). IronTLA evaluates
`e` when the constructor is built. When `e` fails, as `<<>>[x]` does, IronTLA stops with the error,
exit 75 or 76, where TLC passes.

This is the direction of [`tla-rs-010`](../tla-rs/tla-rs-010.md) and
[`everystate-007`](../everystate/everystate-007.md) in which the other checker evaluates more, and
the shape of [`warpspec-003`](../warpspec/warpspec-003.md),
[`warpspec-011`](../warpspec/warpspec-011.md),
[`ttla-006`](../ttla/ttla-006.md) and [`tlx-014`](../tlx/tlx-014.md).

Observed with IronTLA 1.0.6 (miolini/irontla `84fb49aaed28d91351c79fed0c5fe3c4c016cb4a`, 2026-12-18,
the head of `main`), run with `--no-aot --no-gpu` as the static x86-64 build of `make
irontla-build`; the pinned v0.17.1 (`5b91dac`) gives the same exit status on the reproduction. The
reference is TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools
2026-12-16) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`b5e72e3a`. No miolini/irontla issue covers it on 2026-12-18.

Partly fixed in [`v1.0.11`](https://github.com/miolini/irontla/releases/tag/v1.0.11) (`7895464e`),
checked against TLC `7c00e6c` on 2026-12-22. `DOMAIN [i \in {1} |-> <<>>[x]]` now passes where TLC
exits 75 ([`irontla-030`](irontla-030.md)), and three of the rows that TLC passes still stop with
exit 75.

## Reproduction

`LazyConstructor.tla`:

```tla
---- MODULE LazyConstructor ----
EXTENDS Integers, Sequences, Variants
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
LenOf(s) == LET r[t \in {s}] == Len(t) IN r[s]
Inv == <<1, [i \in {1} |-> <<>>[x]]>>[1] = 1
====
```

`LazyConstructor.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config LazyConstructor.cfg LazyConstructor.tla
```

IronTLA exits 76:

```text
Error: Function applied off-dom (line 7)
Error: Failed to evaluate invariant.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config LazyConstructor.cfg LazyConstructor`
exits 0:

```text
Model checking completed. No error has been found.
```

### Variants

`V` stands for `VariantGetOrElse("A", Variant("B", CASE FALSE -> <<1>>), <<1, 2, 3>>)`. Each row
replaces `Inv`; the reproduction is the first.

| `Inv` | TLC | IronTLA |
| --- | --- | --- |
| `<<1, [i \in {1} \|-> <<>>[x]]>>[1] = 1` | 0 | 76 |
| `DOMAIN <<1, [i \in {1} \|-> <<>>[x]]>>[2] = {1}` | 0 | 76 |
| `VariantTag(<<Variant("T", <<>>[x]), "">>[1]) = "T"` | 0 | 76 |
| `<<DOMAIN [a \in {1} \|-> CHOOSE b \in {a} : FALSE]>>[1] = {1}` | 0 | 76 |
| `LenOf(V) = 3` | 0 | 76 |
| `DOMAIN [i \in {1} \|-> <<>>[x]] = {1}` | 75 | 76 |
| `Len(<<1, [i \in {1} \|-> <<>>[x]]>>) = 2` | 75 | 76 |

In the last two rows TLC evaluates `e` too: the constructor is the direct operand of `DOMAIN`, and
`Len` of the tuple normalizes it.

### Rows at `v1.1.1`

Checked on 2026-12-23 with `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`),
the static x86-64 build of `make irontla-build` run on aarch64 Linux, against TLC `7c00e6c`;
FuzzTLA `53997db1`. `v1.1.1` gives TLC's result on the rows above. A function constructor in the
body of another one is still evaluated:

| Definitions | TLC | IronTLA `v1.0.11` | IronTLA `v1.1.1` |
| --- | --- | --- | --- |
| `Inv == [i \in {1} \|-> [j \in {1, 2} \|-> <<1>>[j]]][1][1] = 1` | 0 | 75 | 75 |

The rows are the regression tests `irontla-018-v8`. They use `EXTENDS Integers, Sequences,
FiniteSets`, and `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` and `Spec == Init /\ [][Next]_x`
where a row does not define them.

## Expected behavior

IronTLA should defer the body of a function constructor where TLC does.

## Impact

Found by running the reproductions of the other generic checkers' findings on IronTLA ([cross-check
report](../../docs/reports/cross-check-generic-checkers.md)). The reproductions of `tla-rs-010`,
`warpspec-003`, `warpspec-011`, `ttla-006` and `tlx-014` fail on IronTLA.

## Resolution

IronTLA fixed this in
[`7dd13197`](https://github.com/miolini/irontla/commit/7dd13197c69c60901fd8911d5651b8e6de664d24),
released as `v1.1.2`. `v1.1.1` still fails tests of this finding and `v1.1.2` passes them.
`checkers/irontla` pins `v1.3.1` (miolini/irontla `53fe8412fc72f93b763bebebd84693fbb347cb7e`).

Rechecked on 2026-12-25 with `v1.3.1`, the static x86-64 build of `make irontla-build` run on
x86_64 Linux, against TLC `cc8aa01` (tlaplus/tlaplus `cc8aa015febd8504d74f19b475da489848af9de9`,
tla2tools 2026-12-24): the reproduction and every variant row give TLC's exit status.
FuzzTLA `b7b4710c`.
