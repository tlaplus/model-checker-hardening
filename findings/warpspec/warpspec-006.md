---
state: closed
labels: [warpspec]
---

# WarpSpec reports `SubSeq` outside the domain at run time as an encoding overflow

## Summary

When an invariant applies `SubSeq(s, m, n)` to a sequence `s` known only at run time, and `m`
or `n` lies outside the domain of `s`, TLC stops with "The second argument of SubSeq must be
in the domain of its first argument" (or "third argument"). For an initial state it exits 75,
and for a successor 76. WarpSpec stops with "Encoding overflow evaluating invariant Inv" and
exit 76 in both cases. It adds the hint that a value outgrew the state encoding and that a
`TypeOK` or a larger `--int-bits` may help. So on an initial state the exit status differs from
TLC's, and in every case the message names an encoding limit rather than the undefined
`SubSeq`. `Tail` in the same position gives TLC's message and status.

Observed with WarpSpec `3ba4f18` (praveenperera/warpspec
`3ba4f184237c3b3e96182acbe61adf54e111a912`, 2026-12-05, the head of the default branch), with
`warpspec check` and with `warpspec tlc`, its TLC-compatible command line, built by
`make warpspec-build` on aarch64 Linux. `6ba9097` (`6ba9097e5be6f13ccf717d711c2acc7022a17bef`)
and `0fe8c52` (`0fe8c526abf33be6f874c0d407ff142f2ca218fb`) give exit 76 on the reproduction and
refuse most variants with exit 1. Found while rechecking the last variant of
[`warpspec-001`](warpspec-001.md). The reference is TLC `5073dc5` (tlaplus/tlaplus
`5073dc59fc5b1e90558b178f034f910a0d1aab2d`, tla2tools 2026-12-03) on OpenJDK 25.0.5.1.
Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `d6ce11e4`.

Fixed in WarpSpec by `d97b3df5`; WarpSpec `e9becb8b` gives TLC's exit status on the
reproduction and every variant row.

## Reproduction

`RuntimeSubSeq.tla`:

```tla
---- MODULE RuntimeSubSeq ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x \in {<<>>, <<1>>}
Next == UNCHANGED x
Inv == Len(SubSeq(x, 1, 2)) <= 1
====
```

`RuntimeSubSeq.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
CHECK_DEADLOCK FALSE
```

```sh
warpspec check --cpu --threads 1 RuntimeSubSeq.tla RuntimeSubSeq.cfg
```

WarpSpec `3ba4f18` exits 76:

```text
warpspec: note: 1 checks raised in the INVARIANTs stop the run if they fail
Error: Encoding overflow evaluating invariant Inv.
Error: The behavior up to this point is:
State 1: <Initial predicate>
x = <<>>
hint: if TLC accepts the spec, a value outgrew the state encoding the generator chose: give each variable typed from Init (see the notes) its full domain in TypeOK (`v \in S`), bound each sequence with an invariant such as Len(s) <= k, or rerun with a larger --int-bits for the integers the notes say it encoded
```

`warpspec tlc -workers 1 RuntimeSubSeq` also exits 76.
`java -cp tla2tools.jar tlc2.TLC -workers 1 -config RuntimeSubSeq.cfg RuntimeSubSeq` exits 75:

```text
Error: The second argument of SubSeq must be in the domain of its first argument:
<<>>
, but instead it is
1
```

### Variants

Each row replaces `Init`, `Next` and `Inv` of the module above.

| `Init` | `Next` | `Inv` | TLC | WarpSpec `3ba4f18` |
| --- | --- | --- | --- | --- |
| `x = <<>>` | `UNCHANGED x` | `Len(SubSeq(x, 1, 2)) <= 1` | exit 75 | exit 76, encoding overflow |
| `x = <<1>>` | `UNCHANGED x` | `SubSeq(x, 0, 1) = <<>>` | exit 75 | exit 76, encoding overflow |
| `x = <<1>>` | `UNCHANGED x` | `Len(SubSeq(x, 1, 3)) = 1` | exit 75 | exit 76, encoding overflow |
| `x = <<1, 2>>` | `x' = <<1>>` | `Len(SubSeq(x, 1, 2)) <= 2` | exit 76 | exit 76, encoding overflow |
| `x = <<1>>` | `UNCHANGED x` | `Len(SubSeq(x, 2, 1)) = 0` | exit 0 | exit 0 |
| `x = <<1>>` | `x' = SubSeq(x, 1, 2)` | `TRUE` | exit 255 | exit 75, evaluating `Next` failed |
| `x \in {<<>>, <<1>>}` | `UNCHANGED x` | `Len(Tail(x)) = 0` | exit 75 | exit 75 |
| `x = <<1>>` | `x' = <<>>` | `Len(Tail(x)) = 0` | exit 76 | exit 76 |

The row with `x' = SubSeq(x, 1, 2)` is TLC's [`tlc-002`](../TLC/tlc-002.md), where WarpSpec's
75 is the status TLC documents. The last two rows show `Tail`, which WarpSpec reports as TLC
does.

## Expected behavior

WarpSpec should report a `SubSeq` outside the domain as an evaluation error with TLC's status,
75 on an initial state and 76 on a successor, as it does for `Tail`, and without the hint about
the encoding.

## Impact

No corpus entry of corpus99-warpspec-gpu shows it. FuzzTLA stores failure classes rather
than raw statuses, so 75 and 76 count as one failure class there, and the three entries on
which both tools stopped on `SubSeq` fail in `Init`, where `3ba4f18` gives TLC's status. A user
who scripts on exit statuses gets 76 for an error in an initial
state. A user who reads the message is sent to widen the encoding, which cannot help, instead
of to the `SubSeq` call.

## Resolution

WarpSpec fixed this in `d97b3df5` (praveenperera/warpspec
`d97b3df50a491672fc6ebb83e9bf4a474efc5f17`, "Add the tier-0 interpreter and drop rustc from
auto", #128, 2026-12-07). Its parent `3406db33` still exits 76 with "Encoding overflow" on the
reproduction and the first three rows, and `d97b3df5` exits 75 on them. Both were built with
`cargo build --release --locked -p warpspec` on aarch64 Linux and run with the CPU preset
(`check --cpu`).

Rechecked on 2026-12-09 with WarpSpec `e9becb8b` (praveenperera/warpspec
`e9becb8b3eddc1b08e9b7204644ec5216f7d6720`, the head of `master` after v0.3.2), which `main`
pins, against TLC `ee917f6` (tlaplus/tlaplus `ee917f66ce5cd75fe18845f5fdd9aa0dbdf41e9c`,
tla2tools 2026-12-06), with the CPU preset and with `--cpu-backend jit`: the reproduction and
every variant row give TLC's exit status. WarpSpec reports "Evaluating invariant Inv failed"
with the hint that TLC reports the error too, and no longer mentions the encoding. On a
successor, its interpreter answers and adds TLC's `SubSeq` message as a note; on an initial
state, the interpreter declines and the Cranelift JIT reports the error without it. The `x' = SubSeq(x, 1, 2)` row now exits 255, as TLC does. The
one corpus98-warpspec entry of `SubSeq` outside the domain exits 75 as TLC does. FuzzTLA
`918a990f`.
