---
state: closed
labels: [manyan]
---

# Manyan evaluates the subscript of `[A]_v` under `<>[]` when `A` holds

## Summary

`[A]_v` is `A \/ (v' = v)`. In a property `<>[][A]_v`, TLC evaluates `A` first and does not
evaluate `v` on a step where `A` holds. Manyan evaluates `v` on every step. If `v` fails, as
`Head(<<>>)` does, Manyan reports the evaluation error and exits 255 on a property that holds
whatever the value of `v`. TLC reports that it holds.

Without the `<>`, `[][A]_v` alone, both tools pass. When `A` is false on some step, both
evaluate `v` and report the error.

Observed with Manyan `v0.19.1` (soasme/manyan `5a9b46a24045f397216034a3a4fb24a0e73a46d0`,
2026-11-29), built with GCC 13.3.0 by `make manyan-build` on aarch64 Linux; corpus95-manyan
ran an x86-64 build of the same revision. It reproduces on Manyan `v0.20.3` (soasme/manyan
`11aa630f6e713214bd9819f740e45b79b3aa3f65`, the head of `main` on 2026-12-02), which fixes
[`manyan-016`](manyan-016.md) and [`manyan-017`](manyan-017.md). The reference is TLC
`40a7882` (tlaplus/tlaplus `40a7882d69f4d99c29b431d53345417a17812625`, tla2tools
2026-11-28) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`669da5c0`.

Fixed in [Manyan v0.21.0](https://github.com/soasme/manyan/releases/tag/v0.21.0), by
`2555008a`.

## Reproduction

`BoxSub.tla`:

```tla
---- MODULE BoxSub ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == <>[][x >= 0]_(Head(<<>>))
====
```

`BoxSub.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
manyan -workers 1 -deadlock -config BoxSub.cfg BoxSub.tla
```

Manyan exits 255:

```text
Finished computing initial states: 1 distinct state generated.

Error: Attempted to apply Head to the empty sequence.
Error: The behavior up to this point is:
State 1: <Initial predicate>
x = 0

2 states generated, 2 distinct states found, 1 states left on queue.
The depth of the complete state graph search is 2.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config BoxSub.cfg BoxSub` exits 0
with `Model checking completed. No error has been found.`

### Variants

Each row is the body of `Prop ==` in the module above. "Error" is the evaluation error of
the subscript.

| Property | TLC | Manyan |
| --- | --- | --- |
| `<>[][x >= 0]_(Head(<<>>))` | no error | error |
| `<>[][TRUE]_(Head(<<>>))` | no error | error |
| `<>[][x' >= x]_(Head(<<>>))` | no error | error |
| `<>[][x >= 0]_(<<x, Head(<<>>)>>)` | no error | error |
| `<>[][x >= 0]_(1 \div (x - x))` | no error | error |
| `x = 0 => <>[][x >= 0]_(Head(<<>>))` | no error | error |
| `[][x >= 0]_(Head(<<>>))` | no error | no error |
| `<>[][x >= 5]_(Head(<<>>))` | error | error |
| `[]<><<x >= 0>>_(Head(<<>>))` | error | error |

## Expected behavior

Manyan should evaluate `v` in `[A]_v` only on a step where `A` is false, as TLC does, and
report that the property holds.

## Impact

In corpus95-manyan, a 10^6-entry pbt campaign, one entry, `5c170b0d`, has the property
`var0 <=> <>[][step <= step]_(e)`, in which `e` applies `VariantGetUnsafe` to a `CASE`
without a true arm. TLC cannot handle the equivalence. With it expanded to
`(A => B) /\ (B => A)`, TLC reports a counterexample and Manyan the `CASE` error, on `v0.19.1`
and on `v0.20.3`.

## Resolution

Manyan fixed this in
[`2555008a`](https://github.com/soasme/manyan/commit/2555008a6461073f7867ec6ab1e92405b726efdc),
"Liveness evaluates its conditions as TLC; [D -> {}] is empty without enumerating D", first
released in v0.20.5: `[A]_v` of a property evaluates `A` first and `v` only where `A` is
false, as TLC's LNAction. The fix is in
[Manyan v0.21.0](https://github.com/soasme/manyan/releases/tag/v0.21.0) (soasme/manyan
`7d0b682d6bd24f41be4978c804870354f64b9996`, 2026-12-05), which `main` pins.

Rechecked on 2026-12-05 with `v0.21.0`, built by `make manyan-build`, against TLC `40a7882`:
the reproduction and every variant row give TLC's exit status; the previous pin `v0.20.3`
(`928f503`) still exits 255 on the reproduction. On the two rows that report the subscript's
error, TLC alone prints the nested positions of the error. FuzzTLA `36f160b8`.
