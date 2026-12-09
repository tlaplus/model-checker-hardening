---
state: closed
labels: [warpspec]
---

# WarpSpec compares `Nat`, `Int` and `Seq(S)` with finite sets where TLC stops

## Summary

TLC cannot compare an infinite set such as `Nat`, `Int` or `Seq(Nat)` with a finite set. When
it has to, for example to test membership in a set that has both as elements, it stops with
"Attempted to compare overridden value Nat with non-overridden value" or "Attempted to compare
the set {} with the value: Nat", an evaluation error with exit 75. WarpSpec evaluates these
comparisons. It passes such specifications, or reports a violation where TLC reports the
error. When the expression is constant, `3ba4f18` instead rejects the invariant as equal to
`FALSE`, with exit 151. Through a variable, `x \in {Nat, {0}}` and
`<<x>> \notin {Seq(Nat), {<<1>>}}` pass on `3ba4f18`, while `{x} \in {Nat, {0}}` is refused
with exit 1.

Observed with WarpSpec `6ba9097` (praveenperera/warpspec
`6ba9097e5be6f13ccf717d711c2acc7022a17bef`, 2026-12-03) in corpus98-warpspec (CPU) and
corpus99-warpspec-gpu (GPU), and reproduced on the CPU with `0fe8c52`
(`0fe8c526abf33be6f874c0d407ff142f2ca218fb`) and `3ba4f18`
(`3ba4f184237c3b3e96182acbe61adf54e111a912`, 2026-12-05, the head of the default branch),
including `warpspec tlc`, the TLC-compatible command line of `3ba4f18`. The reference is TLC
`5073dc5` (tlaplus/tlaplus `5073dc59fc5b1e90558b178f034f910a0d1aab2d`, tla2tools 2026-12-03) on
OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `d6ce11e4`.

Fixed in WarpSpec by `5a1ff358` and `92bd27d2`; WarpSpec `e9becb8b` gives TLC's exit status
on the reproduction and every variant row.

## Reproduction

`NatMember.tla`:

```tla
---- MODULE NatMember ----
EXTENDS Naturals, Sequences
VARIABLE x
Init == x = {0}
Next == UNCHANGED x
Inv == x \in {Nat, {0}}
====
```

`NatMember.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
CHECK_DEADLOCK FALSE
```

```sh
warpspec check --cpu --threads 1 NatMember.tla NatMember.cfg
```

All three WarpSpec revisions, and `warpspec tlc -workers 1 NatMember` on `3ba4f18`, exit 0:

```text
Model checking completed. No error has been found.
2 states generated, 1 distinct states found, 0 states left on queue.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -config NatMember.cfg NatMember` exits 75:

```text
Error: Attempted to compare overridden value Nat with non-overridden value:
{0}
While working on the initial state:
x = {0}
```

### Variants

Each row replaces `Init` and `Inv` of the module above. TLC exits 75 on every row.

| `Init` | `Inv` | WarpSpec `6ba9097`, `0fe8c52` | WarpSpec `3ba4f18` |
| --- | --- | --- | --- |
| `x = {0}` | `x \in {Nat, {0}}` | exit 0 | exit 0 |
| `x = 0` | `{} \in {Nat, {1}}` | exit 12, violated in the initial state | exit 151, "The invariant of Inv is equal to FALSE" |
| `x = 0` | `{Nat, {}} = {{}}` | exit 12 | exit 151 |
| `x = 0` | `<<x>> \notin {Seq(Nat), {<<1>>}}` | `6ba9097` exit 1 (refused), `0fe8c52` exit 0 | exit 0 |
| `x = CHOOSE s \in {Nat, {}} : FALSE` | `TRUE` | exit 1 (refused) | exit 75, "CHOOSE with no element" |
| `x = 0` | `{x} \in {Nat, {0}}` | exit 1 (refused) | exit 1 (refused) |

The last two rows are as TLC requires: a refusal or an evaluation error.

## Expected behavior

WarpSpec should stop with TLC's evaluation error, exit 75 or 76, wherever TLC compares a
non-enumerable set (`Nat`, `Int`, `Seq(S)` and the like) with a finite set, as it does for
other comparisons that TLC cannot make
([finite-set-containing-infinite-set](../../conformance/finite-set-containing-infinite-set.md)
records TLC's side).

## Impact

In corpus99-warpspec-gpu, TLC stopped with this error on 9 aggregator deviations, on which
WarpSpec `6ba9097` passed 6, such as `48026b53`, and reported a counterexample on 3, such as
`c7b1c9db`. On `3ba4f18`, the 6 still pass, 2 report a counterexample and 1, `bf220d53`, is
rejected with exit 151. corpus98-warpspec had 2 more, such as `a884cbe1`. A user who relies on
WarpSpec's TLC compatibility gets a verdict for a specification that TLC cannot check. The
pattern is rare outside generated specifications, since a set holding `Nat` is unusual.

## Resolution

WarpSpec fixed this in three steps, each built with `cargo build --release --locked -p
warpspec` on aarch64 Linux and run with the CPU preset (`check --cpu`):

1. `fec763b5` (praveenperera/warpspec `fec763b5d16ecc0a937b7dcb37fbbba0071d5988`, "Follow TLC
   on membership errors and lazy apply", #145, 2026-12-06) stops giving a verdict: it refuses
   the reproduction and the second row with exit 1 and exits 75 on the fourth, where its
   parent `1d709601` exits 0, 151 and 0.
2. `5a1ff358` (`5a1ff3584a0fb60fcc8eaeb3abc3adca5daf7235`, "Reject specs TLC rejects and take
   cfg operator symbols", #135, 2026-12-06), the next commit, exits 75 on the reproduction and
   the second row, as TLC does.
3. `92bd27d2` (`92bd27d20821c634aaf7c59dd7803ddc0b2eb4a2`, "Stop on encoding limits and fix
   FuzzTLA bugs", #176, 2026-12-07) exits 75 on the third and sixth rows, which its parent
   `47d755e9` refuses with exit 1.

Rechecked on 2026-12-09 with WarpSpec `e9becb8b` (praveenperera/warpspec
`e9becb8b3eddc1b08e9b7204644ec5216f7d6720`, the head of `master` after v0.3.2), which `main`
pins, against TLC `ee917f6` (tlaplus/tlaplus `ee917f66ce5cd75fe18845f5fdd9aa0dbdf41e9c`,
tla2tools 2026-12-06), with the CPU preset and with `--cpu-backend jit`: the reproduction and
every variant row exit 75, as TLC does. WarpSpec names the comparison it cannot make, such as
"cannot compare C(Sym(Nat)) and C(Set([])), which TLC stops on". Both corpus98-warpspec
entries of this finding, such as `a884cbe1`, exit 75 as TLC does. corpus99-warpspec-gpu was
not rerun. FuzzTLA `918a990f`.
