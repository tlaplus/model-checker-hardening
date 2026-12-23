# Test suite

!!! note
    [ADR 0037](../decisions/0037-test-suite.md) also proposes to maintain the suite during `fuzztla run` and to
    merge suites. Neither is implemented yet.

`fuzztla suite` selects a test suite from a corpus: small TLA<sup>+</sup> modules with the results that TLC gives
for them. The tests do not depend on the checker that the campaign ran, and need neither FuzzTLA nor the
corpus, so you can copy the directory into another project.

## 1. What is in it

```text
99tests/
  suite.yaml        versions of FuzzTLA and TLC, corpus, counts
  lib/              Apalache.tla, Variants.tla
  cbc6175d2b84/
    FuzzInput.tla
    FuzzInput.cfg
    test.yaml
```

The suite has passing tests, tests with a counterexample, and tests on which TLC reports an error.

## 2. Why a test is there

`test.yaml` gives the expected result and what the test covers:

```yaml
expected: {verdict: pass, distinctStates: 7}
why: "Smallest passing test that combines Apalache!ApaFoldSeqLeft with CHOOSE3; and 6 more"
coverage:
  - {verdict: pass, features: [Apalache!ApaFoldSeqLeft, CHOOSE3]}
  - {verdict: pass, features: [Apalache!ApaFoldSeqLeft, LEADS_TO]}
  # and 5 more
size: {nodes: 64, bytes: 20}
origin: {corpus: corpus118-tlx, digest: cbc6175d2b84..., generation: 217}
```

*Features* are the constructs that a module uses, named as in the
[corpus database](corpus-database.md#27-expr). Each item of `coverage` combines an outcome of TLC with
features, and the test is the smallest one with this combination:

- **a pair of features** in a module that TLC explored, separately for passes and counterexamples;
- **one feature** in a module that violates its invariant or property in an initial state
  (`phase: init`);
- **an error** of TLC, alone (`features: []`) and with each feature.

`origin` names the corpus entry, and for a mutant its parent and its oldest known ancestor, the `root`.

## 3. Selecting a suite

```sh
fuzztla suite --corpus corpus118-tlx                  # writes corpus118-tlx/99tests
fuzztla suite --corpus corpus118-tlx -o my-suite
```

| Option | Default | Meaning |
| --- | --- | --- |
| `--corpus DIR` | `corpus` | The corpus. Its technique must be `pbt`, and no run may use it at the time |
| `-o`, `--output DIR` | `99tests` in the corpus | Where to write the suite |
| `--witnesses N` | 1 | Tests to keep for each coverage item. 3 gives about twice as many tests as 1 |
| `--force` | | Replace an existing suite. Any other directory is refused |
| `--max-cpus N` | all | Threads that decode the entries |

Every module with a verdict from TLC takes part, except where TLC crashed. What the other checkers answered
does not matter. The command only reads the corpus entries, and the same entries always give the same suite.
Selecting from 240,000 entries takes about two minutes on 8 cores.

## 4. Running a test on another checker

Put the files of `lib/` beside the module, or on the checker's library path, and disable the check for
deadlocks, as FuzzTLA does. Then compare with `expected`.
`distinctStates` counts the states of a pass, and `traceLength` the transitions of a counterexample.

| `verdict` | Exit status of TLC |
| --- | --- |
| `pass` | 0 |
| `counterexample` | 12 or 13 |
| `fail`, `error: spec_eval` | 75 or 76; 255 for some errors, such as a number that TLC cannot represent |
| `fail`, `error: parse` | 150 or 151 |

TLC is the reference, but it is not always the only right answer. Read
[`conformance/`](https://github.com/tlaplus/model-checker-hardening/tree/main/conformance) before you report a
difference as a defect.
