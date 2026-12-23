---
state: closed
labels: [manyan]
---

# Manyan reports a violated property where TLC rejects a conjunct that an operator defines as a constant `FALSE`

## Summary

In `Prop == Never /\ [](x >= 0)` with `Never == 1 < 1`, TLC finds before the search that the
conjunct `Never` is constant and false, prints "The spec is trivially false because Never is false."
and exits 151. Manyan reports "Property Never is violated by the initial state" and exits 13. If an
invariant fails in a later state, TLC still exits 151 and Manyan 13.

Manyan agrees with TLC when the operator is the whole property, and when the conjunct is the literal
`FALSE`, inline or through the operator. For `1 < 1` written inline both report a violation, exit 13.

TLC's rejection itself is recorded in
[`constant-property-tlc-rejects`](../../conformance/constant-property-tlc-rejects.md).
[`manyan-025`](manyan-025.md), closed, is the counterpart for a labelled `FALSE`. In
corpus116-irontla the entry is `dc2586b3`, where an evaluation error comes first in Manyan, exit 75.

Observed with Manyan `v0.30.1` (soasme/manyan `2b31769dbc86ae6edd67c404c53195c6cbb8441a`), the
version that corpus116-irontla runs as an x86-64 build, and rerun on aarch64 builds.
It reproduces on `v0.31.0` (`0d4916a`) and on `8f16d2d` (0.33.0, the head of `main` on
2026-12-21). The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `2fed2430`.

Fixed in [Manyan v0.35.0](https://github.com/soasme/manyan/releases/tag/v0.35.0), by
[`f00c22cb`](https://github.com/soasme/manyan/commit/f00c22cb45dba1a981f8c026ef922b239007a855) (soasme/manyan#674): a constant conjunct of a specification or property is its value, as TLC has it.
Rechecked on 2026-12-24 with Manyan [v0.35.0](https://github.com/soasme/manyan/releases/tag/v0.35.0)
(`64f3b834`, the linux x86_64 release): every row of the regression tests of this finding gives
TLC's exit status.

## Reproduction

`ConstantConjunct.tla`:

```tla
---- MODULE ConstantConjunct ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Never == 1 < 1
Prop == Never /\ [](x >= 0)
====
```

`ConstantConjunct.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config ConstantConjunct.cfg ConstantConjunct` exits 151:

```text
Error: The spec is trivially false because Never is false.
```

`manyan -workers 1 -deadlock -config ConstantConjunct.cfg ConstantConjunct.tla` exits 13:

```text
Error: Property Never is violated by the initial state:
x = 0
```

### Variants

| `Prop` | TLC | Manyan |
| --- | ---: | ---: |
| `Never /\ [](x >= 0)`, `Never == 1 < 1` | 151 | 13 |
| `[](x >= 0) /\ Never`, `Never == 1 < 1` | 151 | 13 |
| `Never /\ []<>(x = 1)`, `Never == 1 < 1` | 151 | 13 |
| the reproduction with `INVARIANT x < 1` | 151 | 13 |
| `Never /\ [](x >= 0)`, `Never == FALSE` | 151 | 151 |
| `1 < 1 /\ [](x >= 0)` | 13 | 13 |
| `FALSE /\ [](x >= 0)` | 151 | 151 |
| `Never`, `Never == 1 < 1` | 151 | 151 |

The rows are the regression tests `manyan-038-*`; the Manyan column is `v0.31.0`,
`v0.30.1` and `8f16d2d` give the same.

### Rows at `v0.34.0`

Checked on 2026-12-23 with `v0.34.0` (soasme/manyan `81f8aeaf296bb0081879da60eaa384fcaee1913e`),
built by `make manyan-build` on aarch64 Linux, against TLC `7c00e6c`; FuzzTLA `53997db1`. `v0.34.0`
still differs on the rows above. A label in the operator gives the same result:

| Definitions | TLC | Manyan |
| --- | --- | --- |
| `P == L :: FALSE`, `Prop == [](x >= 0) /\ P` | 151 | 13 |

The rows are the regression tests `manyan-038-v9`. They use `EXTENDS Integers, Sequences,
FiniteSets`, and `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` and `Spec == Init /\ [][Next]_x`
where a row does not define them.

## Expected behavior

Manyan rejects the property before the search and exits 151, as it does for `Prop == Never`.

## Impact

A property that can never hold is reported as a violation by the model, with a state, instead of as a
mistake in the property. When the model also has an evaluation error or a failing invariant, Manyan
may report that instead.
