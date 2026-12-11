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

Observed with tla-rs `3d9db21` (fabracht/tla-rs `3d9db21cd3fb171e175f7ca89f7e4cacd15c782b`,
2026-12-10, version 0.24.13) in corpus104-tls-rs. It reproduces on `8713e0b` (fabracht/tla-rs
`8713e0bb4c279739202bd38192a4367ed904118c`, 2026-12-10, the head of `main`); both were built with
cargo 1.99.1 by `make tla-rs-build` on aarch64 Linux. The reference is TLC `308bdb6`
(tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `84debf75`. No issue of
fabracht/tla-rs covers it on 2026-12-11.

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

Each row replaces `Prop`. Both tla-rs revisions give the same result.

| `Prop` | TLC | tla-rs |
| --- | --- | --- |
| `FALSE ~> (<<TRUE>>[x] = TRUE)` | 0 | 1, sequence index 0 out of bounds |
| `[](FALSE => <>(<<TRUE>>[x] = TRUE))` | 0 | 1, sequence index 0 out of bounds |
| `FALSE ~> (x = 7)` | 0 | 0 |
| `(x = 5) ~> (<<TRUE>>[x] = TRUE)` | 255, error in `Q` | 1, sequence index 0 out of bounds |
| `(x = 2) ~> (<<TRUE>>[x] = TRUE)` | 255, error in `Q` | 1, sequence index 0 out of bounds |

TLC's exit 255 in the last two rows is [`tlc-010`](../TLC/tlc-010.md).

## Expected behavior

tla-rs should not evaluate `Q` of `FALSE ~> Q`, as TLC does not, and pass.

## Impact

In corpus104-tls-rs, 3 entries where TLC passed fail in tla-rs on the consequent of a
`FALSE ~>` property: `76b4aee9`, `FALSE ~> (Head(<<<<TRUE>>, <<FALSE>>>>[step]) => var0)`,
`a4756506` and `664778c7`. tlx had the same defect, [`tlx-006`](../tlx/tlx-006.md).
