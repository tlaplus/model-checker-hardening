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
the other finding variants with the same inputs, and records each checker's exit status under
`exit` and the checkers that violate conformance under `violations`:

```yaml
finding: tlx-006
variant: repro
description: The reproduction of tlx-006
module: FalseLeadsTo
config: FalseLeadsTo.cfg
also: [irontla-017-repro, irontla-017-v1, tla-rs-006-repro, tla-rs-006-v1, tlx-006-v1]
exit: {tlc: 0, everystate: 0, irontla: 75, manyan: 0, tla-rs: 1, tlx: 0, ttla: 0, warpspec: 0}
violations: [irontla, tla-rs]
```

A checker violates conformance when its exit status differs from TLC's, with 75 and 76, and 150
and 151, counted as one; a checker whose preset sets `errors = "nonzero"`, tla-rs, is compared on
zero and nonzero only. Exit 124 is a timeout and 137 a kill by the memory limit; both depend on
the machine and the limits, so a result of 124 or 137 that changes is not by itself a change of
the checker. `regression-tests/checkers.yaml` records the revision of each checker that the
results come from.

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

## 3. Reading the records

To see the state of the suite without running anything, and without reading the test files:

```sh
python3 script/regression.py --summary
python3 script/regression.py --summary --checker tlx --test 'tlx-*'
```

It prints the violations per checker, then one line per finding with its state, the number of its
variants (reproduction and rows, also through `also`), and the checkers that violate on them. A
`!` marks a finding whose own checker disagrees with its state: open without a violation, or
closed with one. The whole suite takes about 3,000 tokens this way, against about 99,000 for its
files; prefer it, and `--test '<finding>-*'`, to reading `regression-tests/` directly.

## 4. Running

```sh
python3 script/regression.py                      # every test on every built checker
python3 script/regression.py --checker tlx        # one checker (repeatable)
python3 script/regression.py --test 'tlx-01*'     # tests by name or glob (repeatable)
```

`--test` matches a test's name or any finding variant in its `also` list, so `--test
'tlx-018-*'` finds the tests of `tlx-018` that live under another finding's name.

Each line shows the test, the checker, its exit status, `conforms`, `violation` or `reference`
(TLC), and whether the result is the one in `test.yaml`:

```text
tlx-006-v2       irontla     exit 75   violation  same
tlx-006-v2       tlx         exit 0    conforms   changed (was exit 255)
```

The runner exits 1 if any result differs from `test.yaml`. Options: `--jobs N` (tests in parallel,
default 4), `--timeout S` (default 120 s, unless `test.yaml` sets `timeout`) and
`--memory-limit MB` (default 8192, through `systemd-run`; 0 lifts it). `--duplicates` lists the
tests that have the same inputs. Without TLC among the checkers, a violation is computed
against TLC's recorded exit status.

### Probing a module

`--probe` runs a module that is not a test, such as a reduced corpus entry or a variant of a
reproduction, on TLC and the checkers. It records nothing:

```sh
python3 script/regression.py --probe M.tla                          # with M.cfg beside it
python3 script/regression.py --probe out/HASH/FuzzInput.tla --config out/HASH/run1.cfg --checker tlx
```

```text
tlc         exit 75   reference  Error: Evaluating invariant Inv failed.
tlx         exit 0    violation
```

The last column is the first error in the checker's output. Equal exit statuses may still hide
different errors, so compare it too. A probe runs with the limits, library modules and configuration
lines of the tests, and with the other modules in the directory of `M.tla`. TLC always runs, as the
reference.

`--binary NAME=PATH` replaces the executable of a checker, for a probe or for the tests, to try a
build of its upstream head without staging it in `target/checkers/`. It cannot be combined with
`--record`:

```sh
python3 script/regression.py --checker tlx --binary tlx=/path/to/tlx --test 'tlx-*'
```

## 5. Updating the records

After a checker's pin changes, rebuild it and record its results:

```sh
make tlx-build
python3 script/regression.py --checker tlx --record
git diff regression-tests/
```

The diff shows the tests whose exit status or violations changed, and `checkers.yaml` the new
revision. Record every test of a checker whose revision changed: the runner warns when only some
are, since `checkers.yaml` then no longer holds for every result. `--summary` flags the findings
whose own checker no longer violates, candidates for `state: closed`.

## 6. Adding a test

For a new finding, create `regression-tests/<area>/<finding>-repro/` with the modules and the
configuration of its reproduction, and a `test.yaml` with `finding`, `variant`,
`description`, `module` and `config`. Do the same for each variant row, as
`<finding>-v<n>` with `n` the row's number in the `### Variants` section. Then look for tests
with the same inputs:

```sh
python3 script/regression.py --duplicates
```

A new test that repeats an existing one, such as the reproduction of another checker's finding,
is not kept: delete it and add `<finding>-<variant>` to the `also` list of
the test it repeats. Then record the rest:

```sh
python3 script/regression.py --test '<finding>-*' --record
```

The runner puts `Apalache.tla`, `Variants.tla` and `RecursionTLC.tla` beside every test; do not
copy them.
