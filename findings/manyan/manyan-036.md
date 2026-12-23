---
state: closed
labels: [manyan]
---

# Manyan exhausts memory on a strong-fairness subscript that applies an instantiated recursive function twice

## Summary

`SF_v(FALSE)`, with `v == L!Fib(L!Fib(step + 10))`, where `L == INSTANCE Lib` and `Fib` is a
recursive function definition over `0..Min(n)` with `Min(n) <= 20`, takes TLC under a second on
a specification with 6 states. Manyan's memory grows past 2 GB within 4 s and past 6 GB within
15 s, and the memory limit kills it before it reports anything. Each value of `v` is a Fibonacci
number of at most 20, so no large value is involved.

All of the following are needed. With `WF` instead of `SF`, without the `PROPERTY`, with one
`Fib` instead of two, or with `Fib` defined in the module itself rather than through the
instance, Manyan passes as TLC does. Manyan therefore appears to repeat, without bound, work it
does for strong fairness on a subscript that calls an instantiated operator.

FuzzTLA meets it through its recursion library, which the corpus instantiates as
`INSTANCE RecursionTLC`, and through the metamorphic rules that copy such calls into a fairness
subscript.

Observed with Manyan `v0.30.1` (soasme/manyan `2b31769dbc86ae6edd67c404c53195c6cbb8441a`,
2026-12-19), the version that corpus115-manyan runs as an x86-64 build, and rerun on aarch64
builds of `make manyan-build`. It reproduces on `v0.27.0` (`faa057b`), on `v0.31.0` (`0d4916a`),
the version that `checkers/manyan` pins, and on soasme/manyan
`7f00845164cbf26ad6257133ddcd0467dd48853f` (0.32.3), the head of `main` on 2026-12-21. No
soasme/manyan issue covers it on 2026-12-21. The reference is TLC `7c00e6c` (tlaplus/tlaplus
`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK 25.0.5.1. Apalache
(`0.63.0`, `67b8ec69`) is not involved. FuzzTLA `1c287b17`.

Fixed in [Manyan v0.33.1](https://github.com/soasme/manyan/releases/tag/v0.33.1), by
[`b3e17740`](https://github.com/soasme/manyan/commit/b3e17740971bc176c01bab4106de054f877d3c2e) (soasme/manyan#644): under a prime, an argument read from the state is kept for the rest of the evaluation.
Rechecked on 2026-12-24 with Manyan [v0.35.0](https://github.com/soasme/manyan/releases/tag/v0.35.0)
(`64f3b834`, the linux x86_64 release): every row of the regression tests of this finding gives
TLC's exit status.

## Reproduction

`Lib.tla`:

```tla
---- MODULE Lib ----
EXTENDS Integers
Min(n) == IF n > 20 THEN 20 ELSE n
Fib(n) == LET fib[k \in 0..Min(n)] == IF k < 2 THEN k ELSE fib[k - 1] + fib[k - 2] IN fib[Min(n)]
====
```

`SF.tla`:

```tla
---- MODULE SF ----
EXTENDS Integers
L == INSTANCE Lib
VARIABLE step
Init == step = 0
Next == step < 5 /\ step' = step + 1
Spec == Init /\ [][Next]_step /\ SF_(L!Fib(L!Fib(step + 10)))(FALSE)
P == <>TRUE
====
```

`SF.cfg`:

```text
SPECIFICATION Spec
PROPERTY P
```

```sh
systemd-run --user --scope -p MemoryMax=2G manyan -workers 1 -deadlock -config SF.cfg SF.tla
```

Manyan prints the following and is killed at the memory limit, exit 137, after 4 s:

```text
manyan version 0.32.3
Finished computing initial states: 1 distinct state generated.
```

`java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config SF.cfg SF` exits 0 within a
second, with a heap of 1 GB.

### Variants

Each row replaces `Spec`, `SF.cfg` or `Lib`. Manyan runs in a 2 GB memory scope with a 60 s
limit; the result is the same on `v0.27.0`, `v0.30.1`, `v0.31.0` and `7f00845`.

| Change | TLC | Manyan |
| --- | --- | --- |
| none | 0 | 137, memory limit |
| `WF_(L!Fib(L!Fib(step + 10)))(FALSE)` | 0 | 0 |
| `SF_(L!Fib(step + 20))(FALSE)`, one call | 0 | 0 |
| `Min` and `Fib` defined in `SF` and called without `L!` | 0 | 0 |
| `SF_step(L!Fib(L!Fib(step + 10)) = 0)`, the call in the action | 0 | 0 |
| `SF.cfg` without `PROPERTY P` | 0 | 0 |

## Expected behavior

Manyan should check the property within a bounded amount of memory and pass, as TLC does.

## Impact

In corpus115-manyan, 1 of the 38 Manyan runs killed at the 8,192 MB limit: `cf9afe12`, a run of
`SpecC |= PropC`, where TLC explores 21 distinct states in a second and reports a violation of
`PropC`, exit 13, also with `-lncheck final`. Its rewritten fairness
`FairnessC` is `SF_v(FALSE)` whose subscript applies `IntFibFun(IntFibFun(IntTriangleFun(step)))`
of `RecursionTLC` through the instance. The entry was reduced by replacing bracketed groups with
constants, with Manyan's memory kill as the predicate, then by hand.

## Resolution

Manyan fixed this in
[`b3e17740`](https://github.com/soasme/manyan/commit/b3e17740971bc176c01bab4106de054f877d3c2e),
"Under a prime, an argument read from the state is kept for the rest of that prime", released in
`v0.33.1`. Its parent `04467f7` still runs into the limits. `checkers/manyan` pins `v0.34.0`
(soasme/manyan `81f8aeaf296bb0081879da60eaa384fcaee1913e`).

Rechecked on 2026-12-23 with `v0.34.0`, built by `make manyan-build` on aarch64 Linux, against TLC
`7c00e6c` (tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16): the
reproduction and every variant row give TLC's exit status. So do `WF_v(A)` on a recursive operator
applied twice, and the application in the action. FuzzTLA `53997db1`.
