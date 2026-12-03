---
state: open
labels: [everystate]
---

# everystate exits 255 on evaluation errors for which TLC exits 75

## Summary

everystate documents TLC's exit statuses. For an evaluation error in the initial predicate or
the next-state relation, such as a function applied outside its domain, a `CHOOSE` without a
witness or a `CASE` without a matching arm, TLC prints the error and exits 75. everystate
prints TLC's older "TLC threw an unexpected exception ... java.lang.RuntimeException" for
the same error and exits 255, the status of an internal error. In an invariant, everystate
exits 76 and TLC 75.

Where TLC itself exits 255, as for `Head(<<>>)` in the next-state relation
([`tlc-002`](../TLC/tlc-002.md)) or an error while it checks a temporal property
([`tlc-010`](../TLC/tlc-010.md)), the two tools agree.

Observed with everystate `v0.4.6` (mattzcarey/everystate
`d29a5f40b0c0f05a664d0fda877342ef8fb05564`, 2026-12-01), built with cargo 1.99.1 by
`make everystate-build` on aarch64 Linux; corpus96-everystate ran an x86-64 build of the same
revision. It reproduces on mattzcarey/everystate `d3cbb45b5521b27b9863282bbaeccc28c47c57b3`
(the head of `main` on 2026-12-03). The reference is TLC `faafd17` (tlaplus/tlaplus
`faafd1753ce53f89ea378419a697cfd2c905f3b7`, tla2tools 2026-12-01) on OpenJDK 25.0.5.1.
Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `26cae06e`.

## Reproduction

`InitError.tla`:

```tla
---- MODULE InitError ----
VARIABLE x
Init == x = [a \in {1} |-> 0][2]
Next == UNCHANGED x
====
```

`InitError.cfg`:

```text
INIT Init
NEXT Next
```

```sh
everystate -workers 1 -deadlock -config InitError.cfg InitError.tla
```

everystate exits 255:

```text
Computing initial states...
Error: TLC threw an unexpected exception.
This was probably caused by an error in the spec or model.
See the User Output or TLC Console for clues to what happened.
The exception was a java.lang.RuntimeException
: In applying the function
<<0>>,
the first argument is:
2
which is not in its domain.

0 states generated, 0 distinct states found, 0 states left on queue.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config InitError.cfg InitError` exits
75:

```text
Computing initial states...
Error: In applying the function
<<0>>,
the first argument is:
2
which is not in its domain.

Error: The error occurred when TLC was evaluating the nested
expressions at the following positions:
0. Line 3, column 9 to line 3, column 32 in InitError
1. Line 3, column 13 to line 3, column 32 in InitError
```

### Variants

The module extends `Integers` and `Sequences`. Each row replaces `Init`, `Next` or adds
`INVARIANT Inv`. everystate `d3cbb45` gives the same exit statuses as `v0.4.6`.

| `Init` | `Next` | `Inv` | TLC | everystate |
| --- | --- | --- | ---: | ---: |
| `x = [a \in {1} \|-> 0][2]` | `UNCHANGED x` | | 75 | 255 |
| `x = CHOOSE a \in {1} : FALSE` | `UNCHANGED x` | | 75 | 255 |
| `x = CASE FALSE -> 1` | `UNCHANGED x` | | 75 | 255 |
| `x = Head(<<>>)` | `UNCHANGED x` | | 75 | 255 |
| `x = 0` | `x' = [a \in {1} \|-> 0][2]` | | 75 | 255 |
| `x = 0` | `x' = CHOOSE a \in {1} : FALSE` | | 75 | 255 |
| `x = 0` | `x' = Head(<<>>)` | | 255 | 255 |
| `x = 0` | `UNCHANGED x` | `[a \in {1} \|-> 0][2] = 0` | 75 | 76 |

## Expected behavior

everystate should exit 75 where TLC does, and print TLC's error rather than the message of an
unexpected exception.

## Impact

FuzzTLA reads a TLC-compatible checker's exit status as TLC's
([ADR 0033](../../docs/decisions/0033-generic-checker.md) §2), and classifies 255 as a crash.
In a 1,000-entry pbt trial of TLC against everystate, 446 entries were crashes of everystate
where TLC reported an evaluation failure, 434 of them in the initial predicate. corpus96-everystate
therefore ran everystate with `errors = "nonzero"` (§7), which compares only whether a
checker passes.
