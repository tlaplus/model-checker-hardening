---
state: closed
labels: [irontla]
---

# IronTLA does not parse a definition of the infix operator `:=`

## Summary

`:=` is one of the user-definable infix operators of TLA+. The `Apalache` module, which Apalache
ships and FuzzTLA writes beside every generated module, defines it as `__x := __e == __x = __e`,
and SANY and TLC accept it. IronTLA stops with "Parse error ... unexpected token" and exit 150
at such a definition, so it rejects every module that extends `Apalache`.
Other user-defined infix operators, such as `++`, `(+)` and `|`, parse.

Observed with IronTLA `5b91dac` (miolini/irontla `5b91dac5f619cbd7f8817953617c332ed7201331`,
v0.17.1, 2026-12-09), as the static x86-64 build of `make irontla-build` (LLVM 18.1.3) run on
aarch64 Linux with `--no-aot --no-gpu -workers 1 -deadlock`, while integrating IronTLA as a
generic checker. The head of `main`, `8909a10` (2026-12-10), changes only `README.md` and
`PROGRESS.md`. The reference is TLC `308bdb6` (tlaplus/tlaplus
`308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `91a90292`. No issue of miolini/irontla covers
it on 2026-12-11.

Fixed in [IronTLA v1.0.8](https://github.com/miolini/irontla/releases/tag/v1.0.8), by
[`b836b25e`](https://github.com/miolini/irontla/commit/b836b25eebeebee893f2a669bc1c823c5232aa40),
and verified on [`v1.0.11`](https://github.com/miolini/irontla/releases/tag/v1.0.11) (`7895464e`)
on 2026-12-22: every reproduction and variant gives the exit status of TLC `7c00e6c`. A module
that extends the bundled `Apalache.tla` and uses `:=` and `ApaFoldSet` passes on both tools.

## Reproduction

`AssignInfix.tla`:

```tla
---- MODULE AssignInfix ----
EXTENDS Integers
VARIABLE x
a := b == a = b
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == x := x
====
```

`AssignInfix.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config AssignInfix.cfg AssignInfix.tla
```

IronTLA exits 150:

```text
Parse error at line 4, col 3: unexpected token
Error: Parse error in spec: AssignInfix.tla
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config AssignInfix.cfg AssignInfix`
reports "Model checking completed. No error has been found." and exits 0. A module that extends
the bundled `Apalache` module stops IronTLA in the same way, at line 30 of `Apalache.tla`.

## Expected behavior

IronTLA should parse a definition of `:=`, as SANY does, so that modules extending `Apalache`
can be checked.

## Impact

The `generic/irontla.toml` preset sets `apalache = false`, so FuzzTLA generates no module that
extends `Apalache` or `Variants` for IronTLA, and corpus105-irontla has no entry of this class.
