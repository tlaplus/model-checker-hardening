# Functions with an empty bound and an infinite one

Found while [cross-checking](../docs/reports/cross-check-generic-checkers.md#61-the-tests-of-the-partly-fixed-irontla-findings)
the generic checkers on 2026-12-22, by hand-written modules; no campaign has shown it.

The domain of `[a \in {}, b \in Int |-> 1]` is `{} \X Int`, the empty set, so the function equals
`<<>>`. TLC cannot compare it with another function or keep it in a state: it stops with "Attempted
to compute the number of elements in the overridden value Int.", exit 75. everystate and WarpSpec
stop too. Manyan, ttla, tlx, tla-rs and IronTLA evaluate the comparison to `TRUE` and pass.

TLC gives the value itself when the same function is written with one bound:
`[p \in {} \X Int |-> 1] = <<>>` is `TRUE`, and so is `DOMAIN [a \in {}, b \in Int |-> 1] = {}`. The
error is therefore a limit of TLC's constructor with several bounds, which counts the elements of
each bound, and not an undefined expression. The checkers that pass give the value that TLA+
defines, so the difference is not a finding against them. everystate and WarpSpec follow TLC, which
is no defect either. For a bound that is infinite beside a nonempty one, see
[function-over-infinite-domain](function-over-infinite-domain.md).

A quantifier is different: `\A a \in {}, b \in Int : TRUE` also stops TLC, but there a checker that
passes deviates from TLC's evaluation order, which is a finding, as
[`irontla-016`](../findings/irontla/irontla-016.md) and [`ttla-025`](../findings/ttla/ttla-025.md).

Observed with TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools
2026-12-16) on OpenJDK 25.0.5.1, and the heads of the generic checkers on 2026-12-22: Manyan
`1350e66`, tlx `c02c98c`, ttla `b0292c2`, everystate `06b376b`, tla-rs `c225326`, WarpSpec `d7af49c`
and IronTLA `7895464` (`v1.0.11`). Apalache (`0.63.0`, `67b8ec69`) rejects the comparison of the
function with itself: "Found a set map over an infinite set of CellTFrom(Int). Not supported." FuzzTLA
`4ed974e2`.

## Representative MWE

```tla
---- MODULE EmptyProduct ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Inv == [a \in {}, b \in Int |-> 1] = <<>>
====
```

With `INIT Init`, `NEXT Next` and `INVARIANT Inv`:

| `Inv` | TLC, everystate, WarpSpec | Manyan, ttla, tlx, tla-rs | IronTLA |
| --- | --- | --- | --- |
| `[a \in {}, b \in Int \|-> 1] = <<>>` | 75 | 0 | 0 |
| `[a \in {}, b \in Nat \|-> 1] # <<1>>` | 75 | 0 | 0 |
| `[b \in Int, a \in {} \|-> 1] = <<>>` | 75 | 0 | 75 |
| `[p \in {} \X Int \|-> 1] = <<>>` | 0 | 0 | 75 |
| `[a \in {}, b \in {1, 2} \|-> 1] = <<>>` | 0 | 0 | 0 |
| `DOMAIN [a \in {}, b \in Int \|-> 1] = {}` | 0 | 0 | 0 |

IronTLA stops with "Cannot enumerate infinite set" where the infinite set comes first or is a
factor of `\X`, see [`irontla-036`](../findings/irontla/irontla-036.md).
