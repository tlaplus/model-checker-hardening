---
state: closed
labels: [manyan]
---

# Manyan reads the body of a primed function constructor in the current state under `ENABLED`

## Summary

In `ENABLED ([t \in {1} |-> x]'[1])`, the primed function constructor is applied in the next
state, where `x'` is not bound by any conjunct. TLC reports "the identifier x is either
undefined or not an operator", exit 75, while it checks the first initial state. Manyan
`v0.27.0` evaluated the constructor's body `x` in the current state instead: the `ENABLED`
formula took the value of `x`, and Manyan reported a violation in the first state where `x` is
`FALSE`, exit 12.

The same happens when the function reaches the prime through a `LET` or a variant,
`VariantGetUnsafe("T", Variant("T", x)')`. A primed variable inside the body, `[t \in {1} |->
x'][1]`, a primed tuple or record, `<<x>>'[1]` or `[r |-> x]'.r`, and a primed function
constructor after a conjunct that binds `x'`, give TLC's result.

Observed with Manyan `v0.27.0` (soasme/manyan `faa057ba01223cb2b23511bc136f6e598b12036e`,
2026-12-14), the version that corpus114-manyan runs as an x86-64 build, and rerun on aarch64
builds of `make manyan-build`. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1.
Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `b5e72e3a`.

Fixed in [Manyan v0.29.0](https://github.com/soasme/manyan/releases/tag/v0.29.0), by
`e5ae540`, before this finding was recorded.

## Reproduction

`PrimedCtorEnabled.tla`:

```tla
---- MODULE PrimedCtorEnabled ----
EXTENDS Integers
VARIABLE x
Init == x = TRUE
Next == x' = ~x
Inv == ENABLED ([t \in {1} |-> x]'[1])
====
```

`PrimedCtorEnabled.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
manyan -workers 1 -deadlock -config PrimedCtorEnabled.cfg PrimedCtorEnabled.tla
```

Manyan `v0.27.0` exits 12:

```text
Error: Invariant Inv is violated.
Error: The behavior up to this point is:
State 1: <Initial predicate>
x = TRUE

State 2: <Next line 5, col 9 to line 5, col 15 of module PrimedCtorEnabled>
x = FALSE
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config PrimedCtorEnabled.cfg
PrimedCtorEnabled` exits 75:

```text
Error: In evaluation, the identifier x is either undefined or not an operator.
line 6, col 32 to line 6, col 32 of module PrimedCtorEnabled
While working on the initial state:
x = TRUE
```

### Variants

Each row is the body of `Inv ==` in the module above, which for the variant row also extends
FuzzTLA's `Variants`. "Error" is TLC's undefined-identifier error, exit 75.

| `Inv` | TLC | Manyan `v0.27.0` | Manyan `5d72daf` |
| --- | --- | --- | --- |
| `ENABLED ([t \in {1} \|-> x]'[1])` | error | 12 | error |
| `ENABLED (LET f == [t \in {"T"} \|-> x] IN f'["T"])` | error | 12 | error |
| `ENABLED (VariantGetUnsafe("T", Variant("T", x)'))` | error | 12 | error |
| `ENABLED ([t \in {1} \|-> x'][1])` | error | error | error |
| `ENABLED (<<x>>'[1])` | error | error | error |
| `ENABLED ([r \|-> x]'.r)` | error | error | error |
| `ENABLED (x')` | error | error | error |

## Expected behavior

Manyan should evaluate a primed function constructor in the next state, as TLC does, and report
the unbound primed variable.

## Impact

In corpus114-manyan, 1 of the 71 aggregator deviations at 374,550 entries: `cfd9e49a`, with
`Inv == ENABLED (VariantGetUnsafe("Tag8", (Variant("Tag8", var0)')))`. TLC reports the undefined
identifier, exit 75; Manyan `v0.27.0` reports an invariant violation, exit 12. The triager files
it under `apalache-printer-008`, as it did the `ENABLED` class of corpus94/95.

## Resolution

Manyan fixed this in
[`e5ae540`](https://github.com/soasme/manyan/commit/e5ae540e44d4ade84fd0f8a97bf016202f060891),
"TLC 1.8.0's jar rebuilt at 5e4bb0c, the oracle, and its fixes followed" (2026-12-15), first
released in [v0.29.0](https://github.com/soasme/manyan/releases/tag/v0.29.0). It follows TLC's
fixes since tlaplus/tlaplus `5b5eae3`, among them that "an action applying a lazy function made
in another state (`F'[1]` in `ENABLED`) takes its value there, not its body read in the current
state".

Rechecked on 2026-12-18: `v0.28.0` exits 12 on the reproduction and `v0.29.0` 75; `git bisect`
between them names `e5ae540`. soasme/manyan `5d72daf` (version 0.30.0, the head of `main`) gives
TLC's result on the reproduction, on every variant row and on `cfd9e49a`.
