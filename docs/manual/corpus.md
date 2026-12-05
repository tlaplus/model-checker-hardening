# The corpus

A corpus is the directory of one campaign. It holds the configuration, every input
generated so far, and the verdict of every tool on it. Each stage of the pipeline
reads entries from one directory and moves them to the directory of its verdict, so
the place of a file tells you how far it got and what happened to it.

## Directory layout

`fuzztla init` creates this layout:

| Directory | Contents |
|---|---|
| `config.toml` | The campaign's [configuration](configuration.md), including its technique. |
| `tla/` | Copies of the TLA<sup>+</sup> libraries and rule modules the configuration names. |
| `tools/` | Corpus-local checker JARs and, if configured, the [generic checker](generic-checker.md) executable and companion files. `init --tool` installs [earlier JAR versions](checker-versions.md). |
| `00-inputs/` | Generated inputs waiting for the parser. |
| `00-known-defects/` | Candidates that match a [known-defect signature](known-defect-signatures.md), kept as samples instead of being checked. Created on the first match. |
| `01parser-pass/`, `-fail/`, `-crash/` | Parser verdicts. SANY must accept every generated module, so a `fail` or `crash` here is a generator bug or a SANY defect. |
| `02<checker>-inputs/` | Inputs SANY accepted, one copy per configured checker. The directory prefixes are `02tlc`, `02apa`, `02tlcn` and `02gen`. |
| `02<checker>-<verdict>/` | Checker verdicts: `pass`, `counterexample`, `fail` or `crash`. |
| `03aggregator-pass/` | Entries on which all checkers agree and that meet any technique-specific expectation. |
| `03aggregator-fail/` | Checker disagreements or entries that violate a technique-specific expectation. |
| `04quality-pass/`, `04quality-fail/` | Agreeing entries that the quality gate kept or dropped as parents for [mutation](mutation.md). |
| `.work/` | Temporary files and generator crash artifacts. Not part of the corpus. |

The corpus is self-contained: it replays with its own libraries and tools, whatever
the repository or the build holds later
([ADR 0025](../decisions/0025-self-contained-corpora.md)). Edit `config.toml`, `tla/`
and `tools/` only before the first run; FuzzTLA does not detect a later edit.

A run that continues a corpus that is not fresh appends its start time to
`.not-reproducible` ([Running campaigns](running.md#stopping-and-resuming)).

Other tools add files at the corpus root: triage CSV files, `corpus.sqlite` from
[`export-db`](corpus-database.md), and `report.md` from the
[campaign report](campaign-report.md).

## Entries

An entry is a CBOR file named by the SHA-256 hash of its input payload, not of the
whole file. Equal inputs have equal names, so the corpus never holds duplicate
inputs. An entry stores:

- the input bytes from which FuzzTLA regenerates the TLA<sup>+</sup> module
  deterministically;
- how it was made: its generation, richness cohort and score, and for a mutant
  its parent and mutation operators;
- one record per stage, with the verdict, a failure code and message, timestamps,
  and [exploration metrics](exploration-metrics.md).

The module itself is not stored. Use [`fuzztla print`](inspecting.md) to see it. An
entry can be replayed only with the generator settings of its corpus.

A crash also writes a `.stacktrace` file next to the entry, with the exception or
the [timeout diagnostic](timeout-diagnostics.md).

## Verdicts

| Verdict | Meaning |
|---|---|
| `pass` | The checker completed its search and found no violation. |
| `counterexample` | The checker found a state or behaviour that violates the invariant or property. |
| `fail` | The checker reported an error, such as an evaluation error, a type error or an unsupported operator. The entry records a failure code that classifies it. |
| `crash` | The checker process threw an unexpected exception, ran out of memory, or exceeded its timeout. |

The aggregator waits until every configured checker has a verdict other than
`crash`. It compares verdicts, not failure codes. Checkers that complete a search
and report distinct-state counts must also agree on those counts. A
[generic checker](generic-checker.md) configured with `errors = "nonzero"` compares
only pass versus error.

In property-based testing, agreement is enough to pass aggregation.
[Metamorphic tests](metamorphic-testing.md) also require that no checker reports a
counterexample. [Graph-based tests](graph-based-testing.md#3-verdicts) and
[replayed traces](counterexample-replay.md#3-results) also check the expected outcome.

An entry that crashes a checker stays in that checker's `crash` directory and is not
compared.

## What the checkers are asked

SANY and TLC read TLA<sup>+</sup> source. Apalache reads typed IR JSON, and a
[generic checker](generic-checker.md) can read either format, depending on its
configuration. SANY's verdict gates the checkers; they do not consume its parse tree.

In a property-based campaign, TLC and Apalache check `Inv` and, when there is one,
the generated [temporal property](temporal-properties.md), with deadlock checking
disabled. The step counter bounds the number of state changes, not the length of
a behavior: a behavior can stutter indefinitely.
