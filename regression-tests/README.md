# Regression tests

One test per reproduction and variant row of the findings of TLC and the TLC-compatible checkers
([ADR 0036](../docs/decisions/0036-regression-tests.md),
[manual](../docs/manual/regression-tests.md)). A test is `<area>/<finding>-<variant>/`: the
modules, the configuration, and a `test.yaml` with each checker's exit status and the checkers
that violate conformance with TLC. `checkers.yaml` holds the revisions the results come from.

The 1,244 tests take about 151,000 tokens. To see their state, do not read them; run

```sh
python3 script/regression.py --summary                 # about 3,000 tokens
python3 script/regression.py --summary --test 'tlx-*'  # one checker's findings
```

and read single tests by name, such as `tlx/tlx-006-repro/test.yaml`.
