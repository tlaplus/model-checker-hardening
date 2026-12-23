# 0037: A reusable test suite

**Authors:** Igor Konnov and Claude

**Status:** Phase 1 of the [plan](#plan) is implemented: `fuzztla suite` over a finished corpus. The pass
in `fuzztla run`, the `[suite]` table and merging are proposed.

**Date:** 2026-12-23

**Implementation.** Branch `igor/quality-gate`, package `workflow.suite`. On the 45,187 entries of the
[simulation](#evidence), the command selects the same 2,140 tests.

## Context

A campaign leaves a corpus: hundreds of thousands of byte arrays that only FuzzTLA can decode,
sorted by how two particular checkers answered. We want a second product, a small set of TLA+
modules with known results that other projects can run on their own checkers. The
[architecture](../architecture/fuzzing-workflows.md#11-general-architecture) reserves a "final test
suite" for it, which was never specified.

`04quality-pass` is not that suite. It is the parent pool of the mutator
([ADR 0010](0010-mutation.md), [ADR 0013](0013-behaviour-archive-and-operator-coverage.md)), and it
serves that purpose. We measured the 5,789 entries that corpus118-tlx keeps there:

- **No failing tests.** The gate drops every entry on which TLC reports an error.
- **Redundancy.** Of 2,516 entries kept for coverage alone, 71% added one feature, and 962 only a new
  number of occurrences. 28 large entries contain every pair of constructs that the pool contains, so
  the presence of a pair does not separate good tests from large ones.
- **Few families.** Five ancestors account for 65% of the entries.
- **No reasons.** The envelope records that an entry was kept, not why. For 1,710 entries the reason
  cannot be recovered from the corpus database, which has no temporal shapes.

## Decision

A new pass selects a test suite from a campaign. It runs beside the quality gate, which does not
change.

### 1. Every test shows what TLC does

The reference is TLC. The result of the checker under test takes no part in the selection and is
not stored in the suite, so the suite does not depend on the checker that the campaign ran.

A candidate is a `pbt` entry of kind `module` with a verdict from TLC other than a crash. It does not
matter whether the other checker agreed, failed or crashed, or what the quality gate decided. The pass
copies; entries stay where they are.

### 2. Coverage

A test covers *items*. An item is an outcome of TLC together with *features*, the constructs that the
evaluated code uses. They are those of
the `expr` table ([ADR 0009](0009-corpus-database.md)), which the report's pairwise coverage uses.

| Outcome of TLC | Coverage items |
| --- | --- |
| Pass, or a counterexample after the initial states, where an action changed the data (`dataActions ≥ 1`) | (verdict, *a*, *b*) for each pair of features |
| Counterexample in an initial state | (initial violation, *a*) for each feature |
| Error | the error, and (error, *a*) for each feature |
| Any other: `Init` without states, or only `step` changes | none, so never selected |

An *error* is TLC's failure code, its message without numbers and generated names, and the phase,
`init` or `explore`.

Pairs count only where TLC explored the module. A run that stops early leaves most of its code
unevaluated, so its features are combined with the outcome alone.

### 3. The smallest tests of each coverage item

The suite holds, for each item, the `witnesses` smallest candidates that cover it, by default 1.
Candidates are ordered by the number of evaluated nodes, then input bytes, then digest. A test may be
the smallest for many items. A test that is the smallest for none is not in the suite.

This rule has the properties we need:

- **It explains itself.** The recorded coverage of a test is the items for which it is a smallest witness.
- **It prefers readable tests.** A large module contains many pairs, but is rarely their smallest witness.
- **It does not depend on order.** The suite is a function of the set of candidates, so an
  interrupted run can offer an entry twice.
- **Suites merge exactly.** Selecting from two suites, using only their recorded coverage and sizes,
  gives the suite of both sets of candidates.

### 4. The suite is self-contained

The suite is the directory `99tests/` of the corpus:

```text
99tests/
  suite.yaml              versions of the format, FuzzTLA and TLC; corpus; witnesses; counts
  lib/                    Apalache.tla, Variants.tla
  <first 12 digits of the digest>/
    FuzzInput.tla
    FuzzInput.cfg
    test.yaml             expected result, coverage, origin
```

```yaml
expected: {verdict: fail, error: spec_eval, message: "Attempted to apply Head to the empty sequence."}
why: "Smallest test on which TLC reports \"Attempted to apply Head to the empty sequence\" before the first step; and 18 more"
coverage:
  - {error: spec_eval, message: Attempted to apply Head to the empty sequence, phase: init, features: []}
  - {error: spec_eval, message: Attempted to apply Head to the empty sequence, phase: init, features: [AND]}
  # and 17 more
size: {nodes: 59, bytes: 8}
origin: {corpus: corpus118-tlx, digest: ..., generation: 65, parent: ..., root: ...}
```

`expected` holds the verdict, the number of distinct states of a pass, the length of a counterexample,
and the class and message of an error. The message is the line of at most 80 characters that the corpus
records. `root` is the oldest ancestor that the corpus names. `why` is a sentence made from the first item, and `coverage`
is the complete list. The digest finds the entry in its corpus while that exists; nothing else in the
suite needs FuzzTLA or the corpus.

**Deviation from the architecture.** One directory replaces the proposed `99tests-pass`,
`99tests-fail` and `99tests-crash`. Those sort tests by the agreement of two checkers, which means
nothing to a third one. The expected verdict is a field instead. The figure and §1.1 of the architecture
document show the new directory.

### 5. When the pass runs

- **During `fuzztla run`**, after the quality gate has settled a generation. The suite read back from
  `99tests/` and the entries of the generation are the candidates. A test that a smaller one displaces
  is deleted. A restart repeats the pass for the last generation, which changes nothing.
- **On demand**, `fuzztla suite` selects from finished corpora and merges suites.

Both call one selection, a pure function over (size, coverage), in a new package `workflow.suite`. It
needs no new dependency between the top-level packages. The pass is not a `CorpusStage`: it records no
verdict and moves no entry.

### Configuration

| Key of `[suite]` | Default | Meaning |
| --- | ---: | --- |
| `enabled` | `true` | Whether `run` maintains `99tests/` |
| `witnesses` | 1 | Tests kept per coverage item |

## Evidence

We simulated the rule on 45,187 entries of corpus118-tlx: all of `04quality-pass`, a random 36,000 of
`04quality-fail`, and every entry on which tlx crashed or deviated and TLC did not crash.

| `witnesses` | Tests | Pass | Counterexample | Error | Median nodes | 90% below |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 1 | 2,140 | 655 | 582 | 903 | 106 | 799 |
| 2 | 3,541 | 1,090 | 1,007 | 1,444 | 111 | – |
| 3 | 4,672 | 1,424 | 1,343 | 1,905 | 116 | – |

- **Size.** The median candidate has 449 nodes. The largest test has 7,996, since some items have only
  large witnesses.
- **Coverage.** The suite covers what the candidates cover: 2,920 of the 2,926 pairs of the 77 constructs
  in explored modules, and 52 kinds of errors.
- **Sources.** 1,698 of the 2,140 tests come from `04quality-fail`, 324 from `04quality-pass`. Selecting from
  the gate's choice alone would lose most of the suite.
- **Families.** The tests come from 1,046 ancestors, and the largest family has 419 tests.
- **Growth.** 5,000, 10,000, 20,000 and 45,187 candidates give 1,149, 1,430, 1,755 and 2,140 tests. The suite
  grows slowly and does not stop growing.
- **The whole corpus.** `fuzztla suite` selects 3,075 tests from all 242,273 candidates: 874 passes, 810
  counterexamples and 1,391 errors. It takes 107 s and 1.7 GB of memory on 8 cores.
- **Merging.** Splitting the candidates in two, selecting from each part and merging by the recorded coverage
  gave the suite of the whole, for one and for three witnesses.

## Alternatives considered

- **A stricter quality gate.** It would remove parents that mutation needs, and still have no failing tests.
- **A greedy minimal cover.** 28 tests cover all pairs of the pool, but they are its largest modules. The result
  depends on the whole set, so it cannot be merged or maintained during a run.
- **Coverage of nested constructs**, the edges of ADR 0013. They relate constructs that interact, while a pair may
  occur in distant code. In the simulation they raised a suite of 1,981 tests to 3,744. They can be
  added later as another kind of item.
- **Selecting by the defects a test finds.** This ties the suite to the checkers at hand. Tests that are known to
  find defects have a home already, [`regression-tests/`](0036-regression-tests.md).
- **Marking entries on which the checker under test deviated.** The same objection holds. They are ordinary
  candidates, with TLC's result as the expected one.
- **A limit per family.** It would make the result depend on lineage, which a merged suite cannot compare.
  `witnesses` is the simpler control.

## Consequences

- A campaign with any checker yields tests for all of them.
- The gate's own reasons stay unrecorded. The suite answers why a test is there; the pool needs no answer.
- **TLC can be wrong.** An expected result may record a defect of TLC. Admission quarantines the known ones
  ([ADR 0006](0006-known-defect-signatures.md)), and `suite.yaml` names the version of TLC.
- **Some results are TLC's choice.** Where TLA+ leaves a result open, such as the witness of `CHOOSE`, or TLC
  imposes a restriction, another checker may differ and be right. [`conformance/`](../../conformance/README.md)
  lists the known cases. The suite does not mark them.
- **Presence is not evaluation.** A construct counts if it is reachable from the checked definitions, even in a
  branch that TLC never takes. Preferring small tests limits this but does not exclude it.
- The pass replays every entry of a generation that has a verdict from TLC, about 3 ms of CPU each, so about
  3 s for 1,000 entries.
- `mt`, `gbt` and replayed entries are left out: their modules encode an oracle of FuzzTLA. Suites of
  different versions of TLC do not merge, since their expected results may differ.
- A corpus whose modules instantiate libraries of `generator.classpath` is refused: the suite would have to
  carry them.

## Plan

1. The selection and `fuzztla suite` over a finished corpus. *Implemented.*
2. The pass in `fuzztla run`.
3. Merging of suites, and a section on the suite in the campaign report: pairs, errors and their tests.
