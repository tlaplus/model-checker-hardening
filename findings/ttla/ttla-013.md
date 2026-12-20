---
state: closed
labels: [ttla]
---

# ttla evaluates `A` of a property `[][A]_v` only on steps that change `v`

## Summary

`[A]_v` abbreviates `A \/ v' = v`. TLC evaluates `A` first on every step of a property
`[][A]_v`, so an evaluation error in `A` stops it with "Evaluating action property Prop failed."
and exit 75, also on a step that leaves `v` unchanged. ttla evaluates `v' = v` first and does
not evaluate `A` on such steps, so it never reports the error. With a constant subscript, such as
`[][A]_FALSE`, ttla never evaluates `A`. [`irontla-012`](../irontla/irontla-012.md) and
[`tla-rs-005`](../tla-rs/tla-rs-005.md) are the IronTLA and tla-rs counterparts.

Observed with ttla 0.12.1 (voiys/tiger-tla `21b9ac6f0030e3a14edbbe885f3fce9e6a54294b`,
2026-12-14) in corpus109-ttla, run with `-workers 1 -deadlock`, as the x86-64 binary of the
campaign, and with ttla 0.12.2 (`a8d4568695e5cc1724dac46e5e6aa925f9d0c05e`, 2026-12-16), the
latest release, as its aarch64 Linux release binary. The reference is TLC `308bdb6`
(tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `79b72755`. No issue of
voiys/tiger-tla covers it on 2026-12-16.

Fixed in [ttla v0.13.0](https://github.com/voiys/tiger-tla/releases/tag/v0.13.0), by
[`087622ac`](https://github.com/voiys/tiger-tla/commit/087622ac45db3963a5070abc2738a40499ced9dc),
and verified on [ttla v0.15.0](https://github.com/voiys/tiger-tla/releases/tag/v0.15.0) (`0af9205e`):
`A` in `[][A]_v` is evaluated on stuttering steps where `v' = v`, matching TLC `7c00e6c`.

## Reproduction

`BoxAction.tla`:

```tla
---- MODULE BoxAction ----
EXTENDS Integers
VARIABLE x, y
Init == x = 0 /\ y = 0
Next == x < 2 /\ x' = x + 1 /\ y' = y
Spec == Init /\ [][Next]_<<x, y>>
A == <<>>[1] = 1
Prop == [][A]_FALSE
====
```

`BoxAction.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
ttla -workers 1 -deadlock -config BoxAction.cfg BoxAction.tla
```

ttla exits 0, "Model checking completed. No error has been found."
`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config BoxAction.cfg BoxAction` exits 75:

```text
Error: Evaluating action property Prop failed.
Attempted to access index 1 of tuple
<<>>
which is out of bounds.
```

### Variants

Each row replaces `Prop`. ttla 0.12.1 and 0.12.2 give the same exit status on every row.

| `Prop` | TLC | ttla |
| --- | --- | --- |
| `[][A]_FALSE` | 75 | 0 |
| `[][A]_TRUE` | 75 | 0 |
| `[][A]_<<>>` | 75 | 0 |
| `[][A]_y` | 75 | 0 |
| `[][A]_x` | 75 | 75, "Evaluating action property failed." |

## Expected behavior

ttla should evaluate `A` of `[][A]_v` on every step, as TLC does, or at least report its
evaluation errors.

## Impact

In corpus109-ttla, 13 of the 401 aggregator deviations, all still with ttla 0.12.2: TLC reports
"Evaluating action property Prop failed." and ttla passes. Removing the `PROPERTY` line makes
TLC pass on all of them. In 12 the subscript is `FALSE`, such as `1b3e9232`, whose property is
`[][(CASE FALSE -> var0)]_FALSE`; in `15d9dcf5` it is the variable `var0`.
