---
state: closed
labels: [ttla]
---

# ttla panics when it enumerates `[S -> {e}]` with an infinite `S`

## Summary

`[Int -> {1}]` has one element, a function over `Int`. TLC cannot enumerate the set: "Attempted to
enumerate a set of the form [D -> R], but the domain D: Int cannot be enumerated", exit 75. ttla
panics with "reached unreachable code" and is killed by SIGABRT, exit 134 in a shell, when the set
is the bound of a quantifier or of a set map, in an invariant or in `Next`.

ttla reports the error if the range has two elements or depends on a variable, under `CHOOSE`, and
in `Init`. [`ttla-012`](ttla-012.md), closed, had the same message for a constant bound that fails
to evaluate.

Observed with ttla `b0292c2` (voiys/tiger-tla `b0292c241a3d16e2aad0083da78f7b712c27a5a7`, after
`v0.16.0`, the head of `main` on 2026-12-21) and `v0.15.0`
(`0af9205e88dd87715ff86aa307853bd237204952`), the version that `checkers/ttla` then pinned, built with
`make ttla-build` on aarch64 Linux. No voiys/tiger-tla issue found on 2026-12-22 covers it. The
reference is TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools
2026-12-16) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`014eea7d`.

## Reproduction

`InfiniteFcnSetBound.tla`:

```tla
---- MODULE InfiniteFcnSetBound ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == \A b \in [Int -> {1}] : TRUE
====
```

`InfiniteFcnSetBound.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
ttla -workers 1 -deadlock -config InfiniteFcnSetBound.cfg InfiniteFcnSetBound.tla
```

ttla exits 134:

```text
panic: reached unreachable code
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config InfiniteFcnSetBound.cfg
InfiniteFcnSetBound` exits 75:

```text
Error: Attempted to enumerate a set of the form [D -> R],but the domain D:
```

### Variants

Each row gives the definitions that differ from the module above. The rows are the regression tests
`ttla-026-*`.

| Definitions | TLC | ttla `0af9205` | ttla `b0292c2` |
| --- | --- | --- | --- |
| `Inv == \A b \in [Int -> {1}] : TRUE` | 75, error | 134, panic | 134, panic |
| `Inv == \E b \in [Int -> {1}] : TRUE` | 75, error | 134, panic | 134, panic |
| `Inv == \A b \in [Nat -> {1}] : TRUE` | 75, error | 134, panic | 134, panic |
| `Inv == \A a \in {}, b \in [Int -> {1}] : TRUE` | 75, error | 134, panic | 134, panic |
| `Inv == \A b \in [Int -> {x}] : TRUE` | 75, error | 75, error | 75, error |
| `Inv == \A b \in [Int -> {1, 2}] : TRUE` | 75, error | 75, error | 75, error |
| `Inv == { b[1] : b \in [Int -> {1}] } = {1}` | 75, error | 134, panic | 134, panic |
| `Inv == (CHOOSE b \in [Int -> {1}] : TRUE)[1] = 1` | 75, error | 75, error | 75, error |
| `Next == x < 2 /\ \E b \in [Int -> {1}] : x' = x + 1` | 75, error | 134, panic | 134, panic |
| `Init == x = 0 /\ \E b \in [Int -> {1}] : TRUE` | 75, error | 75, error | 75, error |

## Expected behavior

ttla should report that the set cannot be enumerated and exit 75.

## Impact

ttla crashes without naming the expression. A tool that reads the exit status sees a crash instead
of an evaluation error.

## Resolution

A reverse bisect isolated the fix to
[`b69dbff`](https://github.com/voiys/tiger-tla/commit/b69dbff30f46affd58efabab06f59cda05942783),
"refactor(general-ir): migrate general_ir_comp* to CoreIR and ratchet ast_fence_pins (-27)",
released in `v0.17.0` (`a88c51798672a8cd686c47cfecefb45d43195422`). Rechecked on 2026-12-23
against TLC `7c00e6c` with FuzzTLA `6c35221ec24cb6b6d1355b8535e6be4e82087d0c`: the reproduction
and every variant exit 75 as TLC does, without a panic. The additional `tlx-026-v2` and
`tlx-026-v3` probes also exit 75. `checkers/ttla` now pins the fixed version.
