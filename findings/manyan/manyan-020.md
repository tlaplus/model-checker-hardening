---
state: closed
labels: [manyan]
---

# Manyan cannot evaluate a function set with an empty range over an infinite domain

## Summary

`[D -> {}]` is the empty set for every non-empty `D`. TLC evaluates it as the empty set when
`D` is `STRING`, `Nat`, `Int` or `Seq(S)`: it enumerates, unites, compares and counts it.
Manyan tries to enumerate the domain first and fails with "Attempted to enumerate a set of
the form [D -> R], but the domain D: ... cannot be enumerated", or, inside a union, with
"Attempted to enumerate S \cup T ... are not both enumerable". It exits 75 on a
specification that TLC checks without error.

With a finite domain, as in `[{1, 2} -> {}]`, both tools agree. With a non-empty range, as in
`[STRING -> {1}]`, both fail, which
[function-set-over-infinite-set](../../conformance/function-set-over-infinite-set.md)
documents for TLC.

Observed with Manyan `v0.19.1` (soasme/manyan `5a9b46a24045f397216034a3a4fb24a0e73a46d0`,
2026-11-29), built with GCC 13.3.0 by `make manyan-build` on aarch64 Linux; corpus95-manyan
ran an x86-64 build of the same revision. It reproduces on Manyan `v0.20.3` (soasme/manyan
`11aa630f6e713214bd9819f740e45b79b3aa3f65`, the head of `main` on 2026-12-02). The reference
is TLC `40a7882` (tlaplus/tlaplus `40a7882d69f4d99c29b431d53345417a17812625`, tla2tools
2026-11-28) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved. FuzzTLA
`669da5c0`.

Fixed in [Manyan v0.21.0](https://github.com/soasme/manyan/releases/tag/v0.21.0), by
`2555008a` and `73b8f36e`.

## Reproduction

`EmptyRange.tla`:

```tla
---- MODULE EmptyRange ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' \in [STRING -> {}] \union {1}
Spec == Init /\ [][Next]_x
====
```

`EmptyRange.cfg`:

```text
SPECIFICATION Spec
```

```sh
manyan -workers 1 -deadlock -config EmptyRange.cfg EmptyRange.tla
```

Manyan exits 75:

```text
Finished computing initial states: 1 distinct state generated.
Error: TLC threw an unexpected exception.
This was probably caused by an error in the spec or model.
See the User Output or TLC Console for clues to what happened.
The exception was a java.lang.RuntimeException
: Attempted to enumerate S \cup T when S:
{1}
and T:
[STRING -> {}]
are not both enumerable
Error: The behavior up to this point is:
State 1: <Initial predicate>
x = 0

Error: TLC was unable to fingerprint.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config EmptyRange.cfg EmptyRange`
exits 0 with `Model checking completed. No error has been found.` after 2 distinct states.

### Variants

Each row is the body of `Next ==` in the module above. "Domain error" is Manyan's
"Attempted to enumerate a set of the form [D -> R]", "union error" its "Attempted to
enumerate S \cup T".

| `Next` | TLC | Manyan |
| --- | --- | --- |
| `x' \in [STRING -> {}] \union {1}` | no error | union error |
| `x' \in [Nat -> {}] \union {1}` | no error | union error |
| `x' \in [Int -> {}] \union {1}` | no error | union error |
| `x' \in [Seq({1}) -> {}] \union {1}` | no error | union error |
| `x' \in [STRING -> {}]` | no error | domain error |
| `\E f \in [STRING -> {}] : x' = 1` | no error | domain error |
| `x' = IF [STRING -> {}] = {} THEN 1 ELSE 2` | no error | domain error |
| `x' = IF [Nat -> {}] \subseteq {} THEN 1 ELSE 2` | no error | domain error |
| `x' = IF \A f \in [Nat -> {}] : FALSE THEN 1 ELSE 2` | no error | domain error |
| `x' = Cardinality([STRING -> {}])` | no error | `Cardinality` error |
| `x' \in [{1, 2} -> {}] \union {1}` | no error | no error |
| `x' \in [STRING -> {1}] \union {1}` | domain error | union error |

The `Seq` row extends `Sequences`; the `Cardinality` row extends `FiniteSets`.

## Expected behavior

Manyan should evaluate `[D -> {}]` as the empty set when `D` is not empty, without
enumerating `D`, as TLC does.

## Impact

In corpus95-manyan, a 10^6-entry pbt campaign, Manyan failed on 12 entries with this error
on which TLC completed: 7 that TLC passed, such as `2923c8b7` and `3683808f`, and 5 in which
TLC reported a counterexample, such as `46058555` and `786f3d10`. Eleven write
`[STRING -> (S \ S)] \union {f1, f2, f3}` with `S` a finite set; `3683808f` writes
`[Int -> {e \in {} : P}]`. Manyan's report is a spurious error on a specification that TLC
checks.

## Resolution

[`2555008a`](https://github.com/soasme/manyan/commit/2555008a6461073f7867ec6ab1e92405b726efdc)
made Manyan recognize the empty function set without enumerating the domain (v0.20.5).
[`73b8f36e`](https://github.com/soasme/manyan/commit/73b8f36eb4d9402542e243666d0b7241c6905521)
fixed the diagnostic in the nonempty-range control: the union now tries to enumerate the
function set and reports its domain error. Both fixes are in the pinned
[Manyan v0.21.0](https://github.com/soasme/manyan/releases/tag/v0.21.0) (soasme/manyan
`7d0b682d6bd24f41be4978c804870354f64b9996`, 2026-12-05).

Rechecked on 2026-12-05 with `v0.21.0`, built by `make manyan-build`, against TLC `40a7882`:
the reproduction and every variant row give TLC's exit status, including the last row, whose
`[STRING -> {1}]` both tools now reject with the domain error of `[D -> R]` (exit 75). The
previous pin `v0.20.3` (`928f503`) still exits 75 on the reproduction. FuzzTLA `36f160b8`.
