---
state: open
labels: [tla-rs]
---

# tla-rs evaluates a function or set filter over `Int` or `Nat` that is only an element of a set, where TLC keeps it unevaluated

## Summary

TLC keeps a function constructor `[a \in S |-> e]` and a set filter `{n \in S : P}` unevaluated
when `S` is `Int` or `Nat`, and evaluates them only where their elements or values are needed.
As the single element of the bound of `\E f \in {[a \in Int |-> e]} : A`, with `f` unused in
`A`, neither is needed, and TLC passes even when `e` or `P` fails to evaluate. tla-rs evaluates
them when it builds the bound: by default it enumerates its bounded `Int` or `Nat` and stops on
the error of `e` or `P`; with `--symbolic-integers`, the mode documented as matching TLC, it stops
with "cannot enumerate the infinite set Int". Both exit 75 (1 on `74717cf`).

With a finite domain, both tools evaluate the filter and stop on its error. A `LET` definition
that the action does not use is not evaluated by either tool. This is the converse of
[`tla-rs-003`](tla-rs-003.md), where tla-rs passes values of `Int` and `Nat` that TLC rejects.

Observed with tla-rs `74717cf` (fabracht/tla-rs `74717cf6fdcd69e668714b6643a955a58cc54eac`,
2026-12-11, version 0.24.13) in corpus113-manyan. It reproduces on `cf09881` (fabracht/tla-rs
`cf09881e79ba2df871f4263b78f3b4c713acb858`, 2026-12-16) and on `ddadc76` (fabracht/tla-rs
`ddadc76ad31db8bb522819be0ab6a232f83c281a`, 2026-12-17, the head of `main` on 2026-12-18); all
three were built with cargo 1.99.1 by `make tla-rs-build` on aarch64 Linux. The reference is TLC
`7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on
OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `67286969`. No issue
of fabracht/tla-rs covers it on 2026-12-18.

## Reproduction

`LazyIntElement.tla`:

```tla
---- MODULE LazyIntElement ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == \E f \in {[a \in {n \in Int : Head(<<>>) = n} |-> a]} : x < 2 /\ x' = x + 1
====
```

`LazyIntElement.cfg`:

```text
INIT Init
NEXT Next
```

```sh
tla --allow-deadlock --config LazyIntElement.cfg LazyIntElement.tla
tla --allow-deadlock --symbolic-integers --config LazyIntElement.cfg LazyIntElement.tla
```

tla-rs exits 75 (1 on `74717cf`) with "error: Head of empty sequence" in `Next`, and with
`--symbolic-integers` with "error: cannot enumerate the infinite set Int".

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config LazyIntElement.cfg LazyIntElement`
reports "Model checking completed. No error has been found." with 3 distinct states, and exits 0.

### Variants

Each row replaces `Next`. The tla-rs columns are `ddadc76` without and with
`--symbolic-integers`; `74717cf` and `cf09881` give the same errors without the flag.

| `Next` | TLC | tla-rs | tla-rs, symbolic |
| --- | --- | --- | --- |
| `\E f \in {[a \in {n \in Int : Head(<<>>) = n} \|-> a]} : x < 2 /\ x' = x + 1` | 0 | 75, `Head` | 75, cannot enumerate `Int` |
| `\E f \in {[a \in {n \in Nat : Head(<<>>) = n} \|-> a]} : x < 2 /\ x' = x + 1` | 0 | 75, `Head` | 75, cannot enumerate `Nat` |
| `\E s \in {{n \in Int : Head(<<>>) = n}} : x < 2 /\ x' = x + 1` | 0 | 75, `Head` | 75, cannot enumerate `Int` |
| `\E f \in {[a \in Int \|-> Head(<<>>)]} : x < 2 /\ x' = x + 1` | 0 | 75, `Head` | 75, cannot enumerate `Int` |
| `\E f \in {[a \in {n \in 1..3 : Head(<<>>) = n} \|-> a]} : x < 2 /\ x' = x + 1` | 255, `Head` | 75, `Head` | 75, `Head` |
| `LET f == [a \in {n \in Int : Head(<<>>) = n} \|-> a] IN x < 2 /\ x' = x + 1` | 0 | 0 | 0 |

TLC's exit 255 in the fifth row is [`tlc-002`](../TLC/tlc-002.md).

## Expected behavior

tla-rs should keep a function or set filter over `Int` or `Nat` unevaluated until a value or
an element of it is needed, as TLC does, at least with `--symbolic-integers`.

## Impact

In corpus113-manyan, 1 entry where TLC passed fails in tla-rs this way: `413557ea`, an
existential parameter of `Next` ranging over
`{[arg6 \in {filtered7 \in Int: (CHOOSE bound8 \in UNION ({ {1}, {2}, {3} }): FALSE) >= 1} |-> arg6]}`.
tla-rs stops on the `CHOOSE`, and with `--symbolic-integers` on the enumeration of `Int`.
