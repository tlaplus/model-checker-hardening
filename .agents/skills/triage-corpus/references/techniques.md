# Metamorphic, graph and replay entries

These entries carry their own expected result, so a deviation needs no second checker, and the cause can
also be FuzzTLA: a rewrite rule, the prediction or the replay. `technique` in `config.toml` names the
technique of the campaign (`mt`, `gbt`, `pbt`); replays occur in any campaign that records traces.
`fuzztla print` without an output mode shows what is expected; `--spec` shows only the module.

## Metamorphic entries (`mt`)

The [manual](../../../../docs/manual/metamorphic-testing.md#4-triage) explains the steps: list the rules,
`fuzztla shrink`, then evaluate both sides of the rule that is left.

**`shrink`** only reduces a counterexample to the relation. It rejects an entry on which a side fails,
crashes or times out; reduce those as in the main steps. It locks the corpus and runs the checkers of
its configuration. If it stops with "workers exceeds maximum CPUs", or the campaign is still running,
give it a copy: `config.toml` with every `workers` lowered, `tla/`, `tools/`, and the other directories
of the corpus empty, `.work` included.

**Rule or checker.** Evaluate the two sides of the remaining rule as constants, on the values of the
counterexample, in more than one checker. If TLA+ makes them equal, it is a defect of the checker. If
not, fix the rule and say so in the report; it is not a finding. An operand without a defined value (a
`CHOOSE` without or with several witnesses, a partial function) makes a sound rule look wrong.

**Three runs.** An entry with a temporal property has `run1.cfg` for the relation, `run2.cfg` for the
original side and `run3.cfg` for the rewritten one. Probe them one at a time. A stored diagnostic names
the run that stopped: "in the property run SpecC |= PropC".

**What this oracle hides.** A campaign with one checker compares it with itself:

- A defect that affects both sides alike never shows. No violation does not mean that the checker is
  right.
- A failure is not a violation. The defect may be in `02*-fail`, `02*-crash` or `04quality-fail`, where
  a rule brought in an operand that the checker cannot evaluate (`manyan-033`). Rerun a sample on TLC.
- The rewritten side is larger. Check whether the original side has the problem too: if only the
  rewritten side times out, see [timeouts.md](timeouts.md).

Count the violations by the rule left after shrinking, not by the rules applied, which are many.

## Graph entries (`gbt`)

The graph predicts the verdict and the length of the trace
([manual](../../../../docs/manual/graph-based-testing.md#3-verdicts)). Compare `print`'s `expected:` line
with the verdict and `traceLength` of `print --envelope`.

- Checkers that agree with each other can both be wrong: this is what the graph is for.
- A pass on a reachable target means that some step on the path was not taken. Follow the shortest path
  and find the first node that the checker misses, by probing `Inv == pc /= n` for each node `n` on it.
- A trace of another length is a defect, except that TLC with several workers may report a longer one.
- With guards on the edges, evaluate the guard alone, as for a rewrite rule.

## Replay entries (`REPLAY`)

A replay runs a recorded counterexample as a module of its own
([manual](../../../../docs/manual/counterexample-replay.md#3-results)). Always read it together with its
parent (`gen.parent` in the envelope). Group the entries by who recorded the trace and who refutes it:

| Recorded by | Refuted by | Likely cause |
| --- | --- | --- |
| A | the checker that failed on the parent | the parent's disagreement again; attribute the parent |
| A | A itself | a value that A leaves open in the search and fixes in the replay (`apalache-bmc-024`, `-025`), a trace cut short (`tlc-024`), or a defect of the replay |
| A | B alone | a defect of A or B: check by hand whether each step is allowed |

If the replay module is rejected by the parser, or its trace is not the one that the checker printed, the
defect is in FuzzTLA.

## TLC against TLC with several workers

`FIRST_ERROR` is expected. For `STATE_COUNT`, a single rerun proves nothing: rerun with one worker and
many times with several ([manual](../../../../docs/manual/running.md#comparing-tlc-with-itself)). Compare
the sets of states with `-dump` to see which state is missing or wrong.
