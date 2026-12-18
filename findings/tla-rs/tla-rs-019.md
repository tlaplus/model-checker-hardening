---
state: open
labels: [tla-rs]
---

# tla-rs checks a property with a constant `FALSE` part, which TLC rejects

## Summary

Before computing any state, TLC splits each `PROPERTY` into parts, looking through operator
applications, `LET` and conjunctions, and rejects a part that is the constant `FALSE`: "The spec is
trivially false because FALSE is false.", or "The property of Prop is equal to FALSE." for the
whole property, exit 151. tla-rs checks such a property and reports a violation in the initial
state, exit 13.

fabracht/tla-rs#439 records the related tautology, which TLC rejects with exit 77, and #537 a
`FALSE` conjunct of the `SPECIFICATION`; neither covers a `FALSE` part of a `PROPERTY`. This is
the shape of [`tlx-005`](../tlx/tlx-005.md) and [`tlx-011`](../tlx/tlx-011.md).

Observed with tla-rs `ddadc76` (fabracht/tla-rs `ddadc76ad31db8bb522819be0ab6a232f83c281a`,
2026-12-17, the head of `main`), built natively on aarch64 Linux by `make tla-rs-build`, with the
arguments of `generic/tla-rs.toml`. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `b5e72e3a`. No fabracht/tla-rs issue covers it on
2026-12-18.

## Reproduction

`FalseConjunct.tla`:

```tla
---- MODULE FalseConjunct ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Never(v) == FALSE
Prop == [](x >= 0) /\ FALSE
====
```

`FalseConjunct.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
tla --allow-deadlock --config FalseConjunct.cfg FalseConjunct.tla
```

tla-rs exits 13:

```text
Property Prop is violated by the initial state

Counterexample trace (1 states):
  (* marks changed variables)

State 0
  x = 0
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config FalseConjunct.cfg FalseConjunct` exits
151:

```text
Error: The spec is trivially false because FALSE is false.
```

### Variants

The rows of `tlx-005` and `tlx-011`; each replaces `Prop`, the reproduction is the first.

| `Prop` | TLC | tla-rs |
| --- | --- | --- |
| `[](x >= 0) /\ FALSE` | 151 | 13 |
| `x = 0 /\ FALSE` | 151 | 13 |
| `<>(x = 1) /\ FALSE` | 151 | 13 |
| `FALSE` | 151 | 13 |
| `Never(x)` | 151 | 13 |
| `LET N(v) == FALSE IN N(x)` | 151 | 13 |
| `\A q \in {IF FALSE THEN x ELSE 1} \ {1} : FALSE` | 77 | 0 |
| `\A q \in {x} : FALSE` | 13 | 13 |

The second-to-last row is the tautology of #439.

## Expected behavior

tla-rs should split a property as TLC does and reject a constant `FALSE` part.

## Impact

Found by running the reproductions of the other generic checkers' findings on tla-rs ([cross-check
report](../../docs/reports/cross-check-generic-checkers.md)). The reproductions of `tlx-005` and
`tlx-011` fail on tla-rs.
