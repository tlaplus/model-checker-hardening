---
name: cross-check-findings
description: Check whether the findings of one TLC-compatible checker also affect the others (Manyan, tlx, ttla, everystate, tla-rs, IronTLA, WarpSpec), and file the differences that are new. Use when asked to cross-check or cross-test FuzzTLA findings, or after new findings of a generic checker were filed.
---

# Cross-check findings

Checkers that follow TLC tend to share mistakes, so a module that shows a defect in one of them is a good
test for the rest. The [report](../../../docs/reports/cross-check-generic-checkers.md) has the earlier
passes and their method. Commands are run from the repository root.

Limits: a memory limit per process, few JVMs at a time, and scratch files outside the repository. Do not
push, open a pull request or file an upstream issue unless the user asks for it.

## 1. Collect the inputs

The tests of the findings are the inputs. If they do not exist yet, add them with the skill
`add-regression-tests`, which also records the staged checkers. List the differences:

```sh
python3 script/regression.py --summary --test '<finding>-*'
```

## 2. Run the upstream heads

A defect that upstream has fixed is not worth a new report. Build the head of each checker outside
`target/checkers/` ([how](../triage-corpus/references/checkers.md#building-another-revision)) and run the
same tests on all of them:

```sh
python3 script/regression.py --test '<finding>-*' --binary tlx=HEADS/tlx/tlx --binary manyan=HEADS/manyan/manyan
```

Never combine this with `--record`; the script refuses it. Note the commit of every head.

## 3. Attribute each difference

Read the messages with `--probe`, also where the exit statuses agree. Each difference is one of:

- **a finding of that checker already**: add the test to it if it widens the finding;
- **a known upstream issue**: cite its number in the report;
- **a defect of TLC itself**: TLC is the reference, so every correct checker counts as a violation. See
  the TLC section of [checkers.md](../triage-corpus/references/checkers.md#tlc);
- **documented or intended**: check `conformance/` and the checker's documentation;
- **a new finding**.

For a possible new finding, probe the variants on that checker as well. The same symptom can have another
extent or another cause there.

## 4. Document

Follow the [checklist for a new finding](../../../findings/README.md#checklist-for-a-new-finding). The
checker gets a finding of its own, which refers to the source finding. Its tests usually repeat the
source's, so they become `also` entries.

Add a section to the report: the revisions, the inputs, a table of new findings with their source, and
the differences not filed with the reason.
