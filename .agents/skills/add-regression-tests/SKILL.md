---
name: add-regression-tests
description: Add FuzzTLA regression tests for findings, run the regression suite, and explain or update changed results. Use when asked to add tests for a finding, to run regression-tests, to look into a result that differs from its record, or to move the pin of a checker and close the findings that it fixes.
---

# Regression tests

The [manual](../../../docs/manual/regression-tests.md) defines the layout, the commands and `test.yaml`.
This skill adds what goes wrong in practice. Commands are run from the repository root.

Read the state of the suite with `python3 script/regression.py --summary`, not from the test files.
Do not push or open a pull request unless the user asks for it.

## Before recording

`regression-tests/checkers.yaml` holds one revision per checker for all results. Compare it with
`python3 script/regression.py --list`. If the staged build of a checker differs, either stage the
recorded revision, or record all tests of that checker, not only the new ones.

## Add the tests of a finding

1. Write a test for the reproduction and for each row of `### Variants`
   ([manual](../../../docs/manual/regression-tests.md#6-adding-a-test)). Quote a `description` that
   contains `: ` or starts with `[`, `{` or a backslash.
2. Make the model finite and small. If the finding's module has infinitely many states, add a bound and
   say so in a comment. A checker that only runs into a limit tests nothing.
3. Run `--duplicates`. Merge a repeated test into the existing one through `also`.
4. Run `--test '<finding>-*' --record`, then the same command without `--record` once more. The results
   must be the same.
5. Read every line of the new `test.yaml` files. TLC's exit status must be the one in the finding, and
   the finding's own checker must be listed under `violations`, unless the finding is closed or only
   its message differs. A violation of another checker is a lead: see `cross-check-findings`.
6. Update the number of tests in `regression-tests/README.md`.

An exit status of 124 (timeout) or 137 (memory limit) is only right if it is the defect. When TLC itself
needs longer than the limit, set `timeout` in `test.yaml`: its timeout would become the reference and
mark every correct checker as a violation.

## Explain a changed result

1. Run the test alone, with `--jobs 1`, and compare the revision with `checkers.yaml`.
2. If it is 124 or 137 on either side, compare the time and memory with the limits. Fix a test whose
   result depends on the load, instead of recording it again.
3. Otherwise read the checker's message with `--probe`. A change of behavior belongs in a finding: a new
   one, or an update of an old one.

Do not record a change that has no explanation.

## Move the pin of a checker

1. Update the submodule `checkers/<checker>`, run `make <checker>-build`, and record all its tests:
   `--checker <checker> --record`.
2. Read `git diff regression-tests/` for new violations, which are regressions of the checker.
3. `--summary` flags open findings without a violation. Before closing one, probe variants that the
   finding does not list: passing the recorded tests often means a partial fix. Close it with a
   `## Resolution` section that names the fixing commit. Keep a partly fixed finding open, say what
   remains, and add a test for that.
4. Update the preset's comments in `generic/`, the table of findings in `README.md`, and
   `docs/manual/generic-checker.md` if options changed.

## Checks

```sh
python3 script/regression.py --duplicates
python3 -m unittest discover -s script -p 'test_*.py'
```

A full run takes many minutes; split it into disjoint `--test` lists that run at the same time, with few
jobs each, since a single run may use 8 GB.
