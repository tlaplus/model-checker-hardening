---
state: closed
labels: [manyan]
---

# Manyan evaluates the consequent of `[]P ~> Q` and `[]P => Q` when `[]P` never holds

## Summary

Manyan reports an evaluation error in `Q` for `[]b ~> Q` and `[]b => Q` on a specification in
which `b` is always `FALSE`. TLC never evaluates `Q` there and reports that the property
holds, which it does for any value of `Q`.

When the antecedent is not an always formula, as in `b ~> []Q`, `<>b ~> []Q` or
`<>[]b => <>Q`, TLC evaluates `Q` too, and both tools report the error.

Observed with Manyan `v0.19.1` (soasme/manyan `5a9b46a24045f397216034a3a4fb24a0e73a46d0`,
2026-11-29), built with GCC 13.3.0 by `make manyan-build` on aarch64 Linux; corpus94-manyan
ran an x86-64 build of the same revision. It reproduces on soasme/manyan
`8b29a2a8feb9608f38a816d3bc81a8c88e48c3b7` (after `v0.20.2`, 2026-12-01). The reference is
TLC `40a7882` (tlaplus/tlaplus `40a7882d69f4d99c29b431d53345417a17812625`, tla2tools
2026-11-28) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`eac7b85c`.

Fixed in [Manyan v0.20.3](https://github.com/soasme/manyan/releases/tag/v0.20.3), by
`f62184c`.

## Reproduction

`EagerLeads.tla`:

```tla
---- MODULE EagerLeads ----
EXTENDS Integers, Sequences
VARIABLES x, b
Init == x = 0 /\ b = FALSE
Next == x < 2 /\ x' = x + 1 /\ b' = FALSE
Spec == Init /\ [][Next]_<<x, b>>
Prop == []b ~> (Head(<<>>) = x)
====
```

`EagerLeads.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
manyan -workers 1 -deadlock -config EagerLeads.cfg EagerLeads.tla
```

Manyan exits 255:

```text
Finished computing initial states: 1 distinct state generated.

Error: Attempted to apply Head to the empty sequence.
Error: The behavior up to this point is:
State 1: <Initial predicate>
/\ b = FALSE
/\ x = 0

2 states generated, 2 distinct states found, 1 states left on queue.
The depth of the complete state graph search is 2.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config EagerLeads.cfg EagerLeads`
exits 0 with `Model checking completed. No error has been found.`

### Variants

Each row is the body of `Prop ==` in the module above. "Error" is the `Head` error above.

| Property | TLC | Manyan |
| --- | --- | --- |
| `[]b ~> (Head(<<>>) = x)` | no error | error |
| `[]b ~> [](Head(<<>>) = x)` | no error | error |
| `[]b ~> <>(Head(<<>>) = x)` | no error | error |
| `[]b ~> [](x = 0 \/ Head(<<>>) = x)` | no error | error |
| `[]b ~> []([z \in {1} \|-> b][2 + x])` | no error | domain error |
| `[]b => [](Head(<<>>) = x)` | no error | error |
| `[]b => <>(Head(<<>>) = x)` | no error | error |
| `[](b => (Head(<<>>) = x))` | no error | no error |
| `[](b /\ (Head(<<>>) = x)) ~> FALSE` | no error | no error |
| `b ~> [](Head(<<>>) = x)` | error | error |
| `<>b ~> [](Head(<<>>) = x)` | error | error |
| `<>[]b => <>(Head(<<>>) = x)` | error | error |

## Expected behavior

Manyan should not evaluate the consequent in states where no behavior can satisfy the
antecedent, and should report that the rows TLC passes hold.

TLC's own eager evaluation of property operands is
[`tlc-025`](../TLC/tlc-025.md). This defect is the converse: TLC is lazy here, and Manyan,
which follows TLC's error conventions, is eager.

## Impact

In corpus94-manyan, a 250,000-entry pbt campaign, TLC passed 3 entries on which Manyan
reported such an error: `7ec80f17` (`[]var1 ~> [](F)` with a domain error in `F`), `b722f231`
and `1e5283bf` (a `CASE` without a true arm under the consequent). In each, the antecedent's
variable stays `FALSE`. Manyan's report is a spurious error on a property that holds.

The corpus89-manyan report recorded one entry of this kind, `79a41f31`, among the differences
it did not file.

## Resolution

Manyan fixed this in
[`f62184c`](https://github.com/soasme/manyan/commit/f62184c78dbecb42309ff33686c3a6c1f2c5d845),
"Fix model-checker-hardening issues manyan-015 through manyan-019", released in
[Manyan v0.20.3](https://github.com/soasme/manyan/releases/tag/v0.20.3) (soasme/manyan
`928f503ae8beb2b25ea358d7ba9e70a8fcf62954`, 2026-12-02), which `main` pins. Its parent
`8b29a2a` fails the reproduction and `f62184c` passes it; both were built with `make
manyan-build`.

Rechecked on 2026-12-02 with `v0.20.3` against TLC `40a7882`: the reproduction and every
variant row give TLC's exit status. FuzzTLA `faacb462`.
