---
state: closed
labels: [ttla]
---

# ttla evaluates the value of a variant where TLC defers it

## Summary

FuzzTLA's `Variants` module, like the one bundled with ttla, defines `Variant(tag, v)` as the
function constructor `[t \in {tag} |-> v]`. TLC keeps such a constructor unevaluated while it is
an element of a tuple and only its domain is needed, so `VariantTag` and `VariantGetOrElse` with
another tag never evaluate `v`
([lazy-function-constructor](../../conformance/lazy-function-constructor.md)). ttla implements
the Variants operators as built-ins and evaluates `v` when the variant is taken from a tuple or
when the result of `VariantGetOrElse` is applied further. An undefined `v`, such as a function
applied outside its domain, then stops ttla with exit 75 where TLC passes. A plain function
constructor in a tuple is deferred by both tools; where TLC evaluates the value, such as a
variant passed to `VariantTag` directly, both report the error.

Observed with ttla `a4fd43b` (voiys/tiger-tla `a4fd43b011305afabdc19df20d3a16766910273b`,
v0.10.1, 2026-12-10) in corpus105-ttla, run with `-workers 1 -deadlock`, as the x86-64 binary of
the campaign and as the aarch64 build of `make ttla-build`. The head of `main`, `402143f`
(2026-12-10), changes only documentation, benchmarks, packaging and the agent skill text. The
reference is TLC `308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`,
tla2tools 2026-12-11) on OpenJDK 25.0.5.1, with FuzzTLA's `Variants.tla`. Apalache (`0.63.0`,
`67b8ec69`) is not involved. FuzzTLA `af44a4bc`. No issue of voiys/tiger-tla covers it on
2026-12-11.

Fixed in ttla by `b0cd45b`, released in `v0.12.1`, which gives TLC's exit status on the reproduction
and every variant row.

## Reproduction

`LazyVariant.tla`:

```tla
---- MODULE LazyVariant ----
EXTENDS Integers, Sequences, Variants
VARIABLE f
Init == f = [i \in {"1"} |-> FALSE]
Next == UNCHANGED f
Inv == VariantTag(<<Variant("T", f["ZH"]), "">>[1]) = "T"
====
```

`LazyVariant.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
ttla -workers 1 -deadlock -config LazyVariant.cfg LazyVariant.tla
```

ttla exits 75:

```text
Error: Evaluating invariant Inv failed.
Attempted to apply function:
["1" |-> FALSE]
to argument "ZH", which is not in the domain of the function.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config LazyVariant.cfg LazyVariant`, with
FuzzTLA's `Variants.tla` on the class path, exits 0.

### Variants

Each row is the body of `Inv ==` in the module above. "Error" is the function-application error.

| `Inv` | TLC | ttla |
| --- | --- | --- |
| `VariantTag(<<Variant("T", f["ZH"]), "">>[1]) = "T"` | no error | error |
| `VariantGetOrElse("U", <<Variant("T", f["ZH"])>>[1], 0) = 0` | no error | error |
| `VariantGetOrElse("U", Variant("T", f["ZH"]), [a \|-> 0])["a"] = 0` | no error | error |
| `DOMAIN (<<[i \in {1} \|-> f["ZH"]]>>[1]) = {1}` | no error | no error |
| `VariantGetOrElse("U", Variant("T", f["ZH"]), 0) = 0` | error | error |
| `VariantTag(Variant("T", f["ZH"])) = "T"` | error | error |

## Expected behavior

ttla's built-in Variants operators should defer the value of a variant where TLC's evaluation
of the module's definitions does, as ttla already does for a plain function constructor.

## Impact

In corpus105-ttla, ttla exits 75 on 4 aggregator deviations that agree with TLC once the
Variants operators are replaced by user-defined copies of their definitions: on 2 TLC passes and
on 2 it reports an invariant violation. An example is `ea04bb0b`, on which TLC passes and ttla
stops on a `CHOOSE` without a witness that TLC never evaluates. The 94 deviations that were not
attributed include more entries where ttla fails on an undefined value inside a variant, which
this rerun does not separate from other causes. Generated modules use variants often; a
hand-written specification is affected when a variant holds a partial expression.
[`everystate-007`](../everystate/everystate-007.md) is the everystate counterpart.

## Resolution

ttla fixed this in
[`b0cd45b`](https://github.com/voiys/tiger-tla/commit/b0cd45b0318410a6557ed30596ab2a9a46f65c8c),
"fix(conformance,ci): resolve FuzzTLA findings, CI regressions, and add --perf-report", released in
`v0.12.1` (`21b9ac6f0030e3a14edbbe885f3fce9e6a54294b`), which [PR
#542](https://github.com/tlaplus/model-checker-hardening/pull/542) pins. Its parent `9ce8731` still
exits 75 on the reproduction and the first three variant rows, and `b0cd45b` exits 0 on them, as TLC
does. Both were built with `zig build -Doptimize=safe`, Zig 0.17.1, on aarch64 Linux.

Rechecked on 2026-12-15 with ttla `v0.12.1` against TLC `3ebc60c` (tlaplus/tlaplus
`3ebc60cede06482dd9cd5e5718c759a0d95cea3d`, tla2tools 2026-12-12) on OpenJDK 25.0.5.1, with
`-workers 1 -deadlock`: the reproduction and every variant row give TLC's exit status. In
corpus105-ttla, `ea04bb0b` now exits 0, as TLC `308bdb6` does; the campaign's `a4fd43b` exits 75.
FuzzTLA `12142110`.
