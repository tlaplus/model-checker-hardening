---
state: closed
labels: [manyan]
---

# Manyan crashes with a segmentation fault on an evaluation error in a property subformula it evaluates without a state

## Summary

Before the search, Manyan turns each temporal property into its tableau formula and evaluates
the parts it considers state-independent. In `<>(IF VariantFilter("A", {Variant("A", x), 1})[1]
THEN TRUE ELSE TRUE)` it evaluates the condition of the `IF` that way, although the condition
reads the state variable `x` through the variant. The set `{[A |-> x], 1}` cannot be built, since
TLC cannot compare a record with an integer. On that error Manyan reads the value of `x` from a
state it does not have and dies of a segmentation fault, exit 139, without output. TLC reports
the comparison error in the initial state; under `<>` it exits 255, by
[`tlc-010`](../TLC/tlc-010.md).

The crash is a null-pointer read: `memcpy` copies 32 bytes from address 0, called from `force`.
The call chain from `main` is `check_model`, `negation`, `to_tf`, `stateless_value`, then the
evaluator (`ev_apply`, `ev_call`, `ev_map`, `ev_filter`, `force`). In the three corpus entries
below the chain also passes through `stateless_value` under `to_tf`. It differs from
[`manyan-024`](manyan-024.md), a crash in `fr_var` that `38a1d5c` fixed: that commit's parent
and the commit itself crash on all three entries.

Observed with Manyan `v0.27.0` (soasme/manyan `faa057ba01223cb2b23511bc136f6e598b12036e`,
2026-12-14), the version that corpus114-manyan runs as an x86-64 build, and rerun on aarch64
builds of `make manyan-build`. It reproduces on soasme/manyan
`29cd986ca668d40356ae45b575b981aaa72a2da6` (after `v0.30.1`, the head of `main` on 2026-12-19),
and on `v0.30.1` (`2b31769`), the version that `checkers/manyan` pins.
No soasme/manyan issue covers it on 2026-12-19. The reference is TLC `7c00e6c`
(tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `b5e72e3a`.

Fixed in [Manyan v0.31.0](https://github.com/soasme/manyan/releases/tag/v0.31.0), by
[`cc0a3a00`](https://github.com/soasme/manyan/commit/cc0a3a00): a lazy value computed without a
state, as the condition tried while the property is translated, is no longer kept as one that read
the state, which Manyan then copied from no state. Every row of the variants table gives TLC's exit
status.

## Reproduction

`VariantSegv.tla`, with FuzzTLA's `Variants.tla` beside it:

```tla
---- MODULE VariantSegv ----
EXTENDS Integers, Variants
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Prop == <>(IF VariantFilter("A", {Variant("A", x), 1})[1] THEN TRUE ELSE TRUE)
====
```

`VariantSegv.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
manyan -workers 1 -deadlock -config VariantSegv.cfg VariantSegv.tla
```

Manyan prints nothing and exits 139, a segmentation fault.

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config VariantSegv.cfg VariantSegv` exits
255:

```text
Implied-temporal checking--satisfiability problem has 1 branches.
Computing initial states...
Error: Attempted to compare integer 1 with non-integer:
[A |-> 0]
While working on the initial state:
x = 0

1 states generated, 1 distinct states found, 1 states left on queue.
The depth of the complete state graph search is 1.
```

### Variants

Each row replaces `Prop`. "Error" is the comparison error; the result is the same on `v0.27.0`
and `29cd986`.

| `Prop` | TLC | Manyan |
| --- | --- | --- |
| `<>(IF VariantFilter("A", {Variant("A", x), 1})[1] THEN TRUE ELSE TRUE)` | 255, error | 139 |
| `<>(IF VariantFilter("A", {Variant("A", x), 1})[1] THEN x = 0 ELSE x = 1)` | 255, error | 139 |
| `[]<>(IF VariantFilter("A", {Variant("A", x), 1})[1] THEN TRUE ELSE TRUE)` | 255 | 139 |
| `(IF VariantFilter("A", {Variant("A", x), 1})[1] THEN TRUE ELSE TRUE) ~> FALSE` | 255, error | 139 |
| `[](IF VariantFilter("A", {Variant("A", x), 1})[1] THEN TRUE ELSE TRUE)` | 75, error | 75, error |
| `<>(VariantFilter("A", {Variant("A", x), 1})[1] = 0)` | 255, error | 255, error |
| `<>(IF VariantFilter("A", {Variant("A", 0), 1})[1] THEN TRUE ELSE TRUE)` | 255 | 255 |
| `<>(IF VariantFilter("A", {Variant("A", x)})[1] THEN TRUE ELSE TRUE)` | 255, a set applied as a function | 255, the same |
| `<>(IF {e \in {[A \|-> x], 1} : TRUE} = {} THEN TRUE ELSE TRUE)` | 255, error | 255, error |

`[]` with a state predicate is an invariant to both tools, so Manyan does not build a tableau
for the fifth row. The crash needs the variable (seventh row) and the failing comparison (eighth
row). Written without `VariantFilter`, the same set does not crash Manyan (last row).

## Expected behavior

Manyan should treat a subformula that depends on a state variable as state-dependent and report
the evaluation error, as TLC does.

## Impact

In corpus114-manyan, 3 of the 44 Manyan crashes where TLC did not crash, at 1,001,101 entries:
`b682db8e`, `7183abb7` and `e7daf228`. TLC reports an evaluation error, exit 75; Manyan exits
139 on both `v0.27.0` and `29cd986`. `b682db8e` reduces to
`(IF (CHOOSE b \in VariantFilter("A", {Variant("A", step), FALSE}) : FALSE)[FALSE] THEN FALSE
ELSE FALSE) ~> FALSE`, which crashes Manyan on its own. The reduced property of `7183abb7`
applies a `CHOOSE` over a `LET` operator folded by `ApaFoldSeqLeft`, whose body builds a set of
variants that holds `var1` and cannot be compared, again inside an `IF` with constant branches;
it crashes in `force` under `ev_setenum`. `e7daf228` was not reduced; it crashes on the same
chain through `stateless_value` and `to_tf`.

A fourth crash, `eb004784`, has the same null read in `force` (from `ev_eq`), but Manyan reaches it
while it splits `Next` into actions (`split_action`, `split_next`), before the search. Its action
binds `\E actionParam78 \in {...}` to a set built from a record `[field26 |-> var0, ...]` inside
an `IF` with constant branches. It was reduced to a 2,500-character action, not further. The same
crash in corpus115-manyan reduces to a bound of `Next` and is [`manyan-034`](manyan-034.md),
which `cc0a3a00` fixes too.

In corpus115-manyan, an `mt` campaign of Manyan `v0.30.1` alone at 1,001,103 entries, 7 of the 8
Manyan segmentation faults are this defect, all in property runs: in `d39ca238`, `100f308c`,
`138650eb`, `48c89759`, `14d6414f` and `0479c92b` gdb shows the null read in `force` under
`stateless_value` and `to_tf`, and in `1e0bd210` under `bounds_domain` and `to_tf`. Each crashes
on `cd165c88` and gives TLC's exit status on `cc0a3a00`.
