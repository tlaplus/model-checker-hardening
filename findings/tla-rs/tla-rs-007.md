---
state: closed
labels: [tla-rs]
---

# tla-rs evaluates the fairness of the specification when the property has no liveness part

## Summary

TLC evaluates the fairness conditions `WF_v(A)` and `SF_v(A)` of the specification only to check
a liveness property, such as `<>P`. When every `PROPERTY` is a safety property, such as `P`,
`[]P` or `[][A]_v`, TLC checks it without its tableau and never evaluates the fairness. tla-rs
evaluates the fairness of the specification whenever the configuration names a `PROPERTY`, and
stops with exit 1 when `A` or `v` fails to evaluate, where TLC passes.

Observed with tla-rs `3d9db21` (fabracht/tla-rs `3d9db21cd3fb171e175f7ca89f7e4cacd15c782b`,
2026-12-10, version 0.24.13) in corpus104-tls-rs. It reproduces on `8713e0b` (fabracht/tla-rs
`8713e0bb4c279739202bd38192a4367ed904118c`, 2026-12-10, the head of `main`); both were built with
cargo 1.99.1 by `make tla-rs-build` on aarch64 Linux. The reference is TLC `308bdb6`
(tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `84debf75`. No issue of
fabracht/tla-rs covers it on 2026-12-11.

## Reproduction

`Fair.tla`:

```tla
---- MODULE Fair ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x /\ WF_x(<<TRUE, FALSE>>[x] /\ x' = x + 1)
Prop == x >= 0
====
```

`Fair.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
tla --allow-deadlock --config Fair.cfg Fair.tla
```

tla-rs exits 1:

```text
error: sequence index 0 out of bounds (sequence has 2 elements)
   |
   = note: error occurred while checking the fairness constraints for liveness
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config Fair.cfg Fair` reports "Model
checking completed. No error has been found." with 3 distinct states, and exits 0.

### Variants

Each row replaces `Prop`. Both tla-rs revisions give the same result.

| `Prop` | TLC | tla-rs |
| --- | --- | --- |
| `x >= 0` | 0 | 1, sequence index 0 out of bounds |
| `[](x >= 0)` | 0 | 1, sequence index 0 out of bounds |
| `TRUE` | 0 | 1, sequence index 0 out of bounds |
| `[][x' >= x]_x` | 0 | 1, sequence index 0 out of bounds |
| `<>(x = 2)` | 255, error in the fairness | 1, sequence index 0 out of bounds |

TLC's exit 255 in the last row is [`tlc-010`](../TLC/tlc-010.md).

## Expected behavior

tla-rs should evaluate the fairness of the specification only for a property with a liveness
part, as TLC does.

## Impact

In corpus104-tls-rs, 5 entries where TLC passed fail in tla-rs on the fairness of the
specification, with the property `TRUE`, `var0` or `[]var0`: `58071682`,
`WF_var0((CHOOSE bound3 \in { TRUE, FALSE }: var0))`, `7580e5d6`, `SF_var0(<<TRUE, FALSE>>[step])`,
`09623dba`, `60e9effd` and `84218692`.

## Resolution

tla-rs fixed this in
[`df34628a`](https://github.com/fabracht/tla-rs/commit/df34628abaf6cb327d78827a96a5c1de5eadb579),
"read every temporal conjunct of a specification as TLA+ does". Its parent `70d2082` fails the
reproduction and rows 2 to 4. `checkers/tla-rs` pins `527d764` (fabracht/tla-rs
`527d764478527f3fd1d6e083331b664e86a2f49a`).

Rechecked on 2026-12-23 with `527d764`, built by `make tla-rs-build` on aarch64 Linux, against TLC
`7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16): the
reproduction and every variant row give TLC's exit status. So do `SF_v(A)`, a state-level conjunct
beside `[]P`, and `[][A]_v` as the property. FuzzTLA `53997db1`.
