---
state: closed
labels: [manyan]
---

# Manyan exits 75 or 255 where TLC exits the other after an error in `Next` with a fairness condition as the property

## Summary

After an evaluation error in `Next`, TLC checks liveness on the failing state, and exits 255 instead
of 75 if that check raises an error it handles ([`tlc-029`](../TLC/tlc-029.md)). Manyan imitates
this for some properties, such as `[]<>(1 \div x = 1)`, but not for fairness conditions, and it
deviates in both directions:
- `SF_v(A)` whose subscript `v` fails on a tuple index: Manyan exits 255. TLC exits 75, since it
  does not handle a tuple-index error in the liveness check, and still replays the step.
- `WF_v(A)` that fails, as `WF_x(1)`: Manyan exits 75, TLC 255.

The first error printed is the same. In corpus116-irontla, `2adec9c8`, `7ef37921` and `b209897c`
have the first form. `69da9aad`, a conjunction of `WF` and `SF` with exit 75 in TLC and 255 in
Manyan, is probably a fourth; it was not fully reduced.

Observed with Manyan `v0.30.1` (soasme/manyan `2b31769dbc86ae6edd67c404c53195c6cbb8441a`), the
version that corpus116-irontla runs as an x86-64 build, and rerun on aarch64 builds.
It reproduces on `v0.31.0` (`0d4916a`) and on `8f16d2d` (0.33.0, the head of `main` on
2026-12-21). The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `2fed2430`.

Fixed in [Manyan v0.35.0](https://github.com/soasme/manyan/releases/tag/v0.35.0), by
[`e9bec0aa`](https://github.com/soasme/manyan/commit/e9bec0aa20862474493feb5becca912f2910d8cc) (soasme/manyan#673): an error in `Next` and in a temporal property gives TLC's exit status.
Rechecked on 2026-12-24 with Manyan [v0.35.0](https://github.com/soasme/manyan/releases/tag/v0.35.0)
(`64f3b834`, the linux x86_64 release): every row of the regression tests of this finding gives
TLC's exit status.

## Reproduction

`FairnessSubscript.tla`:

```tla
---- MODULE FairnessSubscript ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' = <<1, 2>>[x]
Spec == Init /\ [][Next]_x
Prop == SF_(<<1, 2>>[x])(x' > 5)
====
```

`FairnessSubscript.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config FairnessSubscript.cfg FairnessSubscript` exits 75:

```text
Error: TLC threw an unexpected exception.
This was probably caused by an error in the spec or model.
See the User Output or TLC Console for clues to what happened.
The exception was a java.lang.RuntimeException
: Attempted to access index 0 of tuple
<<1, 2>>
which is out of bounds.
Error: The behavior up to this point is:
State 1: <Initial predicate>
x = 0

Error: TLC was unable to fingerprint.

Fingerprint Stack Trace:
0. Line 5, column 9 to line 5, column 24 in FairnessSubscript
1. Line 5, column 14 to line 5, column 24 in FairnessSubscript
2. Line 5, column 14 to line 5, column 21 in FairnessSubscript


Reason:
Attempted to access index 0 of tuple
<<1, 2>>
which is out of bounds.
1 states generated, 1 distinct states found, 0 states left on queue.
The depth of the complete state graph search is 1.
```

`manyan -workers 1 -deadlock -config FairnessSubscript.cfg FairnessSubscript.tla` exits 255, with the same output.

### Variants

| `Prop` | TLC | Manyan |
| --- | ---: | ---: |
| `SF_(<<1, 2>>[x])(x' > 5)` | 75 | 255 |
| `SF_(<<1, 2>>[x])((x \in {})')` | 75 | 255 |
| `SF_<<<<1, 2>>[x], x>>(x' > 5)` | 75 | 255 |
| `SF_(<<1, 2>>[x])(TRUE)` | 75 | 75 |
| `WF_(<<1, 2>>[x])(x' > 5)` | 255 | 75 |
| `WF_x(1)` | 255 | 75 |

The rows are the regression tests `manyan-037-*`; the Manyan column is `v0.31.0`,
`v0.30.1` and `8f16d2d` give the same.

## Expected behavior

Manyan gives TLC's exit status. If `tlc-029` is fixed in TLC, that is 75 on every row.

## Impact

Exit status 255 marks a crash, so a script that classifies runs by status takes a reported
evaluation error for a checker failure, or the reverse. No verdict on a valid model changes.
