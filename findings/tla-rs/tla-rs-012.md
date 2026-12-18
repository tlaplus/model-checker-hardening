---
state: open
labels: [tla-rs]
---

# tla-rs cannot evaluate `<<A>>_c` for a constant `c` inside a negation or `[B]_v` under `ENABLED`

## Summary

`<<A>>_c` is `A /\ c' # c`. For a constant `c`, `c'` equals `c`, so `<<A>>_c` is `FALSE` and
`ENABLED ~(<<A>>_c)` holds whenever some successor exists. TLC evaluates `c'` as `c` and passes.
tla-rs stops with "cannot evaluate `$primed'`: no next-state values are in scope", exit 75 (1 on
`74717cf`), when `<<A>>_c` occurs under `ENABLED` inside a negation or as the action `B` of
`[B]_v`. As the direct operand of `ENABLED`, under `~ENABLED`, and in `Next`, tla-rs evaluates it
as TLC does.

This differs from fabracht/tla-rs#429, where the parser takes `TRUE` or `FALSE` as the
subscript of `WF_` or `SF_` for a variable name.

Observed with tla-rs `74717cf` (fabracht/tla-rs `74717cf6fdcd69e668714b6643a955a58cc54eac`,
2026-12-11, version 0.24.13) in corpus113-manyan. It reproduces on `cf09881` (fabracht/tla-rs
`cf09881e79ba2df871f4263b78f3b4c713acb858`, 2026-12-16) and on `ddadc76` (fabracht/tla-rs
`ddadc76ad31db8bb522819be0ab6a232f83c281a`, 2026-12-17, the head of `main` on 2026-12-18); all
three were built with cargo 1.99.1 by `make tla-rs-build` on aarch64 Linux. The reference is TLC
`7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on
OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `67286969`. No issue
of fabracht/tla-rs covers it on 2026-12-18.

## Reproduction

`EnabledConst.tla`:

```tla
---- MODULE EnabledConst ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == ENABLED (~(<<TRUE>>_FALSE))
====
```

`EnabledConst.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
tla --allow-deadlock --config EnabledConst.cfg EnabledConst.tla
```

tla-rs exits 75 (1 on `74717cf`):

```text
error: cannot evaluate `$primed'`: no next-state values are in scope
   |
   = note: error occurred while evaluating invariant
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config EnabledConst.cfg EnabledConst`
reports "Model checking completed. No error has been found." with 3 distinct states, and exits 0.

### Variants

Each row replaces `Inv`, except the last, which replaces `Next` and drops `Inv`. All three
tla-rs revisions give the same result; the exit status is that of `ddadc76`.

| Formula | TLC | tla-rs |
| --- | --- | --- |
| `Inv == ENABLED (~(<<TRUE>>_FALSE))` | 0 | 75, cannot evaluate `$primed'` |
| `Inv == ENABLED ([<<x = 0>>_FALSE]_x)` | 0 | 75, cannot evaluate `$primed'` |
| `Inv == ~ENABLED (<<TRUE>>_FALSE)` | 0 | 0 |
| `Inv == ~ENABLED (<<x' = x + 1>>_FALSE)` | 0 | 0 |
| `Inv == ENABLED ([FALSE]_FALSE)` | 0 | 0 |
| `Inv == ENABLED (~([FALSE]_FALSE))` | 12, `Inv` violated | 12, `Inv` violated |
| `Inv == ENABLED (~(<<x' = x + 1>>_x))` | 75, `x'` undefined | 75, `x'` undefined |
| `Next == x < 2 /\ x' = x + 1 /\ ~(<<TRUE>>_FALSE)` | 0 | 0 |

With the variable subscript `x`, `x'` has no value under `ENABLED ~(...)`, and both tools stop.
Only a constant subscript separates them.

## Expected behavior

tla-rs should evaluate the prime of a constant subscript under `ENABLED` as the constant, as it
does in `Next`, and pass the first two rows.

## Impact

In corpus113-manyan, 3 entries where TLC passed fail in tla-rs this way: `d1ea3b9a` and
`fb9c86d6`, `Inv == ENABLED (~(<<(FALSE \in { TRUE, FALSE })>>_FALSE))`, and `7db93447`,
`Prop == ENABLED ([(<<var0>>_FALSE)]_var0)`, which tla-rs evaluates on the initial state.
