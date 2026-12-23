# Test suite

!!! note
    This page describes a proposal, [ADR 0037](../decisions/0037-test-suite.md). It is not implemented yet.

A campaign collects a test suite in `99tests/`: small TLA<sup>+</sup> modules with the results that TLC gives
for them. The tests do not depend on the checker that the campaign ran, and need neither FuzzTLA nor the
corpus, so you can copy the directory into another project.

## 1. What is in it

```text
99tests/
  suite.yaml        versions of FuzzTLA and TLC, number of tests
  lib/              Apalache.tla, Variants.tla
  cbc6175d2b84/
    FuzzInput.tla
    FuzzInput.cfg
    test.yaml
```

The suite has passing tests, tests with a counterexample, and tests on which TLC reports an error.

## 2. Why a test is there

`test.yaml` gives the expected result and the reasons:

```yaml
expected: {verdict: pass, distinctStates: 7}
why: Smallest passing test that combines CHOOSE3 with LetInEx, and 6 more
reasons:
  - {verdict: pass, pair: [CHOOSE3, LetInEx]}
  - {verdict: pass, pair: [CHOOSE3, SET_IN]}
  - {verdict: pass, pair: [CHOOSE3, LEADS_TO]}
  # and 4 more
```

Every test is the smallest one that shows some *feature*:

- **a pair of constructs** in a module that TLC explored, separately for passes and counterexamples;
- **a construct** in a module that violates its invariant or property in an initial state;
- **an error** of TLC, alone and with each construct.

Constructs have the names of the [corpus database](corpus-database.md#27-expr). A test that is no longer the
smallest for any feature is removed.

## 3. Collecting

`fuzztla run` updates `99tests/` after each generation:

```toml
[suite]
enabled = true
witnesses = 1    # tests kept per feature
```

`witnesses = 3` keeps the three smallest tests of each feature, for about twice as many tests. To select from
finished corpora, or to merge suites:

```sh
fuzztla suite --corpus corpus118-tlx -o my-suite
fuzztla suite --merge corpus1/99tests --merge corpus2/99tests -o my-suite
```

Suites merge only if they were made with the same version of TLC.

## 4. Running a test on another checker

Put the files of `lib/` beside the module, or on the checker's library path, and disable the check for
deadlocks, as FuzzTLA does. Then compare with `expected`:

| `verdict` | Exit status of TLC |
| --- | --- |
| `pass` | 0 |
| `counterexample` | 12 or 13 |
| `fail`, `error: spec_eval` | 75 or 76 |
| `fail`, `error: parse` | 150 or 151 |

TLC is the reference, but it is not always the only right answer. Read
[`conformance/`](https://github.com/tlaplus/model-checker-hardening/tree/main/conformance) before you report a
difference as a defect.
