# Counterexample replay

!!! note
    [ADR 0034](../decisions/0034-counterexample-replay.md) records the design and the probes
    it is based on.

When two checkers both report a counterexample, the aggregator counts that as agreement,
even if one of the traces is not a behavior of the specification. Counterexample replay
feeds every recorded trace back into the corpus as an input of its own. Every checker then
has to confirm that the trace is a behavior, including the checker that reported it.

## 1. Enabling replay

Replay is off by default, because it adds entries to every generation. To enable it, set
the following in the `[workflow]` table of `config.toml`:

```toml
[workflow]
replay = true
```

The following are configuration errors:

- replay in an `mt` corpus;
- replay together with a generic checker whose `errors = "nonzero"`.

## 2. What is replayed

With replay enabled, TLC, TLC-n and Apalache store a trace when they can capture one,
under `stages.<checker>.trace`. TLC and TLC-n keep only the first counterexample per run
and do not record an incomplete trace. Apalache needs a readable counterexample file.
After a generation settles, each recorded trace from its aggregated entries becomes
a `trace` candidate for the next generation. Equal traces from different checkers
become one entry. Replays come on top of `generation_size` and `workflow.max_entries`.
After the last generation, one generation of replays alone follows.

The run screen counts them apart. `Entries 90.5k/100k` counts the entries that
`max_entries` bounds, and `Replays 49.9k` counts the replays on top of them. The final
summary prints the same counts as `Entries (max_entries)` and `Replays`.

A `trace` entry checks a module that allows exactly the recorded behavior. Its invariant
fails in the last state exactly when that state is what the checker claimed:

| The checker reported | The last state must |
| --- | --- |
| a violation of `Inv` | violate `Inv` |
| a lasso, for a temporal property | equal the state the loop returns to |
| another finite violation | only be reachable |

Fairness and the property are not checked again. The parent entry compares the
checkers' verdicts, not whether they agree that this particular lasso violates the
property.

A generic checker checks every `trace` entry, but its own counterexamples are not
recorded.

## 3. Results

Every checker must report a counterexample of exactly the replayed length, or fail on a
partial term as it may on any input. Otherwise the `trace` entry moves to
`03aggregator-fail`:

- **A `pass`** means that the trace is not a behavior, or that its last state does not
  satisfy the claim. Either the checker that recorded the trace or the checker that
  passed is wrong.
- **A counterexample of another length,** or a disagreement between checkers, means the
  same.

A checker that failed on the parent entry may fail on its replay too: a trace of Apalache
can pass through a state where TLC cannot evaluate a partial term, such as a function
applied outside its domain. This is the parent's disagreement again.

Apalache may refute its own trace. A trace passing through a `CHOOSE` without a witness
does so when Apalache treated the `CHOOSE` as free in its search but fixes it in the
replay, where the trace's values assign the variables
([`apalache-bmc-024`](../../findings/apalache-bmc/apalache-bmc-024.md)). A sequence indexed
past its end does the same: Apalache's value is free when the index was computed, and fixed
when the replay assigns the index a literal
([`apalache-bmc-025`](../../findings/apalache-bmc/apalache-bmc-025.md)).

`fuzztla print` shows a `trace` entry's length, what its last state claims, the outcome it
predicts, and the replay module, which holds the recorded states as literals. The parent's
digest is in `gen.parent`, and its stage map says which checker recorded the trace. A
`trace` entry is never a parent for mutation, and the quality gate drops it.

## 4. Cost

Each replay is one path of at most `max_steps` transitions, so each check is short. But
every configured checker checks every replay, and a generation can add up to one replay
per recorded counterexample. A corpus in which most entries end in a counterexample nearly
doubles its checker work.
