---
state: closed
labels: [manyan]
---

# Manyan crashes with a segmentation fault on an evaluation error in an `\E` bound of `Next` that it evaluates without a state

## Summary

Before the search, Manyan splits the next-state relation into its actions and evaluates the
parts it considers state-independent, among them the bound of an `\E`. In
`\E p \in {F(VariantFilter("A", {TRUE, Variant("B", x)}) = {}) * 1} : FALSE`, with
`F(n) == [k \in {n} |-> k][n]`, the bound reads the state variable `x` through the variant. The
set `{TRUE, [B |-> x]}` cannot be built, since TLC cannot compare a record with a Boolean. On that
error Manyan reads the value of `x` from a state it does not have and dies of a segmentation
fault, exit 139, without output. TLC reports the comparison error and exits 75.

The crash is the null read of [`manyan-032`](manyan-032.md), `memcpy` from address 0 called from
`force`, reached from `split_next` instead of the tableau construction: the call chain from
`main` is `check_model`, `split_next`, `split_action`, `ev_setenum`, `ev_call`, `ev_apply`,
`ev_fcn`, `bounds_domain`, `ev_setenum`, `force`, `ev_eq`, `ev_call`, `ev_map`, `ev_filter`,
`force`. Applying `F` and multiplying by 1 are both needed: without either, Manyan reports the
error as TLC does. corpus114-manyan had one such crash, `eb004784`, which its report left
unreduced.

Observed with Manyan `v0.30.1` (soasme/manyan `2b31769dbc86ae6edd67c404c53195c6cbb8441a`,
2026-12-19), the version that corpus115-manyan runs as an x86-64 build, and rerun on aarch64
builds of `make manyan-build`. It reproduces on `v0.27.0` (`faa057b`). The reference is TLC
`7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16)
on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `1c287b17`.

Fixed in [Manyan v0.31.0](https://github.com/soasme/manyan/releases/tag/v0.31.0), by
[`cc0a3a00`](https://github.com/soasme/manyan/commit/cc0a3a00), the fix of `manyan-032`: its
parent `cd165c88` crashes, and `cc0a3a00`, `v0.31.0` (`0d4916a`) and `7f00845` (0.32.3, the head
of `main` on 2026-12-21) give TLC's exit status on the reproduction and on the corpus entry.

## Reproduction

`BoundSegv.tla`, with FuzzTLA's `Variants.tla` beside it:

```tla
---- MODULE BoundSegv ----
EXTENDS Integers, Variants
VARIABLE x
F(n) == [k \in {n} |-> k][n]
Init == x = 0
Next == \E p \in {F(VariantFilter("A", {TRUE, Variant("B", x)}) = {}) * 1} : FALSE
====
```

`BoundSegv.cfg`:

```text
INIT Init
NEXT Next
```

```sh
manyan -workers 1 -deadlock -config BoundSegv.cfg BoundSegv.tla
```

Manyan `v0.30.1` prints nothing after its version line and exits 139, a segmentation fault.

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config BoundSegv.cfg BoundSegv` exits
75:

```text
Computing initial states...
Finished computing initial states: 1 distinct state generated at 2026-12-21 19:38:19.
Error: TLC threw an unexpected exception.
This was probably caused by an error in the spec or model.
See the User Output or TLC Console for clues to what happened.
The exception was a java.lang.RuntimeException
: Attempted to compare the function [B |-> 0] with the value:
TRUE
Error: The behavior up to this point is:
State 1: <Initial predicate>
x = 0

Error: TLC was unable to fingerprint.
```

Manyan `v0.31.0` prints the same and exits 75.

### Variants

Each row replaces `Next`. `F` is the operator of the module above.

| `Next` | TLC | Manyan `v0.30.1` |
| --- | --- | --- |
| `\E p \in {F(VariantFilter("A", {TRUE, Variant("B", x)}) = {}) * 1} : FALSE` | 75 | 139 |
| the same with `IF … * 1 = 0 THEN 1 ELSE 2` as the element | 75 | 139 |
| `\E p \in {IF F(VariantFilter("A", {TRUE, Variant("B", x)}) = {}) = 0 THEN 1 ELSE 2} : FALSE`, without `* 1` | 75 | 75 |
| `\E p \in {IF F({TRUE, Variant("B", x)} = {}) * 1 = 0 THEN 1 ELSE 2} : FALSE`, without `VariantFilter` | 75 | 75 |
| `x' = IF F(VariantFilter("A", {TRUE, Variant("B", x)}) = {}) * 1 = 0 THEN 1 ELSE 2`, not a bound | 75 | 75 |

With `F` defined as `LET f[k \in 0..n] == k IN f[n]`, or as the corpus's `IntFibFun`, the
parent `cd165c88` crashes too.

## Expected behavior

Manyan should report the comparison error and exit 75, as TLC does.

## Impact

In corpus115-manyan, 1 of the 8 Manyan segmentation faults at 1,001,103 entries: `6c8dfed3`, a
relation run, which was reduced to the reproduction by delta debugging over lines and tokens,
then by replacing bracketed groups with constants, then by hand. The other 7 are
[`manyan-032`](manyan-032.md).
