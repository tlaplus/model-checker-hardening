# Regression tests

!!! note
    [ADR 0036](../decisions/0036-regression-tests.md) records the design.

The directory `regression-tests/` holds one test per reproduction and per variant row of the
findings of TLC and the TLC-compatible checkers. Each test records, per checker, the exit status
and whether it differs from TLC's, a conformance violation. `script/regression.py` runs the tests
against one checker or all of them and reports what changed.

## 1. Layout

```
regression-tests/
  tlx/
    tlx-006-repro/        the reproduction of findings/tlx/tlx-006.md
      FalseLeadsTo.tla
      FalseLeadsTo.cfg
      test.yaml
    tlx-006-v2/           row 2 of its ### Variants section
      ...
```

`test.yaml` names the finding, the variant, the module and the configuration, lists under `also`
the other finding variants with the same inputs, and records the results:

```yaml
finding: tlx-006
source: findings/tlx/tlx-006.md
variant: repro
description: The reproduction of tlx-006
module: FalseLeadsTo
config: FalseLeadsTo.cfg
also:
- {finding: irontla-017, variant: repro}
- {finding: irontla-017, variant: v1}
- {finding: tla-rs-006, variant: repro}
- {finding: tla-rs-006, variant: v1}
- {finding: tlx-006, variant: v1}
results:
  tlc: {revision: 7c00e6c, exit: 0}
  tlx: {revision: e5efd8880ed3, exit: 0, violation: false}
  irontla: {revision: 5b91dac5f619, exit: 75, violation: true}
```

`violation: true` means the checker's exit status differs from TLC's, with 75 and 76, and 150 and
151, counted as one; a checker whose preset sets `errors = "nonzero"`, tla-rs, is compared on
zero and nonzero only. Exit 124 is a timeout and 137 a kill by the memory limit; both depend on
the machine and the limits, so a result of 124 or 137 that changes is not by itself a change of
the checker.

## 2. Preparing the checkers

The runner uses TLC from `target/tla2tools.jar` and the checkers that
[`make <checker>-build`](generic-checker.md#1-building-a-checker) stages in
`target/checkers/<checker>/`:

```sh
make package                 # stages tla2tools.jar, mailapi.jar and gson.jar in target/
make tlx-build               # and the other checkers you want to run
python3 -m pip install -r script/requirements.txt
python3 script/regression.py --list
```

`--list` shows every checker, whether it is built, and its revision. The checkers are TLC and the
presets in `generic/` that follow TLC and need no prepare phase.

## 3. Running

```sh
python3 script/regression.py                      # every test on every built checker
python3 script/regression.py --checker tlx        # one checker (repeatable)
python3 script/regression.py --test 'tlx-01*'     # tests by name or glob (repeatable)
```

Each line shows the test, the checker, its exit status, `conforms`, `violation` or `reference`
(TLC), and whether the result is the one in `test.yaml`:

```text
tlx-006-v2       irontla     exit 75   violation  same
tlx-006-v2       tlx         exit 0    conforms   changed (was exit 255)
```

The runner exits 1 if any result differs from `test.yaml`. Options: `--jobs N` (tests in parallel,
default 4), `--timeout S` (default 120 s, unless `test.yaml` sets `timeout`) and
`--memory-limit MB` (default 8192, through `systemd-run`; 0 lifts it). `--duplicates` lists the
tests that have the same inputs. Without TLC among the
checkers, `violation` is computed against TLC's recorded exit status.

## 4. Updating the records

After a checker's pin changes, rebuild it and record its results:

```sh
make tlx-build
python3 script/regression.py --checker tlx --record
git diff regression-tests/
```

The diff shows the tests whose exit status or violation changed. A finding whose tests no longer
show a violation is a candidate for `state: closed`.

## 5. Adding a test

For a new finding, create `regression-tests/<area>/<finding>-repro/` with the modules and the
configuration of its reproduction, and a `test.yaml` with `finding`, `source`, `variant`,
`description`, `module` and `config`. Do the same for each variant row, as
`<finding>-v<n>` with `n` the row's number in the `### Variants` section. Then look for tests
with the same inputs:

```sh
python3 script/regression.py --duplicates
```

A new test that repeats an existing one, such as the reproduction of another checker's finding,
is not kept: delete it and add `{finding: <finding>, variant: <variant>}` to the `also` list of
the test it repeats. Then record the rest:

```sh
python3 script/regression.py --test '<finding>-*' --record
```

The runner puts `Apalache.tla`, `Variants.tla` and `RecursionTLC.tla` beside every test; do not
copy them.
