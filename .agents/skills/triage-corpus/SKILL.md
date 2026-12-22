---
name: triage-corpus
description: Triage a FuzzTLA corpus or campaign. Sorts checker deviations, failures and crashes into known and new defects, reduces the new ones, and files findings or conformance documents and a campaign report. Use when asked to triage a corpus, to look for new findings in a campaign, or to explain a corpus entry on which TLC, Apalache or a generic checker disagree.
---

# Triage a corpus

Goal: every deviation is attributed to a documented defect, a known upstream issue or a new document,
and what stays unexplained is counted. Commands are run from the repository root.

## Limits

- Checkers can allocate without bound. Give every process its own memory limit, for example
  `systemd-run --user --scope -q -p MemoryMax=3G -p MemorySwapMax=0 COMMAND`; one shared limit lets a
  single entry kill the whole batch. Run few JVMs at a time.
- Keep scratch files outside the repository. Check the free disk space before exporting a database.
- Do not push, open a pull request or file an upstream issue unless the user asks for it.

## 1. Identify the campaign

Read `[generic]` and `[workflow]` in the corpus's `config.toml`, and `tools/VERSION`. The name of the
directory can name another checker than the one that ran. Note the commits of TLC, Apalache and the
checker. The corpus does not record FuzzTLA's commit: ask, or derive it from the date of the corpus.

Then read what applies:

- the section on the checker in [references/checkers.md](references/checkers.md);
- [references/techniques.md](references/techniques.md) if `technique` is `mt` or `gbt`, or the triager
  reports `REPLAY` or `STATE_COUNT`;
- [references/timeouts.md](references/timeouts.md) for `TIMEOUT` rows, slow runs and memory kills.

## 2. Attribute what is known

Run `python3 script/triager.py CORPUS` and count the issues per CSV file
([manual](../../../docs/manual/inspecting.md#triage)). The `NEW` rows are the work list.

The triager does not see everything. Look also at:

- entries where both tools fail with different codes, which count as agreement. Query `verdictPair` in
  the [corpus database](../../../docs/manual/corpus-database.md#210-verdictpair);
- entries where both fail with the same code but different messages;
- crashes of either tool, joined by hash with the result of the other one;
- runs that exit 0 but print an error or a warning;
- equal verdicts with different causes, such as one tool violating the invariant and the other the
  property.

Wrong passes are the most valuable defects, and none of them shows as a failure.

## 3. Render and rerun

Render the entries with [`print --output-dir`](../../../docs/manual/inspecting.md#printing-many-entries),
using a `fuzztla.jar` built at the commit of the campaign. Check a few entries first: TLC must give the
stored verdict, or the module is not the one that the campaign checked.

Rerun them on TLC, on the campaign's revision of the checker and on its upstream head
([building a head](references/checkers.md#building-another-revision)). For single modules use
[`regression.py --probe`](../../../docs/manual/regression-tests.md#probing-a-module), whose `--binary` also
takes the campaign's own executable from the corpus's `tools/`. On the head, rerun
also a large sample of the entries that agreed in the campaign: new versions bring new defects.

## 4. Separate the classes

- Rerun without `PROPERTY`, then without `INVARIANT`. If the tools then agree, the removed part is the
  cause, or the order in which the tools check.
- Compare the whole messages and the positions of the errors. TLC's nested positions name the enclosing
  expressions, which is faster than reducing the entry.
- Group by cause, not by message. Take one entry per group and confirm the group with a rewrite that
  removes the suspected cause from the others.

## 5. Reduce and vary

Replace whole definitions first (`Prop`, `Inv`, fairness, then disjuncts of `Next`), then edit
expressions, probing after each step that TLC and the checker still differ in the same way. The result
should fit on a screen. Then vary it by hand: other operators of the same family, other positions
(`Init`, `Next`, invariant, property), inline and through a definition. The variants show how far the
defect reaches and often a second one.

Generated modules cannot show every defect. Their `Next` always allows a step that leaves all variables
unchanged and assigns every variable, so probe stuttering, deadlock and unassigned variables by hand.

For a fixed defect, bisect the upstream commits to name the fix.

## 6. Document

Follow the [checklist for a new finding](../../../findings/README.md#checklist-for-a-new-finding). Add the
tests with the skill `add-regression-tests`. Suggest `cross-check-findings` for the new findings of a
generic checker.

Write `docs/reports/<corpus>-<technique>.md`: versions, table of outcomes, entries per finding, what was
rerun, and what stays unexplained. Use the latest report there as the model.

Report to the user which findings are new, which is the most serious, and how many deviations are
unexplained.
