---
state: open
labels: [tla-rs]
---

# tla-rs evaluates `Q` of `FALSE ~> Q`, which TLC never evaluates

## Summary

TLC translates `FALSE ~> Q`, `[](FALSE => <>Q)`, into a formula without `Q`, and so never
evaluates `Q`: the property holds and TLC passes, even when `Q` fails to evaluate. tla-rs
evaluates `Q` while it checks the property and stops with an evaluation error, exit 1. When the
left side is not a constant `FALSE`, as in `(x = 5) ~> Q`, both tools evaluate `Q` and fail.
The same holds for the branch that a constant condition drops from `IF c THEN A ELSE B` over
temporal formulas: TLC never evaluates it, and tla-rs does.

Observed with tla-rs `3d9db21` (fabracht/tla-rs `3d9db21cd3fb171e175f7ca89f7e4cacd15c782b`,
2026-12-10, version 0.24.13) in corpus104-tls-rs. It reproduces on `8713e0b` (fabracht/tla-rs
`8713e0bb4c279739202bd38192a4367ed904118c`, 2026-12-10, the head of `main`); both were built with
cargo 1.99.1 by `make tla-rs-build` on aarch64 Linux. The reference is TLC `308bdb6`
(tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `84debf75`. No issue of
fabracht/tla-rs covers it on 2026-12-11. Both forms reproduce on tla-rs `74717cf`
(`74717cf6fdcd69e668714b6643a955a58cc54eac`) and `cf09881`
(`cf09881e79ba2df871f4263b78f3b4c713acb858`, the head of `main` on 2026-12-17), which exits 255,
against TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`); FuzzTLA
`67286969`.

## Reproduction

`FalseLeadsTo.tla`:

```tla
---- MODULE FalseLeadsTo ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == FALSE ~> (<<TRUE>>[x] = TRUE)
====
```

`FalseLeadsTo.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
tla --allow-deadlock --config FalseLeadsTo.cfg FalseLeadsTo.tla
```

tla-rs exits 1:

```text
error: sequence index 0 out of bounds (sequence has 1 elements)
   |
   = note: error occurred while checking liveness property Prop
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config FalseLeadsTo.cfg FalseLeadsTo`
reports "Model checking completed. No error has been found." with 3 distinct states, and exits 0.

### Variants

Each row replaces `Prop`. All four tla-rs revisions give the same result.

| `Prop` | TLC | tla-rs |
| --- | --- | --- |
| `FALSE ~> (<<TRUE>>[x] = TRUE)` | 0 | 1, sequence index 0 out of bounds |
| `[](FALSE => <>(<<TRUE>>[x] = TRUE))` | 0 | 1, sequence index 0 out of bounds |
| `FALSE ~> (x = 7)` | 0 | 0 |
| `(x = 5) ~> (<<TRUE>>[x] = TRUE)` | 255, error in `Q` | 1, sequence index 0 out of bounds |
| `(x = 2) ~> (<<TRUE>>[x] = TRUE)` | 255, error in `Q` | 1, sequence index 0 out of bounds |
| `IF FALSE THEN <>(<<TRUE>>[x] = TRUE) ELSE <>(x = 2)` | 13, `Prop` violated | 1, sequence index 0 out of bounds |
| `(IF FALSE THEN (<<TRUE>>[x] = TRUE) ~> FALSE ELSE FALSE) ~> FALSE` | 0 | 1, sequence index 0 out of bounds |
| `IF x = 0 THEN <>(x = 2) ELSE <>(<<TRUE>>[x] = TRUE)` | 255, error in the `ELSE` branch | 1, sequence index 0 out of bounds |

TLC's exit 255 in rows 4 and 5 is [`tlc-010`](../TLC/tlc-010.md); in the last row TLC reports
the error on the initial state and exits 255. tla-rs translates
`IF c THEN A ELSE B` into `(c /\ A) \/ (~c /\ B)` (`src/ltl.rs`) and evaluates every state
predicate of the result in every state, so a constant `c` does not drop a branch.

### Rows at `527d764`

Checked on 2026-12-23 with `527d764` (fabracht/tla-rs `527d764478527f3fd1d6e083331b664e86a2f49a`),
built by `make tla-rs-build` on aarch64 Linux, against TLC `7c00e6c`; FuzzTLA `53997db1`. `527d764`
still differs on the rows above. It also evaluates `Q` when TLC reduces a quantifier or an `IF` to
`FALSE` ([`everystate-019`](../everystate/everystate-019.md) is the same defect):

| Definitions | TLC | tla-rs |
| --- | --- | --- |
| `Prop == (\E q \in {} : x = q) ~> (Head(<<>>) = x)` | 0 | 255 |
| `Prop == (IF 1 = 2 THEN x = 1 ELSE FALSE) ~> (Head(<<>>) = x)` | 0 | 255 |
| `Prop == (\E q \in {1} : FALSE) ~> (Head(<<>>) = x)` | 0 | 255 |

The rows are the regression tests `tla-rs-006-v9` to `tla-rs-006-v11`. They use `EXTENDS Integers,
Sequences, FiniteSets`, and `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` and `Spec == Init /\
[][Next]_x` where a row does not define them.

## Expected behavior

tla-rs should not evaluate `Q` of `FALSE ~> Q`, nor the branch of `IF` that a constant
condition drops, as TLC does not.

## Impact

In corpus104-tls-rs, 3 entries where TLC passed fail in tla-rs on the consequent of a
`FALSE ~>` property: `76b4aee9`, `FALSE ~> (Head(<<<<TRUE>>, <<FALSE>>>>[step]) => var0)`,
`a4756506` and `664778c7`. tlx had the same defect, [`tlx-006`](../tlx/tlx-006.md).

In corpus112-tla-rs, 19 entries where TLC passed fail in tla-rs the same way: 17 with a constant
`FALSE` left of `~>`, such as `65578261`, `FALSE ~> (IF CASE FALSE -> FALSE THEN 1 ELSE step) < 1`,
1 where the left side is a definition `Op1 == FALSE`, `fa9fa19c`, and 1 with a constant `IF`,
`4e51c8dc`,
`[]((IF FALSE THEN Head(<<<<TRUE>>, <<FALSE>>>>[step]) ~> FALSE ELSE FALSE) ~> FALSE)`.
