---
state: open
labels: [ttla]
---

# ttla checks a property quantified over an empty or constant set, which TLC rejects as a tautology or as trivially false

## Summary

TLC expands a property `\A q \in S : P` whose bound `S` it considers constant into the
conjunction of `P` over the elements of `S`, before it computes any state. An empty bound gives
an empty conjunction, which TLC rejects with "Temporal formula is a tautology (its negation is
unsatisfiable)." and exit 77; a conjunct equal to `FALSE` makes it exit 151 with "The spec is
trivially false because FALSE is false.". ttla checks such a property on the behaviors: it
passes the empty quantification and reports a violation of the other. ttla rejects a tautology
such as `[](x > 5) => TRUE` with exit 77, and a constant `\A q \in {1, 2} : FALSE` with exit
151, as TLC does.

Observed with ttla `a4fd43b` (voiys/tiger-tla `a4fd43b011305afabdc19df20d3a16766910273b`,
v0.10.1, 2026-12-10) in corpus105-ttla, run with `-workers 1 -deadlock`, as the x86-64 binary of
the campaign and as the aarch64 build of `make ttla-build`. The head of `main`, `402143f`
(2026-12-10), changes only documentation, benchmarks, packaging and the agent skill text. The
reference is TLC `308bdb6` (tlaplus/tlaplus `308bdb6df1b3f4e3cea97d274c9624d41c70d884`,
tla2tools 2026-12-11) on OpenJDK 25.0.5.1. Apalache (`0.63.0`, `67b8ec69`) is not involved.
FuzzTLA `af44a4bc`. No issue of voiys/tiger-tla covers it on 2026-12-11.

## Reproduction

`EmptyForall.tla`:

```tla
---- MODULE EmptyForall ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == \A q \in {} : x > 5
====
```

`EmptyForall.cfg`:

```text
SPECIFICATION Spec
PROPERTY Prop
```

```sh
ttla -workers 1 -deadlock -config EmptyForall.cfg EmptyForall.tla
```

ttla exits 0 after 3 states. `java -cp tla2tools.jar tlc2.TLC -workers 1 -deadlock -config
EmptyForall.cfg EmptyForall` exits 77:

```text
Error: Temporal formula is a tautology (its negation is unsatisfiable).
```

### Variants

Each row is the body of `Prop ==` in the module above.

| `Prop` | TLC | ttla |
| --- | --- | --- |
| `\A q \in {} : x > 5` | 77, tautology | 0 |
| `\A q \in {} : []FALSE` | 77, tautology | 0 |
| `\A q \in <<{1, 2}, [t \in {1} \|-> x]>>[1] : FALSE` | 151, trivially false | 13, violated |
| `\A q \in {1, 2} : FALSE` | 151, equal to `FALSE` | 151, equal to `FALSE` |
| `[](x > 5) => TRUE` | 77, tautology | 77, tautology |
| `\A q \in {x} : FALSE` | 13, violated | 13, violated |

The third row shows that TLC's notion of a constant bound follows SANY's level, not the
variables that the bound's value depends on.

## Expected behavior

ttla should reject these properties with TLC's messages and exit statuses, or document that it
checks them where TLC rejects the configuration.

## Impact

In corpus105-ttla, 28 of the 437 aggregator deviations: 18 tautologies, on which ttla passes
(14) or reports a violation of the invariant (4), and 10 trivially false properties, on which
ttla reports a violation. The empty bounds are generated as `{}` or as an expression that
evaluates to the empty set, such as a `VariantFilter` with a tag that no element has. An
example is `2485d22d`, `Prop == \A q7 \in {} : []q7`. [`irontla-006`](../irontla/irontla-006.md)
and [`tlx-005`](../tlx/tlx-005.md) are the IronTLA and tlx counterparts.
