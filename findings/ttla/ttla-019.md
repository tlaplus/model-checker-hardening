---
state: closed
labels: [ttla]
---

# ttla evaluates `A` of `<<A>>_v` on steps that leave `v` unchanged

## Summary

`<<A>>_v` is `A /\ (v' # v)`. TLC evaluates `v' # v` first and does not evaluate `A` on a step
that leaves `v` unchanged. ttla evaluates `A` on such steps too. When `A` fails there, as
`CASE b -> FALSE` does where `b` is `FALSE`, ttla stops with the evaluation error, exit 75, where
TLC passes or reports a violation.

This is the defect of [`everystate-003`](../everystate/everystate-003.md), and of
[`tlx-019`](../tlx/tlx-019.md).

Observed with ttla 0.14.0 (voiys/tiger-tla `9185c1454ba6e29b47790460faca85bc01e139a1`, 2026-12-17,
the latest release; `main` adds only documentation and packaging), as its aarch64 Linux release
binary. The reference is TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`,
tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`b5e72e3a`. No voiys/tiger-tla issue covers it on 2026-12-18.

Fixed in [ttla v0.15.0](https://github.com/voiys/tiger-tla/releases/tag/v0.15.0) (`0af9205e`), by
[`8ab1d10b`](https://github.com/voiys/tiger-tla/commit/8ab1d10bf67bd318d47cdd089461cd03f2c00f8c):
`<<A>>_v` checks `v' # v` before evaluating `A`, so stuttering steps do not evaluate `A`. The
reproduction and rows 1–3 and 5 match TLC `7c00e6c`. On row 4, both report the same `CASE` error
when `b` changes, with the exit status difference described below. FuzzTLA `dc9eaed8d`;
Apalache 0.63.0 (`67b8ec69`) was not run.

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
ttla -workers 1 -deadlock -config AngleStutter.cfg AngleStutter.tla
```

ttla exits 75:

```text
Error: Evaluating a temporal property failed while checking liveness:
Attempted to evaluate a CASE expression in which none of the conditions were true.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config AngleStutter.cfg AngleStutter` exits
0:

```text
Model checking completed. No error has been found.
```

### Variants

Each row replaces `Next` and `Prop`; the reproduction is the first.

| `Next`, `Prop` | TLC | ttla |
| --- | --- | --- |
| `b' = FALSE`, `<>~<>(<<CASE b -> FALSE>>_b)` | 0 | 75 |
| `b' = FALSE`, `<>~<>(<<CASE b -> FALSE>>_<<b>>)` | 0 | 75 |
| `b' = FALSE`, `[]<>(<<CASE b -> FALSE>>_b)` | 13 | 75 |
| `b' = ~b`, `<>~<>(<<CASE b -> FALSE>>_b)` | 255 | 75 |
| `b' = FALSE`, `[]<>(<<b' # b /\ CASE b -> FALSE>>_b)` | 13 | 13 |

In the fourth row every step changes `b`, so TLC evaluates `A` as well; its exit 255 is
[`tlc-010`](../TLC/tlc-010.md), and ttla's 75 the status of an evaluation error.

## Expected behavior

ttla should evaluate `A` of `<<A>>_v` only on steps that change `v`, as TLC does.

## Impact

Found by running the reproductions of the other generic checkers' findings on ttla ([cross-check
report](../../docs/reports/cross-check-generic-checkers.md)).
