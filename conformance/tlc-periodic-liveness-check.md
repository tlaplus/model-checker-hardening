# TLC's periodic liveness check can report a violation before an evaluation error

Observed in corpus115-manyan, an `mt` campaign that runs Manyan alone, when its crashes were
rerun on TLC. In 9 of the 6,806 rerun Manyan crashes, Manyan stops on an evaluation error that
breadth-first search reaches, and TLC either reports a violation of the property, exit 13 (5
runs), or does not finish in 120 s (4 runs). With `-lncheck final`, TLC reports Manyan's error
in all 9.

TLC checks liveness on the partial state graph while the search runs.
`AbstractChecker.runTLC` waits 3 s, then calls `ModelChecker.doPeriodicWork`, which checks the
temporal properties on the graph built so far if it grew by more than 10% since the last check.
After that, it calls `doPeriodicWork` every 60 s (`TLCGlobals.progressInterval`). A behavior
that violates the property on the partial graph stops TLC with exit 13, even if a later state
would have stopped the search with an evaluation error. Which result TLC reports therefore
depends on how far the search got in 3 s, which depends on the host's speed and load. With
`-lncheck final`, TLC checks liveness only after the search, and the error comes first.

Manyan checks liveness after the search and reports the error, as TLC with `-lncheck final`
does. The same property and error in a module that TLC explores in less than 3 s give the error
in both tools. A checker cannot match TLC's default on these modules without reproducing its
timing, so the difference is not a finding against the checker. Note also that the periodic check
can take TLC much longer than the search: 4 of the 9 runs that time out by default finish with
`-lncheck final` within the 300 s limit.

Observed with Manyan `v0.30.1` (soasme/manyan `2b31769dbc86ae6edd67c404c53195c6cbb8441a`) and
unchanged at `7f00845164cbf26ad6257133ddcd0467dd48853f` (0.32.3), against TLC `7c00e6c`
(tlaplus/tlaplus `7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16) on OpenJDK
25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) did not run. FuzzTLA `1c287b17`.

## Representative MWE

```tla
---- MODULE P2 ----
EXTENDS Integers
VARIABLE x
Slow == ~\E a, b, c, d, e, f, g \in 1 .. 6 : a + b + c + d + e + f + g = x + 100
Init == x = 0
Next == /\ x < 40
        /\ Slow
        /\ x' = IF x = 39 THEN CHOOSE n \in {} : TRUE ELSE x + 1
Spec == Init /\ [][Next]_x
Prop == <>(x = 99)
====
```

`Slow` holds in every state and costs about 0.1 s per state in TLC. With `SPECIFICATION Spec`
and `PROPERTY Prop`, `java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config P2.cfg P2`
exits 13 after 6 s on the host of this report:

```text
Finished computing initial states: 1 distinct state generated at 2026-12-21 19:11:23.
Checking temporal properties for the current state space with 34 total distinct states at (2026-12-21 19:11:26)
Error: Temporal property Prop was violated.
```

With `-lncheck final`, TLC explores all 40 states and exits 75:

```text
Error: TLC threw an unexpected exception.
This was probably caused by an error in the spec or model.
See the User Output or TLC Console for clues to what happened.
The exception was a java.lang.RuntimeException
: Attempted to compute the value of an expression of form
CHOOSE x \in S: P, but no element of S satisfied P.
line 8, col 32 to line 8, col 53 of module P2
```

Manyan exits 75 with the same message. With six quantified variables in `Slow` instead of
seven, TLC finishes the search in about 2 s and exits 75 by default too.

## Corpus entries

| Run | Entries | Manyan, TLC `-lncheck final` | TLC by default |
| --- | --- | --- | --- |
| `Spec \|= Prop` | `489b313d`, `6f23178f`, `82cfb94c` | 255, overflow | 13; `82cfb94c` 255 when rerun alone |
| `SpecC \|= PropC` | `ef2ccc7e`, `1d7b6964` | 255, `SubSeq` or `\div` | 13 |
| `Spec \|= Prop`, `SpecC \|= PropC` | `f9122ae3`, `83fccffc`, `9029f5fe`, `fbf1efcf` | 255 | no result in 120 s |

Rerun alone three times on an idle host, `489b313d`, `6f23178f` and `ef2ccc7e` exit 13 each time.
The number of distinct states at the periodic check changes between runs (5 or 6 for
`6f23178f`), and `82cfb94c` exits 255 when rerun alone and 13 under the load of the bulk rerun.
