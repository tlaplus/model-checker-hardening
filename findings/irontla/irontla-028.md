---
state: closed
labels: [irontla]
---

# IronTLA and TLC disagree on which properties are a constant `FALSE`

## Summary

TLC rejects a property with a conjunct that it can reduce to `FALSE` without a state, exit 151. It
expands operators and `LET` first, so `F(x)` with `F(v) == FALSE` is rejected although the formula
mentions the variable `x`. IronTLA `v1.0.11` decides by the level of the unexpanded expression: it
checks `F(x)` on the initial states and reports a violation, exit 13. In the other direction, it
looks through a label and evaluates `FALSE \/ FALSE`, which TLC leaves to the check of the
property, exit 12 or 13.

`v1.0.1` passes every row of the table, by [`irontla-002`](irontla-002.md) and
[`irontla-006`](irontla-006.md); their fixes, `d7998f6`, `0758860` and `41ee022`, lead to the
present state. The same difference exists in Manyan ([`manyan-038`](../manyan/manyan-038.md)), tlx
([`tlx-011`](../tlx/tlx-011.md)), WarpSpec ([`warpspec-017`](../warpspec/warpspec-017.md)) and
tla-rs ([`tla-rs-019`](../tla-rs/tla-rs-019.md)).

Observed with IronTLA `v1.0.11` (miolini/irontla `7895464e6f9dfe5fe926a0d4d2037859cd41e2f2`, the
head of `main` on 2026-12-21) and `v1.0.1` (`99ab9899513f99fb6b4868e0c9e349e5951b3c3d`, the version
that corpus117-irontla runs and `checkers/irontla` pinned then), as static x86-64 builds of `make
irontla-build` (LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1 -deadlock`. No
miolini/irontla issue covers it on 2026-12-22. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `e7a6da78`.

## Reproduction

`ConstantFalseProperty.tla`:

```tla
---- MODULE ConstantFalseProperty ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == LET y == x IN FALSE
====
```

`ConstantFalseProperty.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config ConstantFalseProperty.cfg ConstantFalseProperty.tla
```

IronTLA exits 13:

```text
Error: Temporal properties Prop were violated.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config ConstantFalseProperty.cfg
ConstantFalseProperty` exits 151:

```text
Error: The spec is trivially false because FALSE is false.
```

### Variants

Each row gives the definitions that differ from the module above. The rows are the regression tests
`irontla-028-*`.

| Definitions | TLC | IronTLA `v1.0.1` | IronTLA `v1.0.11` |
| --- | --- | --- | --- |
| `Prop == LET y == x IN FALSE` | 151, trivially false | 0 | 13, violated |
| `Prop == F(x)`, `F(v) == FALSE` | 151, trivially false | 0 | 13, violated |
| `Prop == LET z == x IN F(z)`, `F(v) == FALSE` | 151, trivially false | 0 | 13, violated |
| `Prop == F(x) /\ [](x < 9)`, `F(v) == FALSE` | 151, trivially false | 0 | 13, violated |
| `Prop == L :: ([](x >= 0) /\ FALSE)` | 12, violated | 0 | 151, trivially false |
| `Prop == (FALSE \/ FALSE) /\ [](x < 9)` | 13, violated | 0 | 151, trivially false |
| `Prop == FALSE` | 151, trivially false | 0 | 151, trivially false |
| `Prop == [](x < 9) /\ FALSE` | 151, trivially false | 0 | 151, trivially false |

### Rows at `v1.1.1`

Checked on 2026-12-23 with `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`),
the static x86-64 build of `make irontla-build` run on aarch64 Linux, against TLC `7c00e6c`;
FuzzTLA `53997db1`. `v1.1.1` gives TLC's result on the rows above. These still differ in the exit
status, although both tools report a violation or a constant `FALSE`:

| Definitions | TLC | IronTLA `v1.0.11` | IronTLA `v1.1.1` |
| --- | --- | --- | --- |
| `Prop == IF x = 0 THEN FALSE ELSE FALSE` | 13 | 13 | 12 |
| `Prop == L :: FALSE` | 151 | 151 | 13 |
| `Prop == [](x < 9) /\ L :: FALSE` | 13 | 151 | 12 |
| `F(v) == 1 = 2`, `Prop == F(x)` | 13 | 13 | 151 |

The rows are the regression tests `irontla-028-v9` to `irontla-028-v12`. They use `EXTENDS
Integers, Sequences, FiniteSets`, and `Init == x = 0`, `Next == x < 2 /\ x' = x + 1` and `Spec ==
Init /\ [][Next]_x` where a row does not define them.

## Expected behavior

IronTLA should expand operators and `LET` before it looks for a constant `FALSE` conjunct, and stop
at labels and at operators other than `/\`, as TLC does.

## Impact

In corpus117-irontla, 113 entries that TLC rejects run on `v1.0.11`: 102 with a counterexample and
11 without; `dbe81735` shows the other direction. The exit status misleads a script; in both cases
the property does not hold.

## Resolution

IronTLA fixed this in
[`7dd13197`](https://github.com/miolini/irontla/commit/7dd13197c69c60901fd8911d5651b8e6de664d24),
released as `v1.1.2`. `v1.1.1` still fails tests of this finding and `v1.1.2` passes them.
`checkers/irontla` pins `v1.3.1` (miolini/irontla `53fe8412fc72f93b763bebebd84693fbb347cb7e`).

Rechecked on 2026-12-25 with `v1.3.1`, the static x86-64 build of `make irontla-build` run on
x86_64 Linux, against TLC `cc8aa01` (tlaplus/tlaplus `cc8aa015febd8504d74f19b475da489848af9de9`,
tla2tools 2026-12-24): the reproduction and every variant row give TLC's exit status.
FuzzTLA `b7b4710c`.
