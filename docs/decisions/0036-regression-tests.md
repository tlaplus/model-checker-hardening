# 0036: A regression suite from the findings

**Authors:** Igor Konnov and Claude

**Status:** Implemented

**Date:** 2026-12-18

**Implementation.** Branch `regression-tests`. The suite was extracted from the findings on
`main` at `ebce4a11` and recorded with the checkers pinned in `checkers/` and TLC `7c00e6c`.

## Context

Every finding in [`findings/`](../../findings/) has a reproduction, a small module and
configuration on which a checker and TLC disagree, and most have a table of variants, rows that
change one definition of the reproduction. These modules are the most valuable inputs the project
has: each one separates a checker from TLC. They live only in Markdown. To rerun one, a reader
copies the module out, applies a row's change by hand and runs the checker.

The [cross-check of the generic checkers](../reports/cross-check-generic-checkers.md) ran the
reproductions of all findings on every TLC-compatible checker and found 31 more defects, each the
shape of another checker's finding. It also showed what a by-hand cross-check costs: extracting,
running and attributing 112 reproductions on eight tools took a day, and a new checker version
needs the same again.

## Decision

### 1. A test is a directory

A test is a directory `regression-tests/<area>/<finding>-<variant>/`, where `<area>` is the
finding's directory under `findings/`. It holds the TLA+ modules and the configuration that the
run needs, and a `test.yaml`:
- `<finding>-repro` is the finding's reproduction, as written; a finding with two reproduction
  modules has `-repro` and `-repro2`.
- `<finding>-v<n>` is row `n` of the finding's `### Variants` section, counted over all its tables
  in document order. A row that could not be extracted (section 6), or whose inputs another test
  already has (section 8), leaves a gap in the numbers, so `v<n>` always names the same row.

The module keeps the name it has in the finding. The modules that FuzzTLA puts beside every
generated module, `Apalache.tla`, `Variants.tla` and `RecursionTLC.tla`, are not copied into the
tests; the runner supplies them from `src/main/resources/tla2sany/StandardModules` and
`libraries/recursion`, as the generic stage does ([ADR 0033](0033-generic-checker.md)).

### 2. `test.yaml` records the expected outcome per checker

```yaml
finding: tlx-006
variant: v2
description: '[](FALSE ~> (<<TRUE>>[x] = TRUE))'
module: FalseLeadsTo
config: FalseLeadsTo.cfg
exit: {tlc: 0, everystate: 0, irontla: 75, manyan: 0, tla-rs: 1, tlx: 0, ttla: 0, warpspec: 0}
violations: [irontla, tla-rs]
```

`description` is the row's input cells, or "The reproduction of `<finding>`". `also` lists, as
`<finding>-<variant>`, the other finding variants that have the same inputs (section 8). An
optional `timeout` overrides the runner's limit for a test that needs longer. `exit` holds each
checker's exit status, and `violations` the checkers whose exit status differs from TLC's. A run
that times out records exit 124, and one killed by the memory limit 137. The finding's document
is `findings/<area>/<finding>.md`, with `<area>` the test's parent directory.

The revisions the results were recorded with are kept once, in `regression-tests/checkers.yaml`,
not in every test: every result of a checker comes from the same revision. The format is compact
because the suite is read by people and by AI agents alike; written out in full, with a revision
per result, the 763 `test.yaml` files took about 138,000 tokens, and compact about 49,000.

### 3. A conformance violation is a different outcome from TLC

TLC is the reference, as in the campaigns. A checker violates conformance on a test when its exit
status differs from TLC's on the same test. The comparison uses FuzzTLA's failure classes: 75 and
76 are one class (an evaluation error; TLC exits 76 for one in an invariant), and 150 and 151 are
one (a parse or semantic error). A preset with `errors = "nonzero"` (ADR 0033 §7) compares only
whether the tool exits 0, as its campaigns do.

TLC has no `violation`: where a test documents a defect of TLC itself, as the tests of
`findings/TLC` do, the recorded TLC exit status is the evidence, and a change of it is a change of
TLC.

### 4. The checkers are TLC and the TLC-compatible presets

The runner runs TLC and every preset in `generic/` that follows TLC and has no `prepare` phase,
with the preset's executable, arguments and `config_lines`. Today these are Manyan, tlx, ttla,
everystate, IronTLA, tla-rs and WarpSpec; `warpspec-gpu` needs a GPU and `manyan-symbolic`
follows Apalache. A new preset joins the suite without a change to the runner.

The executables are the ones `make <checker>-build` stages in `target/checkers/<checker>/`, at
the revisions pinned in `checkers/`, and the runner reads the revision from their `VERSION` file.
TLC is the staged `target/tla2tools.jar`; `make package` stages `mailapi.jar` and `gson.jar`
beside it, which TLC's `main` needs when it runs as a process.

### 5. The runner compares with the record and can rewrite it

`script/regression.py` runs the selected tests on the selected checkers, each run in a fresh
directory with a time limit (120 s by default) and a memory limit through a systemd user scope
(8 GB by default), as the generic stage limits its checker (ADR 0033 §9). It runs TLC first, when
selected, and computes `violation` against TLC's fresh exit status; otherwise against the recorded
one. It prints one line per run and exits 1 when a result differs from `test.yaml`, so a checker
update that fixes or reintroduces a defect shows as a changed line. With `--record` it writes the
results into `test.yaml` and the checkers' revisions into `checkers.yaml` instead; recording a
checker at a new revision on only some tests draws a warning, since `checkers.yaml` then no longer
holds for every result. `--summary` reads the records without running anything: the violations
per checker, and per finding the number of variants and the checkers that violate on them, with a
flag where the finding's own checker disagrees with its state, an open finding without a violation
or a closed one with a violation. It takes about 3,000 tokens for the whole suite.

### 6. Extraction validates every variant against TLC

The tests were extracted once, by a script that is not part of the repository:
- A reproduction is every `tla` block of the `## Reproduction` section, with the configuration
  block that follows a `Name.cfg` mention. Nine older findings describe their configuration in
  prose; their configuration was written from it.
- A variant row is materialized by replacing or adding, in the first reproduction module, the
  definitions its input cells give: a cell `Name == body` sets `Name`, and a bare expression sets
  the definition that the column header or the table's caption names. Helper definitions and
  abbreviations that the caption introduces (`V` stands for ...), and the standard modules whose
  operators the row uses, are added.
- A row is kept only if TLC's exit status on it matches the row's TLC column, or the caption's "TLC
  exits N on every row". This catches a wrong substitution, and a row whose documented TLC result
  no longer holds.

Of 973 variant rows in 137 findings, 835 became tests. 121 rows describe their change in prose
(adding a variable, changing a column the table does not name, a configuration option), and 17
did not reproduce their TLC column. A test for a later finding is added by hand: copy the modules,
write `test.yaml` without `exit` and `violations`, check it with `--duplicates`, and run the runner with
`--record`.

### 7. Scope

The suite holds the findings of TLC, SANY, `tlc-performance` and the seven TLC-compatible
checkers: 177 findings, 1,015 reproductions and variant rows in 763 tests; `manyan-002`, a module without a specification checked
with `-lint`, has none. The Apalache findings are out of scope: they run typed modules
with `--length` bounds or Apalache's JSON IR, and Apalache's outcome is not TLC's exit status.

### 8. One test per input

The cross-check findings repeat the reproductions and rows of the findings they share a defect
with, and a finding's first variant row is often its reproduction. Tests with the same inputs are
one test. Two tests have the same inputs when their files are equal after the module's name, blank
lines, trailing spaces, the order of configuration lines and `CHECK_DEADLOCK FALSE` are set aside;
`script/regression.py --duplicates` lists such groups. The test that stays is the one of the
finding committed first, its reproduction before its rows, and the others become entries
`<finding>-<variant>` of its `also` list. Of the 1,015 extracted tests, 252 were merged into 160
others, whose recorded results agreed on every checker. A unit test of the runner fails when the
suite has a duplicate.

## Consequences

- A checker release is checked against every finding in one command, and the diff of the
  `test.yaml` files after `--record` shows which defects it fixed or introduced.
- A finding's state (`open`, `closed`) can be read off the suite: a closed finding whose tests
  still show a violation on its checker is reopened, or its document is wrong.
- The suite records exit statuses, not messages or counterexamples. A checker that reports a
  different error with TLC's exit status conforms. The findings remain the place for the details.
- The tests are copies. A finding edited after extraction does not update its tests.
- Timeouts (124) and memory kills (137) depend on the machine and the limits. The records were
  made on an 8-CPU aarch64 Linux host with the default limits, 120 s and 8 GB.
