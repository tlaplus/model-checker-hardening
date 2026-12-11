---
state: open
labels: [tla-rs]
---

# tla-rs evaluates `A` of a property `[][A]_v` only on steps that change `v`

## Summary

TLC checks a property `[][A]_v`, which is `[](A \/ v' = v)`, by evaluating `A` on every step,
before `v' = v`. An evaluation error in `A` stops TLC with "Evaluating action property Prop
failed." and exit 75, also on steps that leave `v` unchanged. tla-rs evaluates `A` only on steps
that change `v`, as its `CLI_GUIDE.md` describes, so an error in `A` on any other step goes
unreported: tla-rs passes. With a constant subscript, such as `FALSE`, tla-rs never evaluates `A`.

Observed with tla-rs `3d9db21` (fabracht/tla-rs `3d9db21cd3fb171e175f7ca89f7e4cacd15c782b`,
2026-12-10, version 0.24.13) in corpus104-tls-rs. It reproduces on `8713e0b` (fabracht/tla-rs
`8713e0bb4c279739202bd38192a4367ed904118c`, 2026-12-10, the head of `main`); both were built with
cargo 1.99.1 by `make tla-rs-build` on aarch64 Linux. The reference is TLC `308bdb6`
(tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `84debf75`. No issue of
fabracht/tla-rs covers it on 2026-12-11.

## Reproduction

`StepProperty.tla`:

```tla
---- MODULE StepProperty ----
EXTENDS Integers
VARIABLES x, y
Init == x = 0 /\ y = 0
Next == x < 2 /\ x' = x + 1 /\ UNCHANGED y
Spec == Init /\ [][Next]_<<x, y>>
Prop == [][<<1, 2>>[x + 3] = 1]_y
====
```

`StepProperty.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
tla --allow-deadlock --config StepProperty.cfg StepProperty.tla
```

tla-rs reports "Model checking complete. No errors found." with 3 reachable states, and exits 0.

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config StepProperty.cfg StepProperty`
exits 75:

```text
Error: Evaluating action property Prop failed.
Attempted to access index 3 of tuple
<<1, 2>>
which is out of bounds.
Error: The behavior up to this point is:
State 1: <Initial predicate>
/\ x = 0
/\ y = 0

State 2: <Next line 5, col 9 to line 5, col 42 of module StepProperty>
/\ x = 1
/\ y = 0
```

### Variants

Each row replaces `Prop`. Both tla-rs revisions give the same result.

| `Prop` | TLC | tla-rs |
| --- | --- | --- |
| `[][<<1, 2>>[x + 3] = 1]_y` | 75 | 0 |
| `[][<<1, 2>>[x + 3] = 1]_FALSE` | 75 | 0 |
| `[][<<1, 2>>[x + 3] = 1]_x` | 75 | 1, sequence index 3 out of bounds |
| `[][<<1, 2>>[x + 3] = 1]_<<x, y>>` | 75 | 1, sequence index 3 out of bounds |
| `[][x' = 7]_x` | 13, `Prop` violated | 1, `Prop` violated |
| `[][x' = 7]_y` | 0 | 0 |

The rows where `A` evaluates without error agree; only the order of evaluation differs.

## Expected behavior

tla-rs should evaluate `A` before `v' = v` on every step, as TLC does, and report an error in
`A` even when the step leaves `v` unchanged.

## Impact

In corpus104-tls-rs, 5 entries failed in TLC with "Evaluating action property Prop failed" and
passed in tla-rs: four with the subscript `FALSE`, such as `0bd74ba4`,
`[][(... [<<"default_OF_MODEL", FALSE>>] % 1 < step)]_FALSE`, and `37b3ed40` with a variable
that the failing step leaves unchanged, `[][((CASE FALSE -> step) ^ 1 < step)]_var0`. everystate had the opposite defect,
[`everystate-003`](../everystate/everystate-003.md): it evaluated `A` of `<<A>>_v` on steps that
leave `v` unchanged.
