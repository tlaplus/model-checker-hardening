---
state: open
labels: [tla-rs]
---

# tla-rs evaluates the subscript `v` of `WF_v(A)` and `ENABLED <<A>>_v` where `A` has no step

## Summary

`ENABLED <<A>>_v` holds in a state when some `A` step from it changes `v`. TLC evaluates `A`
first and evaluates `v` only on the successors that `A` produces, so in a state where `A` has no
step, `v` is never evaluated. `WF_v(A)` is checked through `ENABLED <<A>>_v` and `<<A>>_v`, and
TLC passes when `v` would fail to evaluate but `A` never has a step. tla-rs evaluates `v` in every
reachable state before it looks at `A`, and stops with an evaluation error: exit 1 on `74717cf`,
and 255 for a property or 75 for an invariant on `cf09881`.

Observed with tla-rs `74717cf` (fabracht/tla-rs `74717cf6fdcd69e668714b6643a955a58cc54eac`,
2026-12-11, version 0.24.13) in corpus112-tla-rs. It reproduces on `cf09881` (fabracht/tla-rs
`cf09881e79ba2df871f4263b78f3b4c713acb858`, 2026-12-16, the head of `main`); both were built with
cargo 1.99.1 by `make tla-rs-build` on aarch64 Linux. The reference is TLC `7c00e6c`
(tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `67286969`. No issue of
fabracht/tla-rs covers it on 2026-12-17.

## Reproduction

`WfSub.tla`:

```tla
---- MODULE WfSub ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == WF_(<<10, 20>>[x + 3])(FALSE)
====
```

`WfSub.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
tla --allow-deadlock --config WfSub.cfg WfSub.tla
```

tla-rs exits 255 (1 on `74717cf`):

```text
error: sequence index 3 out of bounds (sequence has 2 elements)
   |
   = note: error occurred while checking liveness property Prop
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config WfSub.cfg WfSub` reports "Model
checking completed. No error has been found." with 3 distinct states, and exits 0.

### Variants

Each row replaces `Spec`, `Prop` or adds `INVARIANT Inv` to the configuration. Both tla-rs
revisions give the same result; the exit status is that of `cf09881`.

| Formula | TLC | tla-rs |
| --- | --- | --- |
| `Prop == WF_(<<10, 20>>[x + 3])(FALSE)` | 0 | 255, sequence index 3 out of bounds |
| `Prop == WF_(<<10, 20>>[x + 3])(x > 5)` | 0 | 255, sequence index 3 out of bounds |
| `Prop == WF_(<<10, 20>>[x + 1])(FALSE)` | 0 | 255, sequence index 3 out of bounds |
| `Spec == ... /\ WF_(<<10, 20>>[x + 3])(FALSE)`, `Prop == <>(x = 2)` | 13, `Prop` violated | 255, sequence index 3 out of bounds |
| `Inv == ~ENABLED <<FALSE>>_(<<10, 20>>[x + 3])` | 0 | 75, sequence index 3 out of bounds |
| `Prop == WF_(<<10, 20>>[x + 3])(x < 2)` | 255, error in `v` | 255, sequence index 3 out of bounds |
| `Prop == SF_(<<10, 20>>[x + 3])(FALSE)` | 255, error in `v` | 255, sequence index 3 out of bounds |
| `Prop == []<><<FALSE>>_(<<10, 20>>[x + 3])` | 255, error in `v` | 255, sequence index 3 out of bounds |
| `Prop == WF_x(FALSE)` | 0 | 0 |

In the row with `x < 2`, `A` has a step, so both tools evaluate `v`. TLC evaluates `v` before
`A` for `SF_v(A)` and `[]<><<A>>_v`, so these rows agree too. TLC's exit 255 is
[`tlc-010`](../TLC/tlc-010.md). The fourth row is the one where tla-rs misses a violation that
TLC reports.

## Cause

Three places in tla-rs `cf09881` evaluate `v` in a state before `A`:
`FairnessTable::build` in `src/liveness.rs` collects the value of the subscript of each fairness
condition in every state of the graph; `step_truth` in `src/ltl_check.rs` does the same for each
`[A]_v` atom of a property, to which `<<A>>_v` and `WF_v(A)` are rewritten; and
`angle_action_enabled_in` in `src/eval/state.rs` evaluates `v` in the current state before it
walks the successors of `A`. A build of `cf09881` that evaluates `v` at these points only where
it is needed, and in the first two replaces a failing value with a placeholder, gives TLC's
result on the first six rows. On the `SF` and `[]<>` rows it then passes or reports a violation,
where TLC stops on `v`; a fix that follows TLC keeps `v` first there.

## Expected behavior

tla-rs should evaluate `v` of `ENABLED <<A>>_v` and `WF_v(A)` only on the successors of `A`, as
TLC does, and pass when `A` has no step.

## Impact

In corpus112-tla-rs, 8 entries where TLC passed fail in tla-rs on the subscript of a `WF`
condition whose action has no step: as the property in 6, such as `52da4ad7`,
`WF_(CHOOSE bound16 \in {{ (-var0), var1 }} \intersect { {1}, {2}, {3} }: FALSE)(FALSE)`,
`4462f4a6`, `WF_(CHOOSE b \in (<<{"1"}, {"2"}, {"3"}>> \o <<{"1"}, {"2"}, {"3"}>>)[step]: FALSE)(var1)`
with `var1` always `FALSE`, `6c0ce01e`, `7d8ce96d`, `e8dd0afb` and `ae29f2c3`; and in the
fairness of the specification in 2, `c1372f47` and `5c363086`. All 8 pass on the patched build of
§Cause. The same order makes tla-rs report an error for `[][TRUE]_(<<10, 20>>[x + 3])`, where TLC
passes; for `[][A]_v` it is the order of [`tla-rs-005`](tla-rs-005.md).
