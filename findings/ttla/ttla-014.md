---
state: closed
labels: [ttla]
---

# ttla checks `[][]P` only after the search, so an evaluation error in a later state hides its violation

## Summary

TLC checks `[]P` with a state predicate `P` as an invariant. A property that nests the box, such
as `[][]P` or `[]~<>~P`, goes to TLC's tableau, and TLC reports a violation as soon as the search
meets a state where `P` is false: with `P` false in the initial state or its successor, it
reports the counterexample after a few states. ttla also treats `[]P` as an invariant, but checks
`[][]P` only in its liveness phase. When the search meets an evaluation error first, in a state
beyond the violating one, ttla reports the error and exits 75 where TLC reports the violation
and exits 12. Without the error, both report the violation.

Observed with ttla 0.12.1 (voiys/tiger-tla `21b9ac6f0030e3a14edbbe885f3fce9e6a54294b`,
2026-12-14) in corpus109-ttla, run with `-workers 1 -deadlock`, as the x86-64 binary of the
campaign, and with ttla 0.12.2 (`a8d4568695e5cc1724dac46e5e6aa925f9d0c05e`, 2026-12-16), the
latest release, as its aarch64 Linux release binary. The reference is TLC `308bdb6`
(tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `79b72755`. No issue of
voiys/tiger-tla covers it on 2026-12-16.

Fixed in [ttla v0.13.0](https://github.com/voiys/tiger-tla/releases/tag/v0.13.0), by
[`087622ac`](https://github.com/voiys/tiger-tla/commit/087622ac45db3963a5070abc2738a40499ced9dc)
(refined in
[`5341e76a`](https://github.com/voiys/tiger-tla/commit/5341e76a9d803388bcf266d7004fe87f60927d92)),
and verified on [ttla v0.15.0](https://github.com/voiys/tiger-tla/releases/tag/v0.15.0) (`0af9205e`):
nested box properties such as `[][]P` and `[]~<>P` are checked during BFS, matching TLC `7c00e6c`.

## Reproduction

`BoxBox.tla`:

```tla
---- MODULE BoxBox ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' = <<1, 2>>[x + 1]
Spec == Init /\ [][Next]_x
Prop == [][](x < 1)
====
```

`BoxBox.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
ttla -workers 1 -deadlock -config BoxBox.cfg BoxBox.tla
```

ttla exits 75 on the state `x = 2`:

```text
Error: Attempted to apply tuple
<<1, 2>>
to integer 3 which is out of domain.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config BoxBox.cfg BoxBox` exits 12 with
"Temporal property Prop was violated." and the counterexample `x = 0`, `x = 1`.

### Variants

Each row replaces `Prop`, or `Next` where stated. ttla 0.12.1 and 0.12.2 give the same exit status
on every row.

| `Prop` | TLC | ttla |
| --- | --- | --- |
| `[][](x < 1)` | 12, "Temporal property Prop was violated." | 75 |
| `[]~<>(x >= 1)` | 12, "Temporal property Prop was violated." | 75 |
| `[][](LET y == 1 IN FALSE)` | 12, "Temporal property Prop was violated." | 75 |
| `[](x < 1)` | 12, "Invariant Prop is violated." | 12, "Invariant Prop is violated." |
| `[][](x < 1)`, `Next == x < 2 /\ x' = x + 1` | 12 | 12 |

## Expected behavior

ttla should report a violation of `[][]P` no later than TLC does, for example by reducing
`[][]P` to `[]P` and checking it as an invariant, or by checking the safety part of the tableau
during the search.

## Impact

In corpus109-ttla, 9 of the 401 aggregator deviations, all still with ttla 0.12.2: TLC reports
"Temporal property Prop was violated." and ttla an evaluation error, in the next-state action (7)
or in an invariant (2). Without the `PROPERTY` line both tools report that error on all 9. Their
properties are `[][]P` and `[][][]P`; in 7 of them `P` is `LET ... IN FALSE`, such as
`b8e7c66a`.
