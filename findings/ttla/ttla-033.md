---
state: closed
labels: [ttla]
---

# ttla passes an invariant whose evaluation fails in TLC when the result of a recursive operator is applied at once

## Summary

TLC evaluates every argument of a recursive operator far enough to compare it. In `R(<<TRUE>>,
{{<<F>>}})[1]`, where `R` removes the elements of its second argument one by one and `F` is a
function constructor whose body fails, TLC removes `{<<F>>}` from the set, evaluates the body of
`F` and exits 75. ttla returns `TRUE` for the application and passes the invariant. ttla also
passes for `{F}`, `{{F}}` and a record, on which Manyan or tlx report the error.

This is the defect of Manyan in [`manyan-039`](../manyan/manyan-039.md).
[`tlx-032`](../tlx/tlx-032.md) is the same defect.

Observed with ttla `v0.15.0` (voiys/tiger-tla `0af9205e88dd87715ff86aa307853bd237204952`), the
version that `checkers/ttla` then pinned, built with `make ttla-build` on aarch64 Linux. No voiys/tiger-tla issue found on 2026-12-23 covers it. The reference is TLC
`7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on
OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `53997db1`.

## Reproduction

`RecursiveApplied.tla`:

```tla
---- MODULE RecursiveApplied ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
RECURSIVE R(_, _)
R(v, S) == IF S = {} THEN v ELSE R(v, S \ {CHOOSE y \in S : TRUE})
F == [i \in {1} |-> <<1>>[2]]
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == R(<<TRUE>>, {{<<F>>}})[1]
====
```

`RecursiveApplied.cfg`:

```text
SPECIFICATION Spec
INVARIANT Inv
```

```sh
ttla -workers 1 -deadlock -config RecursiveApplied.cfg RecursiveApplied.tla
```

ttla exits 0.

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config RecursiveApplied.cfg RecursiveApplied` exits 75:

```text
Error: Attempted to access index 2 of tuple
```

### Variants

Each row gives the definitions that replace those of the reproduction. A definition that a row does
not give is `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` or `Spec == Init /\ [][Next]_x`. `R` and
`F` are the same in all rows. The rows are the regression tests `ttla-033-*`.

| Definitions | TLC | ttla |
| --- | --- | --- |
| `Inv == R(<<TRUE>>, {{<<F>>}})[1]` | 75 | 0 |
| `Inv == R(<<TRUE>>, {{F}})[1]` | 75 | 0 |
| `Inv == R(<<TRUE>>, {F})[1]` | 75 | 0 |
| `Inv == R(<<TRUE>>, {<<F>>})[1]` | 75 | 0 |
| `Inv == R(<<x = x>>, {{<<F>>}})[1]` | 75 | 75 |
| `Inv == R([a \|-> TRUE], {{<<F>>}}).a` | 75 | 0 |
| `Inv == Head(R(<<TRUE>>, {{<<F>>}}))` | 75 | 75 |
| `Inv == R(<<TRUE>>, {{<<F>>}}) = <<TRUE>>` | 75 | 75 |
| `Inv == R(TRUE, {{<<F>>}})` | 75 | 75 |

## Expected behavior

ttla should evaluate the arguments of the recursive application as it does without the selection
`[1]`, and report the error.

## Impact

ttla passes an invariant that TLC cannot evaluate, so an error in the specification stays hidden.
It needs a failing function constructor in a set that a recursive operator takes apart.

## Resolution

A reverse bisect isolated the fix to
[`b69dbff`](https://github.com/voiys/tiger-tla/commit/b69dbff30f46affd58efabab06f59cda05942783),
"refactor(general-ir): migrate general_ir_comp* to CoreIR and ratchet ast_fence_pins (-27)",
released in `v0.17.0` (`a88c51798672a8cd686c47cfecefb45d43195422`). Rechecked on 2026-12-23
against TLC `7c00e6c` with FuzzTLA `6c35221ec24cb6b6d1355b8535e6be4e82087d0c`: the reproduction
and every variant exit 75 as TLC does. The additional `manyan-039-v6` and `manyan-039-v9` probes
also exit 75. `checkers/ttla` now pins the fixed version.
