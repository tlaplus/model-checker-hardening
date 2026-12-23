---
state: closed
labels: [everystate]
---

# everystate evaluates the body of a function constructor where TLC defers it, and defers it where TLC evaluates it

## Summary

TLC and everystate both keep a function constructor `[x \in S |-> e]` unevaluated in some
places, but not in the same places. An undefined `e`, such as a function applied outside its
domain, then stops one tool and not the other. TLC evaluates `e` when the constructor is the
direct operand of `DOMAIN`, of a `LET` definition, or of an operator of the Variants module, whose
`Variant(tag, v)` is the constructor `[t \in {tag} |-> v]`; it keeps `e` unevaluated while the
constructor is an element of a tuple or a set. everystate does the opposite: it evaluates `e` as
soon as the constructor becomes an element of a tuple or a set, and skips it under `DOMAIN` and in
`VariantTag` and `VariantGetOrElse`. Where TLC reports the error with exit 75, everystate passes or
reports a violation, and the other way round.

[lazy-function-constructor](../../conformance/lazy-function-constructor.md) recorded this
difference for everystate `v0.4.6` in corpus96-everystate as a matter of evaluation order. Since
everystate claims TLC compatibility, and gives TLC's exit status for an error in a function value
since `0d28521` (#171) and `03a1867` (#174), the remaining difference is filed here.

Observed with everystate `v0.4.7` (mattzcarey/everystate
`bebe03c3ca59a197176f4d373771cf75bcd0307e`, 2026-12-09) in corpus103-everystate. It reproduces on
`fa1dad3` (mattzcarey/everystate `fa1dad38bf6fcbd4fb44690d7b485adc8315cbbe`, 2026-12-11, the head of
`main`), built with cargo 1.99.1 by `make everystate-build` on aarch64 Linux. The reference is TLC
`ee917f6` (tlaplus/tlaplus `ee917f66ce5cd75fe18845f5fdd9aa0dbdf41e9c`, tla2tools 2026-12-06) on
OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `603c7f92`.

## Reproduction

`LazyConstructor.tla`, with FuzzTLA's `Variants.tla` beside it:

```tla
---- MODULE LazyConstructor ----
EXTENDS Integers, Sequences, Variants
VARIABLE f
Init == f = [i \in {"1"} |-> FALSE]
Next == UNCHANGED f
Inv == DOMAIN [i \in {1} |-> f["ZH"]] = {1}
====
```

`LazyConstructor.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
everystate -workers 1 -deadlock -config LazyConstructor.cfg LazyConstructor.tla
```

everystate does not evaluate `f["ZH"]`, and exits 0. TLC exits 75:

```text
Error: Attempted to apply function:
("1" :> FALSE)
to argument "ZH", which is not in the domain of the function.
While working on the initial state:
f = ("1" :> FALSE)

Error: TLC was unable to fingerprint.
```

With `Inv == DOMAIN (<<[i \in {1} |-> f["ZH"]]>>[1]) = {1}`, TLC exits 0 and everystate 75, with
the same message.

### Variants

Each row is the body of `Inv` in the module above; "error" is the function-application error,
exit 75. everystate `v0.4.7` gives the same result as `fa1dad3` on every row.

| `Inv` | TLC | everystate |
| --- | --- | --- |
| `DOMAIN [i \in {1} \|-> f["ZH"]] = {1}` | error | no error |
| `LET g == [i \in {1} \|-> f["ZH"]] IN DOMAIN g = {1}` | error | no error |
| `VariantTag(Variant("T", f["ZH"])) = "T"` | error | no error |
| `VariantGetOrElse("U", Variant("T", f["ZH"]), 0) = 0` | error | no error |
| `DOMAIN (<<[i \in {1} \|-> f["ZH"]]>>[1]) = {1}` | no error | error |
| `VariantTag(<<Variant("T", f["ZH"]), "">>[1]) = "T"` | no error | error |
| `[i \in {1} \|-> f["ZH"]] # <<>>` | error | error |

## Expected behavior

everystate should evaluate the body of a function constructor exactly where TLC does, so that an
undefined body gives TLC's result.

## Impact

FuzzTLA's `Variants` module defines every variant as such a constructor, and generated modules
use variants and function constructors throughout, so the difference shows up in every campaign.
In corpus103-everystate it explains about 178 of the 1,942 deviations that remain on `fa1dad3`.
TLC reports the error and everystate does not on about 139: everystate reports an invariant or
property violation (87, such as `02a9e03a`, `VariantTag(Variant(t, e))` in `Init`), passes (44,
such as `0b2e8543`) or exits 255 or 151 on another error (8). everystate reports the error and
TLC does not on about 39: TLC reports a violation (23, such as `0f17f953`, a `Variant` in a set
under `IsFiniteSet`) or passes (16, such as `167d3a2f`, and `514a57a2`, `VariantGetOrElse` in a
property). The counts come from where each tool's error lies, inside a `Variant` or a function
constructor, and were checked by hand on a sample, so they are approximate. A user who relies on
everystate to report an undefined value as TLC does gets a different verdict.

## corpus107-everystate

Every row of the table above gives the same result on everystate `v0.4.11`
(mattzcarey/everystate `7c0442bc8422ff7484bd244442d81718d417c407`, 2026-12-12) against TLC
`308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`). corpus107-everystate (TLC
`308bdb6` against everystate `v0.4.7`, 500,000 entries, FuzzTLA `b8386c43`) has about 178
entries of this finding, all on `v0.4.11` as on `v0.4.7`. TLC reports the error and everystate
does not on 119: everystate reports an invariant violation in an initial state (93, such as
`004b95f4`, a `Variant` under `VariantGetOrElse` in `Init`), passes (17, such as `09a79327`),
reports another violation (7) or decides a constant invariant `FALSE` and exits 151 (2, such as
`7b146d48`). everystate reports the error and TLC does not on 55: TLC passes (33, such as
`014edbb4`, a primed variable in a constructor's body under `ENABLED`) or reports a violation
(22). On 4 both fail on different errors or with different statuses, such as `7d523e1a`, where
TLC reports `Head(<<>>)` in a `Variant` body as "TLC was unable to fingerprint", exit 75, and
everystate exits 255 on the same error. The counts come from where each tool's error lies, from a
rerun without the `PROPERTY`, and from a hand check of the errors that everystate prints without
a position, so they are approximate. Apalache (`0.63.0`, `67b8ec69`) is not involved.

## Resolution

everystate fixed this in
[`b0a4442c`](https://github.com/mattzcarey/everystate/commit/b0a4442c2a1cfc7f985b10fb4ee913abb42f393e),
"Evaluate temporal properties, function constructors and UNION as TLC does", released in `v0.4.14`.
Its parent `06b376b` fails tests of this finding. `checkers/everystate` pins `v0.4.14`
(mattzcarey/everystate `2ac4793c49a5c90adf77b3951b0ef61733040488`).

Rechecked on 2026-12-23 with `v0.4.14`, built by `make everystate-build` on aarch64 Linux, against
TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16):
the reproduction and every variant row give TLC's exit status. So do 14 further shapes, such as a
function constructor in a set, in `CHOOSE` and under `EXCEPT`. FuzzTLA `53997db1`.
