---
state: open
labels: [tla-rs]
---

# tla-rs reports the violation of one conjunct of a property where TLC stops on an error in a later conjunct

## Summary

TLC evaluates the state predicates of all conjuncts of a property while it builds the liveness
graph, so an error in any of them stops it before it looks for a violation, exit 255
([`tlc-010`](../TLC/tlc-010.md) is about this status). tla-rs checks the conjuncts one after the
other and stops at the first violated one, exit 13. The error in a later conjunct is not reported;
with the conjuncts exchanged, it is.

The tests of [`irontla-034`](../irontla/irontla-034.md) showed the difference.
[`ttla-024`](../ttla/ttla-024.md) contains the same case in ttla.

Observed with tla-rs `c225326` (fabracht/tla-rs `c22532661f5ab5025bdbb1b13cb27cf17d772336`, the
head of `main` on 2026-12-21), built with `make tla-rs-build` on aarch64 Linux. `74717cf`
(`74717cf6fdcd69e668714b6643a955a58cc54eac`), the version of the recorded regression results, exits
1 on every row. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `e7a6da78`.

## Reproduction

`ConjunctError.tla`:

```tla
---- MODULE ConjunctError ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == <>(x = 5) /\ <>(<<1>>[2] = 7)
====
```

`ConjunctError.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
tla-rs --allow-deadlock --config ConjunctError.cfg ConjunctError.tla
```

tla-rs exits 13:

```text
Liveness property violated: Prop
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config ConjunctError.cfg ConjunctError`
exits 255:

```text
Error: TLC threw an unexpected exception.
```

### Variants

Each row gives the definitions that differ from the module above. The rows are the regression tests
`tla-rs-022-*`.

| Definitions | TLC | tla-rs `74717cf` | tla-rs `c225326` |
| --- | --- | --- | --- |
| `Prop == <>(x = 5) /\ <>(<<1>>[2] = 7)` | 255 | 1 | 13, violated |
| `Prop == []<>(x = 5) /\ <>(<<1>>[x + 1] = 7)` | 255 | 1 | 13, violated |
| `Prop == WF_x(x < 2 /\ x' = x + 1) /\ <>(<<1>>[x + 1] = 7)` | 255 | 1 | 13, violated |
| `Prop == <>(<<1>>[x + 1] = 7) /\ []<>(x = 5)` | 255 | 1 | 255 |
| `Prop == <>(x = 0) /\ <>(<<1>>[x + 1] = 7)` | 255 | 1 | 255 |
| `Prop == <>(x = 5) /\ [](<<1>>[x + 1] = 1)` | 76, error | 1 | 76, error |

## Expected behavior

tla-rs should evaluate the predicates of all conjuncts on the reachable states before it reports a
violation of one.

## Impact

Both tools reject the model, with a different reason and exit status. Once the first conjunct is
repaired, tla-rs reports the error.
