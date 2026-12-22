---
state: closed
labels: [irontla]
---

# IronTLA does not parse labels with parameters

## Summary

A label may take the bound identifiers in its scope as parameters, as in
`\A i \in S : lbl(i) :: P`. SANY and TLC accept such labels. IronTLA parses a label without
parameters, `lbl :: P`, but stops with "Parse error ... unexpected token" and exit 150 at the
`::` of a label with parameters, in any position: a quantifier body, a quantifier bound, an
argument or a set element.

Observed with IronTLA `5b91dac` (miolini/irontla `5b91dac5f619cbd7f8817953617c332ed7201331`,
v0.17.1, 2026-12-09) in corpus105-irontla, as the static x86-64 build of `make irontla-build`
(LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1 -deadlock`. The head of
`main`, `8909a10` (2026-12-10), changes only `README.md` and `PROGRESS.md`. The reference is TLC
`308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on
OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `91a90292`. No issue
of miolini/irontla covers it on 2026-12-11.

Fixed in [IronTLA v1.0.8](https://github.com/miolini/irontla/releases/tag/v1.0.8), by
[`b836b25e`](https://github.com/miolini/irontla/commit/b836b25eebeebee893f2a669bc1c823c5232aa40),
and verified on [`v1.0.11`](https://github.com/miolini/irontla/releases/tag/v1.0.11) (`7895464e`)
on 2026-12-22: every reproduction and variant gives the exit status of TLC `7c00e6c`.

## Reproduction

`ParamLabel.tla`:

```tla
---- MODULE ParamLabel ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == \A i \in {1, 2} : lbl(i) :: x < 5 + i
====
```

`ParamLabel.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config ParamLabel.cfg ParamLabel.tla
```

IronTLA exits 150:

```text
Parse error at line 6, col 33: unexpected token
Error: Parse error in spec: ParamLabel.tla
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config ParamLabel.cfg ParamLabel` reports
"Model checking completed. No error has been found." with 3 distinct states, and exits 0. With
`Inv == lbl :: x < 5`, both tools pass.

## Expected behavior

IronTLA should parse a label with parameters, `name(id_1, ..., id_n) :: e`, as TLA+ allows, and
check the expression it labels.

## Impact

In corpus105-irontla, IronTLA reports a parse error on 7,958 of the 50,000 entries, every one at
a label with parameters. 884 are aggregator deviations: TLC found a counterexample on 633 and
passed on 251, such as `d02679cd`,
`Prop == Head((CHOOSE bound2 \in { <<TRUE>>, <<FALSE>> }: label3(bound2) :: var0))`. The other
6,938 are hidden where TLC also failed, and 136 where TLC crashed. One entry in six of the
campaign was therefore not checked by IronTLA.
