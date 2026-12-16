# Exploration metrics

Two checkers agreeing on a verdict says little when neither of them explored
anything. Most agreeing pairs in current corpora are like that: TLC finds no
initial state, the invariant fails in the initial state, or both checkers stop
on an evaluation error before a state exists. Exploration metrics record *how
much* a checker explored to reach its verdict. The
[quality gate](mutation.md) uses them to keep only agreements that
exercise the checkers.

TLC measures its search; Apalache records the length of a readable counterexample.
A compatible [generic checker](generic-checker.md#4-results) can also report its
state count. The checkers' own verdicts do not depend on these metrics. The
aggregator compares `distinctStates` for any checkers that report it after a
completed search ([verdicts](corpus.md#verdicts)).

## 1. Where metrics are stored

When a checker records metrics, they go into a `metrics` map under its stage record:

```cbor
{
  "kind": "module",
  "input": h'…',
  "stages": {
    "tlc": {
      "verdict": "counterexample",
      "startTime": 1(1789459200),
      "endTime": 1(1789459202),
      "metrics": {
        "phase": "explore",
        "initStates": 1,
        "distinctStates": 4,
        "generatedStates": 7,
        "projectedStates": 3,
        "depth": 3,
        "projectedDepth": 2,
        "actions": 2,
        "actionsFired": 2,
        "actionsDiscovering": 1,
        "dataActions": 1,
        "maxStateNodes": 9,
        "maxCardinality": 3,
        "maxNesting": 2,
        "traceLength": 3
      }
    },
    "apalache": {
      "verdict": "counterexample",
      "startTime": 1(1789459202),
      "endTime": 1(1789459205),
      "metrics": { "traceLength": 3 }
    }
  }
}
```

Fields appear in the order of the tables in section 2, with `saturated` last. A count the checker did
not measure is absent; for example, `actions` is absent when TLC stops before
model checking starts. `saturated` appears only when it is true.

A `crash` verdict has no metrics. On `fail` and `counterexample`, TLC's counts
cover what it had explored when it stopped. The aggregator preserves the checker
records in `03aggregator-pass` and `03aggregator-fail`.

## 2. Metric reference

### 2.1. TLC

| Field | Meaning |
| --- | --- |
| `phase` | How far TLC got: `complete` if the search finished, otherwise `init` if it stopped before its initial states were complete and `explore` if it stopped afterwards. |
| `initStates` | Distinct initial states. |
| `distinctStates` | Distinct reachable states, initial states included. |
| `generatedStates` | Initial states plus transitions, including transitions to states already found. |
| `projectedStates` | Distinct states after removing the control variables: `step`, the step counter of a generated module, and `pc`, the current node of a graph entry ([ADR 0024](../decisions/0024-graph-action-coverage.md)). In an `expr` entry, equal to `distinctStates`. |
| `depth` | Length of the longest shortest path from an initial state to a found state. |
| `projectedDepth` | The largest depth at which a new projected state appeared. |
| `actions` | Sub-actions TLC split `Next` into, including the skeleton's `UNCHANGED` disjunct. |
| `actionsFired` | Disjuncts of `Next`, by source location, that produced at least one transition. |
| `actionsDiscovering` | Disjuncts of `Next`, by source location, that produced at least one new state. |
| `dataActions` | Disjuncts of `Next`, by source location, that produced at least one new projected state: values of the data variables not seen before. In a graph entry, a disjunct is an edge. |
| `maxStateNodes` | Largest state by value node count: every scalar, collection, record, tuple and function node counts one. |
| `maxCardinality` | Largest set, sequence, tuple, record or function domain in any state. |
| `maxNesting` | Deepest value nesting in any state. A scalar variable has nesting 0. |
| `saturated` | `true` if a state exceeded the node cap of the size walk. The three size fields are then lower bounds. |
| `traceLength` | Transitions in TLC's counterexample. A liveness trace counts its closing stuttering step or step back to an earlier state. A violation in an initial state has length 0. Present only for `counterexample`. |

### 2.2. Apalache

| Field | Meaning |
| --- | --- |
| `traceLength` | States in `violation1.itf.json` minus one. Present only for `counterexample`, and absent if Apalache wrote no readable trace. |

### 2.3. Generic checker

| Field | Meaning |
| --- | --- |
| `phase` | `complete`, present only for a `tlc`-compatible tool that passes and prints TLC's statistics line with no state left on the queue ([ADR 0033](../decisions/0033-generic-checker.md) §5). |
| `generatedStates` | The `N` of the tool's last `N states generated, M distinct states found, 0 states left on queue.` line. |
| `distinctStates` | The `M` of that line. |
| `depth` | `max(0, D - 1)` from the tool's last `The depth of the complete state graph search is D.` line, matching TLC's 0-based depth (initial states at depth 0). Absent if the tool prints no depth line. |

## 3. Reading metrics

`fuzztla print --envelope` lists the metrics under each stage, one field per
line:

```text
stages:
  tlc:
    verdict: counterexample
    startTime: 2026-09-15T08:00:00Z
    endTime: 2026-09-15T08:00:02Z (duration: 2s)
    metrics:
      phase: explore
      initStates: 1
      distinctStates: 4
      generatedStates: 7
      projectedStates: 3
      depth: 3
      projectedDepth: 2
      actions: 2
      actionsFired: 2
      actionsDiscovering: 1
      dataActions: 1
      maxStateNodes: 9
      maxCardinality: 3
      maxNesting: 2
      traceLength: 3
```

## 4. Recognizing shallow entries

These patterns show that an agreement does not exercise the model checkers.
[ADR 0008](../decisions/0008-exploration-metrics.md) estimates that 99.6% of
the agreeing entries of corpus22 match at least one of them.

| Pattern | Metrics | What happened |
| --- | --- | --- |
| Vacuous pass | verdict `pass`, `initStates: 0` | `Init` is unsatisfiable. TLC checks nothing and passes. |
| Initial-state violation | verdict `counterexample`, `phase: init` | `Inv` or `Prop` fails on an initial state. `Next` is never evaluated. |
| Early failure | verdict `fail`, `phase: init` | TLC fails before its initial states are complete. `Next` is never evaluated. |
| No discovering action | `actionsDiscovering: 0` | No disjunct of `Next` reaches a new state. |
| Counter-only progress | `projectedStates` at most 1 | Only the control variables change: `step`, and `pc` in a graph entry. Every data variable keeps its initial value. |

The [quality gate](mutation.md#3-what-the-gate-keeps) uses TLC's metrics to rank
entries for mutation. The graph and replay oracles may also use `traceLength` to
check a counterexample against the expected result.

## 5. Limits

- Metrics come from one TLC run with the stage's settings. They describe the
  bounded state graph that `max_steps` allows, not the specification in general.
- The TLC metrics add a callback per transition and a bounded value walk per new
  state. ADR 0008 measured no difference on corpus entries and about 15% on a
  module with 1.7 million transitions.
- Apalache reports no state counts. It explores symbolic executions of fixed
  length, so `traceLength` is its only comparable metric.

## Background

[ADR 0008](../decisions/0008-exploration-metrics.md) records the design and the
calibration measurements behind it. Entries checked before this feature have no
metrics.
