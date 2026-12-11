---
state: open
labels: [tla-rs]
---

# tla-rs stops on `EXCEPT` at an argument outside the function's domain

## Summary

`[f EXCEPT ![a] = e]` with `a` outside `DOMAIN f` equals `f`: by its definition,
`[x \in DOMAIN f |-> IF x = a THEN e ELSE f[x]]`, it has the domain of `f` and never applies
`f` to `a`. TLC evaluates it so, with the warning "The EXCEPT was applied to non-existing fields
of the value". tla-rs stops with an evaluation error and exits 1: "sequence index 3 out of bounds"
for a sequence, "key 7 not in function domain" for a function, and "field 'b' not found" for a
record or a function over strings.

Observed with tla-rs `3d9db21` (fabracht/tla-rs `3d9db21cd3fb171e175f7ca89f7e4cacd15c782b`,
2026-12-10, version 0.24.13) in corpus104-tls-rs. It reproduces on `8713e0b` (fabracht/tla-rs
`8713e0bb4c279739202bd38192a4367ed904118c`, 2026-12-10, the head of `main`); both were built with
cargo 1.99.1 by `make tla-rs-build` on aarch64 Linux. The reference is TLC `308bdb6`
(tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `84debf75`. No issue of
fabracht/tla-rs covers it on 2026-12-11.

## Reproduction

`ExceptOutside.tla`:

```tla
---- MODULE ExceptOutside ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == [<<10, 20>> EXCEPT ![x + 3] = 30] = <<10, 20>>
====
```

`ExceptOutside.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
tla --allow-deadlock --config ExceptOutside.cfg ExceptOutside.tla
```

tla-rs exits 1:

```text
error: sequence index 3 out of bounds (sequence has 2 elements)
   |
   = note: error occurred while evaluating invariant

State when error occurred:
State 0
  x = 0
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config ExceptOutside.cfg ExceptOutside`
warns that the EXCEPT was applied to a non-existing field, reports "Model checking completed. No
error has been found." with 3 distinct states, and exits 0.

### Variants

Each row replaces `Inv`. Both tla-rs revisions give the same result.

| `Inv` | TLC | tla-rs |
| --- | --- | --- |
| `[<<10, 20>> EXCEPT ![x + 3] = 30] = <<10, 20>>` | 0 | 1, sequence index 3 out of bounds |
| `[<<10, 20>> EXCEPT ![3] = @ + 1] = <<10, 20>>` | 0 | 1, sequence index 3 out of bounds |
| `[[n \in {0, 1} \|-> n] EXCEPT ![7] = 3] = [n \in {0, 1} \|-> n]` | 0 | 1, key 7 not in function domain |
| `[[a \|-> 1] EXCEPT !.b = 2] = [a \|-> 1]` | 0 | 1, field 'b' not found |
| `[[s \in {"a"} \|-> 1] EXCEPT !["b"] = 2] = [s \in {"a"} \|-> 1]` | 0 | 1, field 'b' not found |
| `[<<10, 20>> EXCEPT ![2] = 30] = <<10, 30>>` | 0 | 0 |

The cause is `Expr::Except` in `src/eval/core.rs`, which reads the old value with
`get_nested(&result, &key_vals)?` to bind `@` and returns its error. A build of `8713e0b` that
skips the update when `get_nested` fails passes every row.

## Expected behavior

tla-rs should leave the function unchanged when an `EXCEPT` path leaves its domain, as TLC
does, perhaps with TLC's warning.

## Impact

In corpus104-tls-rs, 113 of the 10,159 entries where TLC passed and tla-rs failed stop on such an
`EXCEPT`, such as `013285a5`, whose invariant is
`Head(Head([[t \in {TRUE, FALSE} |-> <<<<TRUE>>, <<FALSE>>>>][var1] EXCEPT ![var0] = <<TRUE, FALSE>>]))`
with `var0 = 4`, and `0daa2b07`, which updates a function over strings at `"default_OF_MODEL"`.
The aggregator compares only whether tla-rs exits 0, so the class also hides where TLC finds a
counterexample: 10 of 1,000 sampled entries where TLC found one stop on an `EXCEPT` in tla-rs
before reaching the violation, such as `07fd2891`. Specifications that update a sequence or a
record at a computed index are common; on them tla-rs reports an error where TLC checks the
specification.
