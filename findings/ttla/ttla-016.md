---
state: closed
labels: [ttla]
---

# ttla checks a property that TLC rejects as a tautology when the tautology needs evaluation or sits under a label

## Summary

TLC evaluates the constant subformulas of a property when it builds the tableau, and expands a
quantifier over a constant set, also under a label. A property that is then equivalent to
`TRUE` makes it stop with "Temporal formula is a tautology (its negation is unsatisfiable)." and
exit 77. ttla recognizes a literal `TRUE` disjunct, such as `<>[]FALSE \/ TRUE`, and an empty
quantification `\A q \in {} : P`, and exits 77 on them, as TLC does, since
[`ttla-008`](ttla-008.md) was fixed. It does not recognize a disjunct that is a constant
expression equal to `TRUE`, such as `<<TRUE>>[1]`, or an empty quantification under a label: it
checks such a property on the behaviors and passes.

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
tautology detection evaluates constant subformulas and looks through labels, returning exit 77
matching TLC `7c00e6c`.

## Reproduction

`Taut.tla`:

```tla
---- MODULE Taut ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == lbl :: (\A q \in {} : <>(x > 5))
====
```

`Taut.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
ttla -workers 1 -deadlock -config Taut.cfg Taut.tla
```

ttla exits 0, "Model checking completed. No error has been found."
`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config Taut.cfg Taut` exits 77 with
"Temporal formula is a tautology (its negation is unsatisfiable)."

### Variants

Each row replaces `Prop`. ttla 0.12.1 and 0.12.2 give the same exit status on every row.

| `Prop` | TLC | ttla |
| --- | --- | --- |
| `lbl :: (\A q \in {} : <>(x > 5))` | 77 | 0 |
| `\A q \in {} : <>(x > 5)` | 77 | 77 |
| `<>[](x > 5) \/ <<TRUE>>[1]` | 77 | 0 |
| `<>[]FALSE \/ <<TRUE>>[1]` | 77 | 0 |
| `<>[](x > 5) \/ TRUE` | 77 | 77 |

## Expected behavior

ttla should evaluate the constant subformulas of a property, and see through labels, before it
decides whether the property is a tautology, as TLC does.

## Impact

In corpus109-ttla, 2 of the 401 aggregator deviations, both still with ttla 0.12.2, where TLC
exits 77 and ttla passes: `a0f3c003`, whose property is `<>(<>(<>([]FALSE))) \/ <<TRUE,
FALSE>>[e]` with `e` a constant equal to 1, and `cac7712b`, whose property is `label9 :: (\A q10
\in {} : (P ~> FALSE) ~> FALSE)`.
