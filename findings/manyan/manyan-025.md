---
state: closed
labels: [manyan]
---

# Manyan rejects a labelled constant `FALSE` property part that TLC checks

## Summary

Before computing any state, TLC decomposes each `PROPERTY` into parts, looking through `LET`,
operator applications and conjunctions, and rejects a part that is the constant `FALSE` with
"The spec is trivially false because FALSE is false.", exit 151. Its decomposition stops at a
label: the labelled formula is one part, which TLC checks, reporting a violation
([`tlc-028`](../TLC/tlc-028.md)).

Manyan `v0.27.0` looked through the label and rejected the property as trivially false, exit 151,
where TLC reports a violation of the initial state, exit 13, or a temporal property violation,
exit 12. A label does not change the meaning of a formula, so Manyan's reading is the one TLC's
own unlabelled case gives; but Manyan claims TLC compatibility, and TLC checks the labelled part.
tlx 0.3.0 and 0.3.1 behave as Manyan `v0.27.0` did (see `tlc-028`).

Observed with Manyan `v0.27.0` (soasme/manyan `faa057ba01223cb2b23511bc136f6e598b12036e`,
2026-12-14), the version that corpus114-manyan runs as an x86-64 build, and rerun on aarch64
builds of `make manyan-build`. corpus94-manyan saw the same difference on Manyan `v0.19.1`
(`6ffc9f44`) and did not file it. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1.
Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `b5e72e3a`.

Fixed in [Manyan v0.29.2](https://github.com/soasme/manyan/releases/tag/v0.29.2), by
`0e5b8e5`, before this finding was recorded.

## Reproduction

`LabelledFalse.tla`:

```tla
---- MODULE LabelledFalse ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == [](x >= 0) /\ lbl :: FALSE
====
```

`LabelledFalse.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
manyan -workers 1 -deadlock -config LabelledFalse.cfg LabelledFalse.tla
```

Manyan `v0.27.0` exits 151:

```text
Error: The spec is trivially false because FALSE is false.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config LabelledFalse.cfg LabelledFalse`
exits 13:

```text
Error: Property line 7, col 23 to line 7, col 34 of module LabelledFalse is violated by the initial state:
x = 0
```

### Variants

The rows of `tlc-028`. Each row replaces `Prop`; the module also defines `Never(v) == FALSE`.
"trivially false" is the message above with exit 151.

| `Prop` | TLC | Manyan `v0.27.0` | Manyan `5d72daf` |
| --- | --- | --- | --- |
| `[](x >= 0) /\ lbl :: FALSE` | 13 | trivially false | 13 |
| `lbl :: ([](x >= 0) /\ FALSE)` | 12, temporal property violated | trivially false | 12 |
| `lbl :: (LET y == x IN FALSE)` | 13 | trivially false | 13 |
| `lbl :: Never(x)` | 13 | trivially false | 13 |
| `LET y == x IN FALSE` | trivially false | trivially false | trivially false |
| `[](x >= 0) /\ FALSE` | trivially false | trivially false | trivially false |
| `lbl :: FALSE` | 151, "The property of Prop is equal to FALSE" | 151 | 151 |

## Expected behavior

Manyan should split a property as TLC does, taking a labelled part whole, and check it.

## Impact

In corpus114-manyan, 1 of the 71 aggregator deviations at 374,550 entries: `793fef45`, with
`Prop == label2 :: (LET LocalOp3 == var0 IN FALSE)` and an invariant violated by an initial
state. TLC reports the invariant's violation, exit 12; Manyan `v0.27.0` rejects the property,
exit 151.

The finished campaign, 1,001,101 entries, has one more: `89481ce3`, with `Prop == label3 ::
(LET LocalOp4 == var0 IN FALSE)`. Manyan `v0.29.1` exits 151 on it, `v0.29.2` gives TLC's 12.

## Resolution

Manyan fixed this in
[`0e5b8e5`](https://github.com/soasme/manyan/commit/0e5b8e5174ef065a7e2244dd0a3c0dfb14eb2ea6),
"A labeled property part is whole, as TLC's split sees through no label" (2026-12-16), first
released in [v0.29.2](https://github.com/soasme/manyan/releases/tag/v0.29.2). Its message credits
a FuzzTLA finding, `PROPERTY lbl :: (LET A == x IN FALSE)`; this document records it after the
fix.

Rechecked on 2026-12-18: `v0.29.1` exits 151 on the reproduction and `v0.29.2` 13; `git bisect`
between them names `0e5b8e5`. soasme/manyan `5d72daf` (version 0.30.0, the head of `main`) gives
TLC's exit status on the reproduction, on every variant row and on `793fef45`.
