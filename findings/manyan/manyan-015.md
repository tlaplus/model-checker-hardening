---
state: closed
labels: [manyan]
---

# Manyan gives an application the level of an operator argument that the operator ignores

## Summary

Manyan rejects `Op(L) ~> A`, where `Op(P(_)) == FALSE`, `L(p) == x`, and `A` contains an
action, such as `[]<><<x' # x>>_x`:

```text
Error: Temporal formulas containing actions must be of forms <>[]A or []<>A.
```

TLC checks the property. `Op` ignores its operator parameter, so SANY gives `Op(L)` constant
level, and TLC treats the left side of `~>` as a constant, as it does for `FALSE ~> A`.
Manyan instead gives `Op(L)` the level of its argument `L`, which is state level, and then
rejects the action under `~>`. With a constant argument, `Op(LAMBDA p : 1)`, Manyan checks
the property as TLC does.

Observed with Manyan `v0.19.1` (soasme/manyan `5a9b46a24045f397216034a3a4fb24a0e73a46d0`,
2026-11-29), built with GCC 13.3.0 by `make manyan-build` on aarch64 Linux; corpus94-manyan
ran an x86-64 build of the same revision. It reproduces on soasme/manyan
`8b29a2a8feb9608f38a816d3bc81a8c88e48c3b7` (after `v0.20.2`, 2026-12-01). The reference is
TLC `40a7882` (tlaplus/tlaplus `40a7882d69f4d99c29b431d53345417a17812625`, tla2tools
2026-11-28) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`eac7b85c`.

Fixed in [Manyan v0.20.3](https://github.com/soasme/manyan/releases/tag/v0.20.3), by
`f62184c`.

## Reproduction

`LevelArg.tla`:

```tla
---- MODULE LevelArg ----
VARIABLE x
Init == x \in BOOLEAN
Next == x' \in BOOLEAN
Spec == Init /\ [][Next]_x
Op(P(_)) == FALSE
L(p) == x
Prop == Op(L) ~> []<><<x' # x>>_x
====
```

`LevelArg.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
manyan -workers 1 -deadlock -config LevelArg.cfg LevelArg.tla
```

Manyan exits 255 with the error above.
`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config LevelArg.cfg LevelArg` exits 0
with `Model checking completed. No error has been found.`

### Variants

Each row is the body of `Prop ==` in the module above, with `OpX(P(_)) == x`,
`OpU(P(_)) == P(1) /\ FALSE` and `LC(p) == p` added where a row uses them. "Rejected" is the
error above.

| Property | TLC | Manyan |
| --- | --- | --- |
| `Op(L) ~> []<><<x' # x>>_x` | no error | rejected |
| `Op(LAMBDA p : x) ~> []<><<x' # x>>_x` | no error | rejected |
| `(LET L2(p) == x IN Op(L2)) ~> [][x' = x]_x` | no error | rejected |
| `Op(L) ~> WF_x(x' = x)` | no error | rejected |
| `Op(L) ~> SF_x(x' = x)` | no error | rejected |
| `[](Op(L) => []<><<x' # x>>_x)` | no error | rejected |
| `Op(LAMBDA p : 1) ~> []<><<x' # x>>_x` | no error | no error |
| `Op(LC) ~> []<><<x' # x>>_x` | no error | no error |
| `FALSE ~> []<><<x' # x>>_x` | no error | no error |
| `Op(L) ~> []x` | no error | no error |
| `OpU(L) ~> []<><<x' # x>>_x` | rejected | rejected |
| `OpX(L) ~> []<><<x' # x>>_x` | rejected | rejected |

In the last two rows the operator uses its parameter or a variable, so both tools give the
left side state level and reject the property.

## Expected behavior

Manyan should compute the level of an operator application as SANY does: an operator
argument contributes its level only through the parameters that the operator's body uses.
It should then check the rows above as TLC does.

## Impact

In corpus94-manyan, a 250,000-entry pbt campaign, 8 entries have this shape, such as
`f7acd355`:

```tla
Op3(parameter2(_)) == FALSE
Prop ==
  ((LET Lambda10(parameter9) == var0 IN Op3(Lambda10)) ~> SF_FALSE(FALSE)) ~> var0
```

Manyan rejected all 8. TLC passed 1, reported a counterexample for 5, and stopped on an
evaluation error in the invariant for 2. The rejection hides the property check and the rest
of the run. Only the level of an application whose operator ignores an operator argument is
affected; such operators are rare outside generated specifications, but a higher-order
operator whose body does not use one of its arguments behaves alike.

## Resolution

Manyan fixed this in
[`f62184c`](https://github.com/soasme/manyan/commit/f62184c78dbecb42309ff33686c3a6c1f2c5d845),
"Fix model-checker-hardening issues manyan-015 through manyan-019", released in
[Manyan v0.20.3](https://github.com/soasme/manyan/releases/tag/v0.20.3) (soasme/manyan
`928f503ae8beb2b25ea358d7ba9e70a8fcf62954`, 2026-12-02), which `main` pins. Its parent
`8b29a2a` fails the reproduction and `f62184c` passes it; both were built with `make
manyan-build`.

Rechecked on 2026-12-02 with `v0.20.3` against TLC `40a7882`: the reproduction and every
variant row give TLC's exit status. FuzzTLA `faacb462`.
