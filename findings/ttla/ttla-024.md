---
state: closed
labels: [ttla]
---

# ttla gives a verdict without reporting evaluation errors in parts of a temporal property that it does not need

## Summary

TLC evaluates all state predicates and actions of a temporal property on every state and step it
adds to the liveness graph. An error in one of them stops it, exit 255
([`tlc-010`](../TLC/tlc-010.md) is about this status). ttla decides without some of them and
reports no error: it passes `<>P` whose `P` fails only after a state that satisfies it, and
`<>[][A]_v` whose subscript `v` fails on a step that no cycle contains; and it reports the
violation of one conjunct or of `[]<><<A>>_v` although another part fails to evaluate.

If ttla needs the evaluation, it reports the error with exit 75. The tests of
[`irontla-034`](../irontla/irontla-034.md) showed the difference. [`ttla-005`](ttla-005.md),
closed, was about the order of such an error and an invariant violation.

Observed with ttla `b0292c2` (voiys/tiger-tla `b0292c241a3d16e2aad0083da78f7b712c27a5a7`, after
`v0.16.0`, the head of `main` on 2026-12-21) and `v0.15.0`
(`0af9205e88dd87715ff86aa307853bd237204952`), the version that `checkers/ttla` then pinned, built with
`make ttla-build` on aarch64 Linux. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `e7a6da78`.

## Reproduction

`LivenessError.tla`:

```tla
---- MODULE LivenessError ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == <>[][x' = x]_(<<1>>[2])
====
```

`LivenessError.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
ttla -workers 1 -deadlock -config LivenessError.cfg LivenessError.tla
```

ttla exits 0:

```text
Model checking completed. No error has been found.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config LivenessError.cfg LivenessError`
exits 255:

```text
Error: The behavior up to this point is:
```

### Variants

Each row gives the definitions that differ from the module above. The rows are the regression tests
`ttla-024-*`.

| Definitions | TLC | ttla `0af9205` | ttla `b0292c2` |
| --- | --- | --- | --- |
| `Prop == <>[][x' = x]_(<<1>>[2])` | 255 | 0 | 0 |
| `Prop == <>[][x' = x]_(<<1>>[x + 1])` | 255 | 0 | 0 |
| `Prop == <>(x = 0 \/ <<1>>[x + 1] = 7)` | 255 | 0 | 0 |
| `Prop == <>(x = 0) \/ <>(<<1>>[x + 1] = 7)` | 255 | 0 | 0 |
| `Prop == []<>(x = 5) /\ <>(<<1>>[x + 1] = 7)` | 255 | 13, violated | 13, violated |
| `Prop == []<><<x' = <<1>>[x + 1]>>_x` | 255 | 13, violated | 13, violated |
| `Prop == <>(x = 0)`, `Spec == Init /\ [][Next]_x /\ WF_x(<<1>>[x + 1] = 1 /\ x' = x + 1)` | 255 | 0 | 0 |
| `Prop == <>[][x' = x + 5]_(<<1>>[x + 1])` | 255 | 75, error | 75, error |
| `Prop == <>(<<1>>[x + 1] = 7) /\ []<>(x = 5)` | 255 | 75, error | 75, error |
| `Next == x' = 1 - x`, `Prop == <>[][x' = x]_(<<1>>[2])` | 255 | 75, error | 75, error |

## Expected behavior

ttla should evaluate every predicate and action of the property on every state and step of the
liveness graph and report an error.

## Impact

ttla reports success, or a violation, for a property that is undefined on a reachable state.

## Resolution

ttla fixed this in [`7f8ce25`](https://github.com/voiys/tiger-tla/commit/7f8ce2546de512361d8ea470790918fdf609d9f5),
released in `v0.17.0` (`a88c51798672a8cd686c47cfecefb45d43195422`). Rechecked on 2026-12-23
against TLC `7c00e6c` with FuzzTLA `6c35221ec24cb6b6d1355b8535e6be4e82087d0c`: every variant now
reports the evaluation error instead of a verdict. TLC exits 255 and ttla 75 on these rows, the
known status difference of [`tlc-010`](../TLC/tlc-010.md). The additional `tla-rs-022-v3` and
`tlx-006-v4` probes also report the error. `checkers/ttla` now pins the fixed version.
