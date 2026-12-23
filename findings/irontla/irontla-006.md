---
state: closed
labels: [irontla]
---

# IronTLA checks a constant `FALSE` invariant and a tautological property, which TLC rejects

## Summary

TLC inspects every invariant and property before it computes any state. An invariant that is a
constant-level formula equal to `FALSE` makes it stop with "The invariant of Inv is equal to
FALSE" and exit 151; a property equal to `FALSE` or with a constant `FALSE` conjunct also exits
151, and a tautological property exits 77. IronTLA, which states that it reproduces TLC's exit
statuses, checks these formulas instead: it reports a violation of the invariant on the first
initial state with exit 12, or passes when there is no initial state. It passes the properties,
because it does not check the state-level part of a property
([`irontla-002`](irontla-002.md)). [`tlx-005`](../tlx/tlx-005.md) is the tlx counterpart.

Observed with IronTLA `5b91dac` (miolini/irontla `5b91dac5f619cbd7f8817953617c332ed7201331`,
v0.17.1, 2026-12-09) in corpus105-irontla, as the static x86-64 build of `make irontla-build`
(LLVM 18.1.3) run on aarch64 Linux with `--no-aot --no-gpu -workers 1 -deadlock`. The head of
`main`, `8909a10` (2026-12-10), changes only `README.md` and `PROGRESS.md`. The reference is TLC
`308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on
OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `91a90292`. No issue
of miolini/irontla covers it on 2026-12-11.

Partly fixed in [`v1.0.11`](https://github.com/miolini/irontla/releases/tag/v1.0.11) (`7895464e`),
checked against TLC `7c00e6c` on 2026-12-22. Constant `FALSE` invariants and properties are
rejected as in TLC, but not every tautology: `FALSE => [](x < 1)` passes, and `<>(x > 5) \/ TRUE`
stops with "unsupported node", exit 75, where TLC exits 77.

## Reproduction

`ConstFalseInv.tla`:

```tla
---- MODULE ConstFalseInv ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == FALSE
====
```

`ConstFalseInv.cfg`:

```text
INIT Init
NEXT Next
INVARIANT Inv
```

```sh
irontla --no-aot --no-gpu -workers 1 -deadlock -config ConstFalseInv.cfg ConstFalseInv.tla
```

IronTLA exits 12 with "Error: Invariant Inv is violated." in the state `x = 0`.
`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config ConstFalseInv.cfg ConstFalseInv`
exits 151:

```text
Error: The invariant of Inv is equal to FALSE
```

### Variants

`Spec == Init /\ [][Next]_x` and the configuration `SPECIFICATION Spec` with `PROPERTY Prop` for
the properties.

| Formula | TLC | IronTLA |
| --- | --- | --- |
| `Inv == FALSE` | 151, equal to `FALSE` | 12, violated |
| `Inv == 1 > 2` | 151, equal to `FALSE` | 12, violated |
| `Inv == FALSE`, `Init == x = 0 /\ FALSE` | 151, equal to `FALSE` | 0 |
| `Prop == FALSE` | 151, equal to `FALSE` | 0 |
| `Prop == []TRUE /\ FALSE` | 151, "The spec is trivially false because FALSE is false." | 0 |
| `Prop == \A q \in {} : []FALSE` | 77, tautology | 0 |

### Left on v1.0.11

These variants still differ on `7895464e`; both columns give the exit status.

| Definitions | TLC | IronTLA |
| --- | --- | --- |
| `Prop == FALSE => [](x < 1)` | 77 | 0 |
| `Prop == <>(x > 5) \/ TRUE` | 77 | 75 |
| `Prop == [](x > 5) => TRUE` | 77 | 75 |

## Expected behavior

IronTLA should reject these formulas before the search with TLC's messages and exit statuses,
or document that it reports a violation where TLC rejects the configuration.

## Impact

In corpus105-irontla, 2,317 of the 4,397 aggregator deviations are formulas that TLC rejects
this way: on 2,103 IronTLA reports a violation and on 214 it passes. An example is `013078d7`,
`Inv == var0`, with `Prop == FALSE`. These are the largest class of the campaign; the triager
labels them with [constant-false-invariant](../../conformance/constant-false-invariant.md) and
[constant-property-tlc-rejects](../../conformance/constant-property-tlc-rejects.md).

## Resolution

IronTLA fixed this in
[`0716ce1e`](https://github.com/miolini/irontla/commit/0716ce1ec873aeba45a3f3e9fe0b286ecebd6146),
released as `v1.1.1`. `v1.1.0` still fails tests of this finding and `v1.1.1` passes them.
`checkers/irontla` pins `v1.1.1` (miolini/irontla `0716ce1ec873aeba45a3f3e9fe0b286ecebd6146`).

Rechecked on 2026-12-23 with `v1.1.1`, the static x86-64 build of `make irontla-build` run on
aarch64 Linux, against TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`,
tla2tools 2026-12-16): the reproduction and every variant row give TLC's exit status. So do five
further invariants and properties, such as `x # x /\ FALSE` and `\A i \in {1} : FALSE`. FuzzTLA
`53997db1`.
