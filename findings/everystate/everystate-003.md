---
state: closed
labels: [everystate]
---

# everystate evaluates `A` of `<<A>>_v` on steps that leave `v` unchanged

## Summary

On a step that leaves `v` unchanged, `<<A>>_v` is false, and TLC does not evaluate `A`.
everystate evaluates `A` first and reports its evaluation error. On `<>~<>(<<A>>_b)` with an
`A` that is undefined only in a state that stutters, TLC reports that the property holds and
everystate exits 255. On `[]<>(<<A>>_b)`, TLC reports the liveness violation, exit 13, and
everystate the error, exit 255, which hides the counterexample. The subscript may be a
variable, a tuple of variables or a constant such as `FALSE`.

`[A]_v` behaves differently: both tools evaluate `A` on a step that leaves `v` unchanged and
report the error.

Observed with everystate `v0.4.6` (mattzcarey/everystate
`d29a5f40b0c0f05a664d0fda877342ef8fb05564`, 2026-12-01), built with cargo 1.99.1 by
`make everystate-build` on aarch64 Linux; corpus96-everystate ran an x86-64 build of the same
revision. It reproduces on mattzcarey/everystate `d3cbb45b5521b27b9863282bbaeccc28c47c57b3`
(the head of `main` on 2026-12-03). The reference is TLC `faafd17` (tlaplus/tlaplus
`faafd1753ce53f89ea378419a697cfd2c905f3b7`, tla2tools 2026-12-01) on OpenJDK 25.0.5.1.
Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `26cae06e`.

Fixed in everystate by `0b530b44`, released in `v0.4.7`, which gives TLC's exit status on the
reproduction and every variant row.

## Reproduction

`AngleStutter.tla`:

```tla
---- MODULE AngleStutter ----
VARIABLE b
Init == b \in {TRUE, FALSE}
Next == b' = FALSE
Spec == Init /\ [][Next]_b
Prop == <>~<>(<<CASE b -> FALSE>>_b)
====
```

`AngleStutter.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
everystate -workers 1 -deadlock -config AngleStutter.cfg AngleStutter.tla
```

In the state `b = FALSE`, the only step leaves `b` unchanged, and `CASE b -> FALSE` has no
matching arm. everystate exits 255:

```text
Checking temporal properties for the complete state space with 2 total distinct states at (2026-12-03 09:37:38)
Error: TLC threw an unexpected exception.
This was probably caused by an error in the spec or model.
See the User Output or TLC Console for clues to what happened.
The exception was a java.lang.RuntimeException
: Attempted to evaluate a CASE expression in which none of the conditions were true.
(evaluating the expression at line 6, col 17 to line 6, col 31 of module AngleStutter)
4 states generated, 2 distinct states found, 0 states left on queue.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config AngleStutter.cfg AngleStutter`
exits 0 with `Model checking completed. No error has been found.`

### Variants

Each row replaces `Next` or `Prop` in the module above. "Error" is the `CASE` error above;
everystate `d3cbb45` gives the same exit statuses as `v0.4.6`.

| `Next` | `Prop` | TLC | everystate |
| --- | --- | --- | --- |
| `b' = FALSE` | `<>~<>(<<CASE b -> FALSE>>_b)` | no error | error, exit 255 |
| `b' = FALSE` | `<>~<>(<<CASE b -> FALSE>>_<<b>>)` | no error | error, exit 255 |
| `b' = FALSE` | `<>~<>(<<CASE b -> FALSE>>_FALSE)` | no error | error, exit 255 |
| `b' = FALSE` | `[]<>(<<CASE b -> FALSE>>_b)` | violation, exit 13 | error, exit 255 |
| `b' = ~b` | `<>~<>(<<CASE b -> FALSE>>_b)` | error, exit 255 | error, exit 255 |
| `b' = FALSE` | `<>[][CASE b -> FALSE]_b` | error, exit 255 | error, exit 255 |

In the `b' = ~b` row the step from `b = FALSE` changes `b`, so TLC evaluates `A` as well.

## Expected behavior

everystate should evaluate `<<A>>_v` as TLC does, deciding `v' # v` before `A`, so that a
step leaving `v` unchanged does not evaluate `A`.

## Impact

In corpus96-everystate, a 500,000-entry pbt campaign, TLC passed three entries on which
everystate reported this error: `8b7b2f58` (`<>~<>(<<CASE var0 -> FALSE>>_var0)`),
`d8b069bb` (`<>~<>(<<CASE FALSE -> var0>>_FALSE)`) and `c81b3b6e`, a large `~[]<>(<<A>>_v)`
whose subscript is a constant variant.

## Resolution

everystate fixed this in `0b530b44` (mattzcarey/everystate
`0b530b4410ab0d5b9f587bea13504638f873618f`, "<<A>>_v in a temporal formula: the subscript
first, as TLC", #158, 2026-12-09). Its parent `17c87100` still exits 255 on the first four
rows, and `0b530b44` gives TLC's exit status on them. Both were built with `cargo build
--release --locked --bin everystate` on aarch64 Linux.

Rechecked on 2026-12-09 with everystate `v0.4.7` (mattzcarey/everystate
`bebe03c3ca59a197176f4d373771cf75bcd0307e`, the head of `main`), which `main` pins, against TLC
`ee917f6` (tlaplus/tlaplus `ee917f66ce5cd75fe18845f5fdd9aa0dbdf41e9c`, tla2tools 2026-12-06),
with `-workers 1 -deadlock` as the preset runs it: the reproduction and every variant row give
TLC's exit status; on the `[]<>` row, everystate reports the liveness violation with exit 13, as
TLC does. corpus96-everystate was not rerun. FuzzTLA `fe7dfc63`.
