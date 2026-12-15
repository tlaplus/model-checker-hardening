---
state: closed
labels: [ttla]
---

# ttla reports a set filter over the accumulator of an Apalache fold as not enumerable

## Summary

When the operator of `ApaFoldSeqLeft` or `ApaFoldSet` returns a set filter whose set is
computed from the accumulator, such as `{ f \in <<acc>>[1] : TRUE }`, the fold's result is a
set that ttla cannot enumerate after two or more steps. Comparing, subsetting, filtering or
storing it fails with "Attempted to enumerate { x \in S : p(x) } when S: {x \in {1}} is not
enumerable" or "Attempted to compute the fingerprint of the non-enumerable set {x \in {x \in
{1}}}", exit 75. The set printed is the unevaluated filter. TLC evaluates the fold to `{1}`. The
same operator applied twice by hand, or by a user-defined `RECURSIVE` fold, works, as does a fold
of one step or a filter directly over `acc`.

Observed with ttla `a4fd43b` (voiys/tiger-tla `a4fd43b011305afabdc19df20d3a16766910273b`,
v0.10.1, 2026-12-10) in corpus105-ttla, run with `-workers 1 -deadlock`, as the x86-64 binary of
the campaign and as the aarch64 build of `make ttla-build`. The head of `main`, `402143f`
(2026-12-10), changes only documentation, benchmarks, packaging and the agent skill text. The
reference is TLC `308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`,
tla2tools 2026-12-11) on OpenJDK 25.0.5.1, with FuzzTLA's `Apalache.tla`. Apalache (`0.63.0`,
`67b8ec69`) is not involved. FuzzTLA `af44a4bc`. No issue of voiys/tiger-tla covers it on
2026-12-11.

Fixed in ttla by `b0cd45b`, released in `v0.12.1`, which gives TLC's exit status on the reproduction
and every variant row.

## Reproduction

`FoldFilter.tla`:

```tla
---- MODULE FoldFilter ----
EXTENDS Integers, Apalache
VARIABLE x
L(acc, e) == { f \in <<acc>>[1] : TRUE }
Init == x = 0
Next == UNCHANGED x
Inv == ApaFoldSeqLeft(L, {1}, <<1, 2>>) = {1}
====
```

`FoldFilter.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
ttla -workers 1 -deadlock -config FoldFilter.cfg FoldFilter.tla
```

ttla exits 75:

```text
Error: Evaluating invariant Inv failed.
Attempted to enumerate { x \in S : p(x) } when S:
{x \in {1}}
is not enumerable
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config FoldFilter.cfg FoldFilter`, with
FuzzTLA's `Apalache.tla` on the class path, exits 0.

### Variants

Each row replaces `Inv`, or `Init` where it says so, in the module above. `Fold` is
`RECURSIVE Fold(_, _)` with `Fold(acc, n) == IF n = 0 THEN acc ELSE Fold({ f \in <<acc>>[1] :
TRUE }, n - 1)`.

| Change | TLC | ttla |
| --- | --- | --- |
| `Inv == ApaFoldSeqLeft(L, {1}, <<1, 2>>) = {1}` | 0 | 75, not enumerable |
| `Inv == ApaFoldSet(L, {1}, {1, 2}) = {1}` | 0 | 75, not enumerable |
| `Init == x = ApaFoldSeqLeft(L, {1}, <<1, 2>>)`, `Inv == TRUE` | 0 | 75, "fingerprint of the non-enumerable set" |
| `L` with `[a \|-> acc]["a"]` in place of `<<acc>>[1]` | 0 | 75, not enumerable |
| `Inv == ApaFoldSeqLeft(L, {1}, <<1>>) = {1}` | 0 | 0 |
| `Inv == L(L({1}, 1), 2) = {1}` | 0 | 0 |
| `Inv == Fold({1}, 2) = {1}` | 0 | 0 |

## Expected behavior

ttla should evaluate the fold to the set `{1}`, as it does for the same operator applied by hand.

## Impact

In corpus105-ttla, 5 of the 437 aggregator deviations: ttla exits 75 where TLC passes (3) or
reports a violation (2). An example is `9ff03714`, whose invariant is `ApaFoldSeqLeft(Lambda3,
{...}, <<...>>) \subseteq {...}` with `Lambda3(parameter1, parameter2) == { filtered4 \in
[field0 |-> parameter1]["field0"] : FALSE }`. The fuzzer writes such folds often; in a
hand-written specification, any fold whose operator filters a set taken from the accumulator is
affected.

## Resolution

ttla fixed this in
[`b0cd45b`](https://github.com/voiys/tiger-tla/commit/b0cd45b0318410a6557ed30596ab2a9a46f65c8c),
"fix(conformance,ci): resolve FuzzTLA findings, CI regressions, and add --perf-report", released in
`v0.12.1` (`21b9ac6f0030e3a14edbbe885f3fce9e6a54294b`), which [PR
#542](https://github.com/tlaplus/model-checker-hardening/pull/542) pins. Its parent `9ce8731` still
exits 75 on the reproduction and the first four variant rows, and `b0cd45b` exits 0 on them, as TLC
does. Both were built with `zig build -Doptimize=safe`, Zig 0.17.1, on aarch64 Linux.

Rechecked on 2026-12-15 with ttla `v0.12.1` against TLC `3ebc60c` (tlaplus/tlaplus
`3ebc60cede06482dd9cd5e5718c759a0d95cea3d`, tla2tools 2026-12-12) on OpenJDK 25.0.5.1, with
`-workers 1 -deadlock`: the reproduction and every variant row give TLC's exit status. In
corpus105-ttla, `9ff03714` now exits 0, as TLC `308bdb6` does; the campaign's `a4fd43b` exits 75.
FuzzTLA `12142110`.
