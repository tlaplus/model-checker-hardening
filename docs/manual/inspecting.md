# Inspecting a corpus

A corpus stores inputs as bytes, not as TLA<sup>+</sup>. This page shows how to see
the module behind an entry, rerun it with a checker, and sort a corpus's disagreements
and crashes into known and new issues.

## Printing an entry

Replace `HASH` with the entry's file name stem:

```sh
fuzztla print --corpus my-corpus my-corpus/03aggregator-fail/HASH.cbor
```

| Option | Prints |
|---|---|
| none | The generated TLA<sup>+</sup> module, or the expression for an `expr` corpus. For a `graph` entry, first the graph, the target and the expected outcome ([Graph-based testing](graph-based-testing.md#2-what-the-checker-sees)). |
| `--spec` | The complete specification given to SANY and TLC. |
| `--apalache-ir` | The typed JSON given to Apalache. |
| `--envelope` | The stored metadata: how the entry was generated, and each stage's verdict, failure code, timestamps and metrics. |
| `--known-defects=FILE` | Also lists the [known-defect signatures](known-defect-signatures.md) of `FILE` that match the entry. |

Always pass `--corpus`. Without it, `print` uses the built-in generator defaults,
which give a different module when the corpus was generated with other settings.

An envelope looks like this:

```text
kind: module
gen:
  generation: 0
  cohort: 3
  richness: 123.0
stages:
  parser:
    verdict: pass
  tlc:
    verdict: fail
    code: 75 (spec_eval)
    detail: Attempted to apply Head to the empty sequence.
    metrics:
      phase: init
      distinctStates: 1
      …
  apalache:
    verdict: counterexample
    metrics:
      traceLength: 0
  aggregator:
    verdict: fail
```

### Printing many entries

Each run of `print` starts a JVM, which takes seconds. `--output-dir` writes any number of
entries in one run:

```sh
find my-corpus/03aggregator-fail -name '*.cbor' > entries.txt
fuzztla print --corpus my-corpus --output-dir out @entries.txt
```

`out/HASH/` then holds `FuzzInput.tla`, the same text as with `--spec`, and TLC's
configurations `run1.cfg`, `run2.cfg` and so on: one for most entries, three for a
[temporal metamorphic](metamorphic-testing.md) entry. `@entries.txt` reads the arguments from a
file. An entry that cannot be decoded is reported and does not stop the others; the exit status
is then 1. For a large list, split it and run a few commands at the same time.

Build FuzzTLA at the commit that ran the campaign. A later generator may decode the same bytes
to a different module.

## Rerunning an entry by hand

Export the input in the same format as the checker receives it. Replace `HASH` with
the entry's actual file name stem:

```sh
entry=my-corpus/03aggregator-fail/HASH.cbor
fuzztla print --spec --corpus my-corpus "$entry" > FuzzInput.tla
fuzztla print --apalache-ir --corpus my-corpus "$entry" > FuzzInput.json
```

Use `FuzzInput.tla` with TLC and `FuzzInput.json` with Apalache. Use the same
[checker versions](checker-versions.md) as the corpus. For a `pbt` module with a
temporal property, TLC's configuration includes `PROPERTY Prop`, while Apalache
uses `--temporal=Liveness`. FuzzTLA disables deadlock checking for both tools.
See [What each checker is asked](temporal-properties.md#3-what-each-checker-is-asked)
for the settings with and without a property.

To shrink a metamorphic counterexample to a smaller rewrite, use `fuzztla shrink`
([Metamorphic testing](metamorphic-testing.md#4-triage)).

## Triage

```sh
python3 -m pip install -r script/requirements.txt   # once
python3 script/triager.py my-corpus
```

The triager compares every crash and every disagreement in the corpus with the
signatures of the published [findings and conformance reports](results.md). It writes
one CSV file per directory into the corpus root:

- `01parser-crash-triage.csv`
- `02tlc-crash-triage.csv`, `02tlcn-crash-triage.csv`, `02apa-crash-triage.csv`, `02gen-crash-triage.csv`
- `02tlc-fail-triage.csv`, `02tlcn-fail-triage.csv`, `02apa-fail-triage.csv`, `02gen-fail-triage.csv`
- `03aggregator-fail-triage.csv`

The aggregator collects a checker's `fail` once every checker has a result for the
input. An entry stays in `02<checker>-fail` while another checker is still running,
or for good after another checker crashed on it. The triager labels the failure with
the conformance report that explains it as a deviation, whatever the other checkers
returned. A generic checker's failure may store diagnostic detail, but a message that
resembles TLC's or Apalache's is not by itself enough to apply their signatures. The
historical Manyan crash signatures require a v0.17.0 banner; without it, the exit
status alone does not identify a fixed defect.

Each row has two columns, `entry_hash` and `issue`. `issue` is one of:

| Value | Meaning |
|---|---|
| a file name, such as `head-of-empty-sequence.md` | The finding or conformance report that explains the entry. |
| `TIMEOUT` | The worker timed out, and no known slow defect matches ([Timeout diagnostics](timeout-diagnostics.md)). |
| `FIRST_ERROR` | TLC and TLC-n stopped at different errors, which is expected ([Comparing TLC with itself](running.md#comparing-tlc-with-itself)). |
| `STATE_COUNT` | TLC and TLC-n completed with different numbers of distinct states. |
| `REPLAY` | A checker did not confirm a replayed counterexample ([Counterexample replay](counterexample-replay.md#3-results)). |
| `NEW` | Nothing explains the entry. Investigate it. |

Signatures are conservative: an entry is attributed to a document only when the
diagnostic, and for disagreements also the verdict pair and failure code, match.
An ambiguous entry stays `NEW`.

To count the rows by issue:

```sh
cut -d, -f2 my-corpus/03aggregator-fail-triage.csv | sort | uniq -c | sort -rn
```

## Beyond single entries

- [Corpus database](corpus-database.md): export the corpus to SQLite and query it
  with SQL.
- [Campaign report](campaign-report.md): one Markdown report with plots of a
  campaign.
- [Exploration metrics](exploration-metrics.md): tell entries that exercise the
  checkers apart from shallow ones, which explore almost nothing.
