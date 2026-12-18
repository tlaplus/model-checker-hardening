# TLC and everystate defer different subexpressions

Observed in corpus96-everystate, TLC against everystate, in both directions. Among the 1,996
aggregator deviations, 2 entries where TLC passed and everystate failed reduce to the shapes
below; 9 more of that direction were not reduced. The 37 entries where TLC reported an
undefined expression, other than `0^0` or a comparison with an infinite set, and everystate
passed are the opposite direction; they were not reduced one by one.

Both checkers evaluate lazily: an undefined subexpression is not an error unless the checker
evaluates it. They defer different subexpressions, so an undefined value that one checker
never evaluates stops the other one:
- **TLC** keeps a function constructor `[x \in S |-> e]` unevaluated while it is an element
  of a tuple and only its domain is needed. It evaluates `e` when the constructor is the
  direct operand of `DOMAIN`, of an operator such as `VariantTag`, or of a `LET` definition.
- **everystate** evaluates `e` as soon as the constructor becomes an element of a tuple, but
  skips it when `DOMAIN` is applied to the constructor itself. Its `Variant` is built in and
  defers the value under `VariantTag` and `VariantGetOrElse`.

FuzzTLA's `Variants` module defines `Variant(tag, v)` as `[t \in {tag} |-> v]`, so every
generated variant is such a constructor in TLC. An undefined value has no specified result,
and each tool's output is the outcome of its evaluation order; everystate, which follows TLC,
should follow TLC's order ([`everystate-007`](../findings/everystate/everystate-007.md)).

Observed with everystate `v0.4.6` (mattzcarey/everystate
`d29a5f40b0c0f05a664d0fda877342ef8fb05564`) and unchanged at `d3cbb45b5521`, against TLC
`faafd17` (tlaplus/tlaplus `faafd1753ce53f89ea378419a697cfd2c905f3b7`). Apalache (`0.63.0`,
`67b8ec69`) did not run. FuzzTLA `26cae06e`.

## Representative MWE

```tla
---- MODULE LazyConstructor ----
EXTENDS Integers, Sequences, Variants
VARIABLE f
Init == f = [i \in {"1"} |-> FALSE]
Next == UNCHANGED f
Inv == DOMAIN (<<[i \in {1} |-> f["ZH"]]>>[1]) = {1}
====
```

With `INIT Init`, `NEXT Next` and `INVARIANT Inv`, TLC exits 0, and everystate exits 76 with
`Attempted to apply function: ("1" :> FALSE) to argument "ZH", which is not in the domain of
the function.`

### Variants

Each row is the body of `Inv ==` in the module above. "Error" is the function-application
error.

| `Inv` | TLC | everystate |
| --- | --- | --- |
| `DOMAIN (<<[i \in {1} \|-> f["ZH"]]>>[1]) = {1}` | no error | error |
| `VariantTag(<<Variant("T", f["ZH"]), "">>[1]) = "T"` | no error | error |
| `DOMAIN [i \in {1} \|-> f["ZH"]] = {1}` | error | no error |
| `LET g == [i \in {1} \|-> f["ZH"]] IN DOMAIN g = {1}` | error | no error |
| `VariantTag(Variant("T", f["ZH"])) = "T"` | error | no error |
| `[i \in {1} \|-> f["ZH"]] # <<>>` | error | error |

Under `ENABLED`, the same difference meets an unbound primed variable. In entry `ceb98dae`,
TLC passes and everystate reports `the identifier var0 is either undefined`; it reduces to
`Inv == ENABLED (DOMAIN ((<<[i \in {1} |-> x]>>[1])') = {1})` with `Next == x' = x`, on which
TLC exits 0 and everystate 76.

Rechecked on 2026-12-09 with everystate `v0.4.7` (mattzcarey/everystate `bebe03c3ca59`) against
TLC `ee917f6`: every row and the `ENABLED` reduction give the same results, except that
everystate now exits 75 where it fails, as TLC does for an evaluation error.

everystate claims TLC compatibility, so the difference is filed as
[`everystate-007`](../findings/everystate/everystate-007.md). corpus103-everystate adds about 178
entries, all still differing on everystate `fa1dad3` (mattzcarey/everystate `fa1dad38bf6f`,
2026-12-11), and one more row: `VariantGetOrElse("U", Variant("T", f["ZH"]), 0) = 0`, an error in
TLC and none in everystate.

## WarpSpec

WarpSpec evaluates such a constructor's body where TLC does not, and fails where TLC passes;
this is the WarpSpec defect [`warpspec-003`](../findings/warpspec/warpspec-003.md).

## Manyan

Manyan follows TLC on every row above. It evaluates a variant's value in the domain of an applied
`LET` function definition, `LET r[t \in {V}] == e IN r[a]`, where TLC keeps it unevaluated; this
is the Manyan defect [`manyan-022`](../findings/manyan/manyan-022.md), the shape of
[`tlx-014`](../findings/tlx/tlx-014.md).
