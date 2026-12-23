---
state: closed
labels: [warpspec]
---

# WarpSpec evaluates the subscript `v` of `WF_v(A)` where `A` has no step

## Summary

`WF_v(A)` constrains only behaviors in which `<<A>>_v` is enabled, and `<<A>>_v` is `A /\ v' # v`.
When `A` is `FALSE`, or false in every state, TLC finds `<<A>>_v` disabled without evaluating `v`.
WarpSpec evaluates `v` anyway and stops with its evaluation error, exit 255, "Evaluating the
liveness
check Prop: WF: <<A>>_v failed.", where TLC passes or reports an invariant violation.

This is the defect of [`tla-rs-008`](../tla-rs/tla-rs-008.md); it also gives WarpSpec's result on
the reproduction of [`manyan-016`](../manyan/manyan-016.md).

Observed with WarpSpec 0.5.0 (praveenperera/warpspec `22207ce566c6d890d528d105a4d1439d75a6cd39`,
2026-12-14, the head of `master`), run as `warpspec check --cpu`, built natively on aarch64 Linux by
`make warpspec-build`. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `b5e72e3a`. No praveenperera/warpspec issue covers
it on 2026-12-18.

Fixed on WarpSpec `fb30fd0` (praveenperera/warpspec `fb30fd08c211481ac9d4b4309ad3cf9142ba50ee`, the head of
`master` on 2026-12-22): the regression tests of this finding, of `tla-rs-008` and of
[`tlx-029`](../tlx/tlx-029.md) give TLC's exit status. The finding stays open until `checkers/warpspec`
pins a version with the fix. FuzzTLA `f5dff289`.

## Reproduction

`WfSub.tla`:

```tla
---- MODULE WfSub ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == TRUE
Prop == WF_(<<10, 20>>[x + 3])(FALSE)
====
```

`WfSub.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
CHECK_DEADLOCK FALSE
```

```sh
warpspec check --cpu --threads 1 WfSub.tla WfSub.cfg
```

WarpSpec exits 255:

```text
Error: Evaluating the liveness check Prop: WF: <<A>>_v failed.
Error: The behavior up to this point is:
State 1: <Initial predicate>
x = 0
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config WfSub.cfg WfSub` exits 0:

```text
Model checking completed. No error has been found.
```

### Variants

Each row replaces `Prop`, or `Inv`, or adds a fairness conjunct to `Spec`; the reproduction is the
first.

| Change | TLC | WarpSpec |
| --- | --- | --- |
| `Prop == WF_(<<10, 20>>[x + 3])(FALSE)` | 0 | 255 |
| `Prop == WF_(<<10, 20>>[x + 3])(x > 5)` | 0 | 255 |
| `Inv == x < 2`, `Prop == WF_(Head(<<>>))(FALSE)` | 12 | 255 |
| `Spec == ... /\ WF_(<<10, 20>>[x + 3])(FALSE)`, `Prop == <>(x = 2)` | 13 | 255 |
| `Prop == WF_(<<10, 20>>[x + 3])(x < 2)` | 255 | 255 |
| `Prop == WF_x(FALSE)` | 0 | 0 |

In the fifth row `A` has a step, and TLC evaluates `v` too.

## Expected behavior

WarpSpec should evaluate `v` of `WF_v(A)` only where `A` holds, as TLC does.

## Impact

Found by running the reproductions of the other generic checkers' findings on WarpSpec ([cross-check
report](../../docs/reports/cross-check-generic-checkers.md)). The reproductions of `tla-rs-008` and
`manyan-016` fail on WarpSpec.

## Resolution

WarpSpec fixed this between `22207ce` and `c10fd51`; the commit was not determined.
`checkers/warpspec` pins `fef03c7` (praveenperera/warpspec
`fef03c780c096c6319190effdb05e58911f00e65`).

Rechecked on 2026-12-23 with `fef03c7`, built by `make warpspec-build` on aarch64 Linux, against
TLC `7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16):
the reproduction and every variant row give TLC's exit status. So do five further subscripts, such
as one under `\A` and one in the specification. FuzzTLA `53997db1`.
