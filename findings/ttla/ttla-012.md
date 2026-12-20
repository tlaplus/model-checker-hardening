---
state: closed
labels: [ttla]
---

# ttla panics with "reached unreachable code" when a constant `\E` bound fails to evaluate

## Summary

ttla stops with `panic: reached unreachable code` and exit 134 (SIGABRT) on modules where TLC
reports an evaluation error and exits 75. In both reductions below, the bound of an `\E` in the
next-state action is a constant expression whose evaluation fails, and the failing evaluation
compares a value that an instance of a recursive definition built from `Int` or `Nat`:
- an `EXCEPT` whose index is the power set of `{Int}`, computed by a recursive function, applied
  to an argument outside the function's domain;
- a set union of `{Nat, {1}}`, computed by a `RECURSIVE` operator, in a specification that also
  has a fairness condition whose state predicate fails and a temporal property.

The same expression in an assignment `x' = e` gives ttla's evaluation error and exit 75. The
release binaries print no stack trace.

Observed with ttla 0.12.1 (voiys/tiger-tla `21b9ac6f0030e3a14edbbe885f3fce9e6a54294b`,
2026-12-14) in corpus109-ttla, run with `-workers 1 -deadlock`, as the x86-64 binary of the
campaign, and with ttla 0.12.2 (`a8d4568695e5cc1724dac46e5e6aa925f9d0c05e`, 2026-12-16), the
latest release, as its aarch64 Linux release binary. The reference is TLC `308bdb6`
(tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `79b72755`. No issue of
voiys/tiger-tla covers it on 2026-12-16.

Fixed in [ttla v0.13.0](https://github.com/voiys/tiger-tla/releases/tag/v0.13.0), by
[`087622ac`](https://github.com/voiys/tiger-tla/commit/087622ac45db3963a5070abc2738a40499ced9dc),
and verified on [ttla v0.15.0](https://github.com/voiys/tiger-tla/releases/tag/v0.15.0) (`0af9205e`):
failing constant `\E` bounds return a clean evaluation error (exit 75) matching TLC `7c00e6c`
instead of panicking.

## Reproduction

`ExceptPanic.tla`:

```tla
---- MODULE ExceptPanic ----
EXTENDS Integers
VARIABLE x
PS(S) ==
  LET ps[T \in SUBSET S] ==
        IF T = {} THEN {{}}
        ELSE LET y == CHOOSE z \in T : TRUE
             IN ps[T \ {y}] \cup {U \cup {y} : U \in ps[T \ {y}]}
  IN ps[S]
f == [[a \in {{{1}}} |-> 1] EXCEPT ![PS({Int})] = 2]
Init == x = 0
Next == \E p \in {f[{1, 2}]} : x' = x
Spec == Init /\ [][Next]_x
====
```

`ExceptPanic.cfg`:

```text
SPECIFICATION Spec
```

```sh
ttla -workers 1 -deadlock -config ExceptPanic.cfg ExceptPanic.tla
```

ttla 0.12.1 and 0.12.2 exit 134 after "Starting...":

```text
thread 534020 panic: reached unreachable code
Cannot print stack trace: stack tracing is disabled
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config ExceptPanic.cfg ExceptPanic` exits
75: "Attempted to apply function: ({{1}} :> 1) to argument {1, 2}, which is not in the domain of
the function."

The second reduction needs FuzzTLA's `libraries/recursion/RecursionTLC.tla` beside it.
`UnionPanic.tla`:

```tla
---- MODULE UnionPanic ----
EXTENDS Integers
R == INSTANCE RecursionTLC
VARIABLE x
Init == x = 0
Next == \E a \in {R!SetUnionAll({Nat, {1}})} : x' = x + 1
Spec == Init /\ [][Next]_x /\ WF_FALSE(<<{1}, {2}>>[x] = {})
Prop == <>TRUE
====
```

`UnionPanic.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

ttla 0.12.2 exits 134 with the same panic; ttla 0.12.1 exits 75 with "Attempted to compare
overridden value Nat with non-overridden value: {1}". TLC exits 75 with "Attempted to compare
the set {1} with the value: Nat".

### Variants

Each row changes one thing in a reproduction.

| Module | Change | TLC | ttla 0.12.1 | ttla 0.12.2 |
| --- | --- | --- | --- | --- |
| `ExceptPanic` | none | 75 | 134 | 134 |
| `ExceptPanic` | `Next == x' = f[{1, 2}]` | 75 | 75 | 75 |
| `ExceptPanic` | `PS({Nat})` instead of `PS({Int})` | 75 | 134 | 134 |
| `ExceptPanic` | `PS({1})` or `{{}, {Int}}` instead of `PS({Int})` | 75 | 75 | 75 |
| `UnionPanic` | none | 75 | 75 | 134 |
| `UnionPanic` | `WF_FALSE(<<{1}>>[x] = {})` | 75 | 75 | 75 |
| `UnionPanic` | no `PROPERTY` line | 75 | 75 | 75 |

## Expected behavior

ttla should report the evaluation error and exit 75, as TLC does.

## Impact

In corpus109-ttla, 2 entries where TLC reports an evaluation error: `bca423dc`, which reduces to
`ExceptPanic`, and `d9bdebb6`, which reduces to `UnionPanic`. Both panic with ttla 0.12.1 and
0.12.2.
