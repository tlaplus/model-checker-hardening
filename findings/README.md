# Findings

This directory contains confirmed defects found by the testing framework. Each
finding file is the source of truth for one GitHub issue. Its globally unique
basename is also the stable synchronization ID, for example
`apalache-printer-001.md`.

Every finding starts with this metadata:

```yaml
---
state: open
labels: [apalache]
---
```

The filename is lowercase kebab case with a letter prefix and a three-digit
number. It is globally unique and permanent. Move the file without renaming it,
and do not reuse its name for a different finding. The `state` is either `open`
or `closed` and controls the corresponding GitHub issue state. `labels` is a
non-empty inline list containing one or more of `apalache`, `sany`, `tlc`,
`manyan`, `everystate`, `warpspec`, `tlx`, `tla-rs`, `irontla`, and `ttla`.

After the metadata, the file has exactly one H1 title and one `## Summary`
section. The title and Summary are copied to the issue. The issue links back to
the complete report; the remaining sections stay in this repository.

## New finding template

Create the file as `findings/<subsystem>/<subsystem>-NNN.md`, choosing the next
unused globally unique number for that subsystem. Start from this template:

````markdown
---
state: open
labels: [apalache]
---

# Concise defect title

## Summary

Describe the failure, the affected component, and the observed tool version.

## Reproduction

Provide a minimal input and the exact command needed to reproduce the failure.

```text
reproduction output
```

## Expected behavior

Describe the expected result.

## Impact

Describe the affected users or automated workflows and the severity.
````

## Checklist for a new finding

**Finding or conformance.** A checker that claims to follow TLC gets a finding for every deviation it
could avoid, also where TLC's side is a restriction or an evaluation order. A document in
[`conformance/`](../conformance/) records the rest: a result that TLA+ leaves open, such as the witness
of `CHOOSE`; a limit that the tool states clearly without giving a verdict; and an expected difference
between Apalache and TLC.

**Known already.** Search `findings/`, `conformance/` and the issues of the tool. Cite an upstream issue
instead of filing its defect again.

**Content.**

- Give the commits of FuzzTLA, TLC, Apalache and the generic checker involved.
- Every exit status and message comes from a run. Show the smallest module that has the defect, inline.
- Put variants into a `### Variants` table: which small changes keep the defect and which remove it.
- Name a corpus entry by the first 8 characters of its hash. Do not link to files of a corpus, which is
  not kept.
- File a defect that upstream has fixed since with `state: closed`, the fixing commit and a
  `## Resolution` section.

**Other files to change.**

- [`signatures/all-defects.toml`](../signatures/all-defects.toml): a signature that references the
  document, with a case in `AllDefectsTest.newCases`. If no pattern can describe the defect, add the
  document to `AllDefectsTest.UNCOVERED` and the reason to the header of the database.
- [Known-defect signatures](../docs/manual/known-defect-signatures.md#7-shipped-database): the new
  signature.
- [`regression-tests/`](../docs/manual/regression-tests.md#6-adding-a-test): a test for the
  reproduction and each variant row, for TLC, SANY and the TLC-compatible checkers.
- The table of findings in the main [`README.md`](../README.md), or the tables of
  [`conformance/README.md`](../conformance/README.md).

**Checks before a commit.**

```sh
mvn --offline -q test -Dtest=AllDefectsTest
node .github/scripts/sync-findings.cjs
python3 -m unittest discover -s script -p 'test_*.py'
```

## Synchronization

The synchronization workflow runs after relevant changes reach `main`. It also
supports manual dispatch. It creates or updates issues, applies the `finding`
label and the tool labels declared in the finding, and closes issues whose
finding IDs have been removed. Changes to a managed issue's title, summary,
state, or tool labels must be made in its Markdown source.

When the workflow creates the issue of an open finding, it also comments to
mention the maintainers of the finding's tools, such as `cc @kylezh` for `tlx`.
It mentions them only then: updates, and findings added as closed, notify
nobody. The `maintainers` of each label in `LABEL_CATALOG` of
`.github/scripts/sync-findings.cjs` list their GitHub logins; Apalache, SANY and
TLC have none.

A run that would create more than 5 issues fails without changing anything. Such a
plan most likely comes from an incomplete issue listing, which would duplicate every
existing finding the listing missed. To populate a new repository, run the workflow
manually with a larger `max_creates`.

Validate the complete catalog and run the synchronization tests locally with:

```sh
node .github/scripts/sync-findings.cjs
node --test .github/scripts/sync-findings.test.cjs
```
