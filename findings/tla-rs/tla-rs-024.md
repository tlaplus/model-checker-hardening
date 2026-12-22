---
state: open
labels: [tla-rs]
---

# tla-rs cannot check a labelled application of a temporal `LET` operator

## Summary

tla-rs stops on the property `LET F(a) == <>(x = a) IN L :: F(9)` with "temporal operator <>
(eventually) reached eval", exit 75. TLC checks it and reports the violation. Without the label,
without the parameter, or with `F` defined at the top level of the module, `c225326` agrees with
TLC. `74717cf` rejects all rows, exit 1.

Observed with tla-rs `c225326` (fabracht/tla-rs `c22532661f5ab5025bdbb1b13cb27cf17d772336`, the
head of `main` on 2026-12-21) and `74717cf` (`74717cf6fdcd69e668714b6643a955a58cc54eac`), the
revision the regression tests record, built with `make tla-rs-build` on aarch64 Linux. No
fabracht/tla-rs issue found on 2026-12-22 covers it. The reference is TLC `7c00e6c`
(tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `cfccf7a4`.

## Reproduction

`LabelledTemporalLet.tla`:

```tla
---- MODULE LabelledTemporalLet ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == LET F(a) == <>(x = a) IN L :: F(9)
====
```

`LabelledTemporalLet.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
tla-rs --allow-deadlock --config LabelledTemporalLet.cfg LabelledTemporalLet.tla
```

tla-rs exits 75:

```text
error: temporal operator <> (eventually) reached eval — wrap it in a definition and reference it via cfg PROPERTY (with --check-liveness), don't use it as a state predicate.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config LabelledTemporalLet.cfg
LabelledTemporalLet` exits 13:

```text
Error: Temporal property Prop was violated.
```

### Variants

Each row gives the definitions that differ from the module above. The rows are the regression tests
`tla-rs-024-*`.

| Definitions | TLC | tla-rs `74717cf` | tla-rs `c225326` |
| --- | --- | --- | --- |
| `Prop == LET F(a) == <>(x = a) IN L :: F(9)` | 13, violated | 1 | 75, error |
| `Prop == LET F(a) == [](x < a) IN L :: F(9)` | 0 | 1 | 75, error |
| `Prop == LET F(a) == <>(x = a) IN F(9)` | 13, violated | 1 | 13, violated |
| `Prop == LET F == <>(x = 9) IN L :: F` | 13, violated | 1 | 13, violated |
| `Prop == L :: <>(x = 9)` | 13, violated | 1 | 13, violated |
| `Prop == L :: F(9)`, `F(a) == <>(x = a)` | 13, violated | 1 | 13, violated |

## Expected behavior

tla-rs should ignore the label.

## Impact

tla-rs rejects a property that TLC checks. The message names the problem, and the form is rare in
hand-written specifications. A probe of `irontla-039` showed it.
