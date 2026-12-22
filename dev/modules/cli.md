# Module `cli`

`io.github.tlaplus.hardening.cli` · [atlas](../README.md)

The `fuzztla` commands and their output: picocli wiring in the `*Command` classes, and renderers and progress displays that do not depend on picocli.

**Depends on:** [common](common.md), [checker](checker.md), [gen](gen.md), [signature](signature.md), [mutation](mutation.md), [corpus](corpus.md), [config](config.md), [database](database.md), [workflow](workflow.md)  
**Used by:** [root](root.md)

## `io.github.tlaplus.hardening.cli`

```mermaid
classDiagram
  class ExportDbCommand {
    <<entry point>>
  }
  class FuzzTlaCommand {
    <<entry point>>
  }
  class InitCommand {
    <<entry point>>
  }
  class PrintCommand {
    <<entry point>>
  }
  class ReportCommand {
    <<entry point>>
  }
  class RunCommand {
    <<entry point>>
  }
  class RunTable {
    <<view>>
  }
  class RunView {
    <<view>>
  }
  class ShrinkCommand {
    <<entry point>>
  }
  class TerminalProgressDisplay {
    <<view>>
  }
  RunCommand --> FuzzTlaCommand : has
```

| Type | Kind | Role | Summary |
|---|---|---|---|
| [ApalacheOnlySettings](../types/io.github.tlaplus.hardening.cli.ApalacheOnlySettings.md) | class | other | Settings that `fuzztla init` writes only for a corpus that checks with Apalache (ADR 0029 §3), found in a corpus that does not. |
| [CommandDiagnostic](../types/io.github.tlaplus.hardening.cli.CommandDiagnostic.md) | class | other | Formats command failures without coupling diagnostics to picocli. |
| [DecodedInputRenderer](../types/io.github.tlaplus.hardening.cli.DecodedInputRenderer.md) | class | other | Renders a decoded input independently of picocli command wiring. |
| [EntryExport](../types/io.github.tlaplus.hardening.cli.EntryExport.md) | class | other | Writes corpus entries as the files TLC checks, all in one JVM: per entry a directory named after the entry's file, with the module and one configuration per TLC invocation, `run1.cfg`, `run2.cfg` and so on. |
| [EntryName](../types/io.github.tlaplus.hardening.cli.EntryName.md) | class | other | Names derived from the file of a corpus entry. |
| [EnvelopeReport](../types/io.github.tlaplus.hardening.cli.EnvelopeReport.md) | class | other | Renders a decoded corpus envelope and its expression as plain text. |
| [**ExportDbCommand** ★](../types/io.github.tlaplus.hardening.cli.ExportDbCommand.md) | class | entry point | `fuzztla export-db`: exports a corpus with `CorpusExport` (ADR 0009). |
| [**FuzzTlaCommand** ★](../types/io.github.tlaplus.hardening.cli.FuzzTlaCommand.md) | class | entry point | The root `fuzztla` command: registers the subcommands and runs one command line. |
| [Glyphs](../types/io.github.tlaplus.hardening.cli.Glyphs.md) | enum | other | Characters for the live diagram and change markers. |
| [HumanDuration](../types/io.github.tlaplus.hardening.cli.HumanDuration.md) | class | other | Formats nonnegative durations as compact day, hour, minute, and second parts. |
| [HumanNumber](../types/io.github.tlaplus.hardening.cli.HumanNumber.md) | class | other | Locale-independent numeric fields; compact counts occupy at most five columns. |
| [**InitCommand** ★](../types/io.github.tlaplus.hardening.cli.InitCommand.md) | class | entry point | `fuzztla init`: writes the configuration of a new corpus, which names the technique every run follows (ADR 0025 §1), and copies its libraries and tool JARs into it (§2, §3). |
| [InitialConfig](../types/io.github.tlaplus.hardening.cli.InitialConfig.md) | class | other | The configuration `fuzztla init` writes (ADR 0025 §1): the defaults, the shipped known-defect database, the settings that follow from the technique, and fresh seeds (ADR 0026). |
| [KnownDefectReport](../types/io.github.tlaplus.hardening.cli.KnownDefectReport.md) | class | other | Renders the known-defect signatures that match one decoded input: each signature's id, description, status, and references, and the subexpression it matched first, as TLA+. |
| [Precision](../types/io.github.tlaplus.hardening.cli.Precision.md) | enum | other | How a reported value is rendered: exactly for scrollback, or bounded for live screens. |
| [**PrintCommand** ★](../types/io.github.tlaplus.hardening.cli.PrintCommand.md) | class | entry point | `fuzztla print`: decodes a payload or corpus envelope and renders it, with the known defects it matches. |
| [ProgressChanges](../types/io.github.tlaplus.hardening.cli.ProgressChanges.md) | class | other | Tracks changes and their direction for one refresh interval, using a caller-supplied monotonic clock. |
| [ProgressLayout](../types/io.github.tlaplus.hardening.cli.ProgressLayout.md) | class | other | Pure, size-bounded flow and table layouts for the same statistics and styles. |
| [ProgressScreen](../types/io.github.tlaplus.hardening.cli.ProgressScreen.md) | class | other | Owns the alternate screen: entering it, updating changed rows, and restoring scrollback. |
| [ProjectDirectory](../types/io.github.tlaplus.hardening.cli.ProjectDirectory.md) | class | other | Locates the FuzzTLA project directory that ships the signature databases and scripts. |
| [**ReportCommand** ★](../types/io.github.tlaplus.hardening.cli.ReportCommand.md) | class | entry point | `fuzztla report`: prints the instructions for writing a campaign report (ADR 0020). |
| [ReportInstructions](../types/io.github.tlaplus.hardening.cli.ReportInstructions.md) | class | other | The text of `fuzztla report`. |
| [**RunCommand** ★](../types/io.github.tlaplus.hardening.cli.RunCommand.md) | class | entry point | `fuzztla run`: reads a corpus configuration and runs `WorkflowRunner` with live progress output. |
| [RunMetric](../types/io.github.tlaplus.hardening.cli.RunMetric.md) | interface | other | Stable field identity, independent of screen coordinates or formatted text. |
| [RunOutput](../types/io.github.tlaplus.hardening.cli.RunOutput.md) | class | other | The output of one run: the command's configured writer and an optional live display in front of it. |
| [RunPalette](../types/io.github.tlaplus.hardening.cli.RunPalette.md) | record | other | Capability-aware styles on the terminal's own palette and default background. |
| [RunShutdownHook](../types/io.github.tlaplus.hardening.cli.RunShutdownHook.md) | class | other | Converts JVM shutdown into an interruption and waits for workflow exit persistence. |
| [**RunTable** ★](../types/io.github.tlaplus.hardening.cli.RunTable.md) | class | view | Complete, exact statistics grouped by stage; suitable for scrollback and redirected output. |
| [RunTerminal](../types/io.github.tlaplus.hardening.cli.RunTerminal.md) | class | other | Acquires the process stdout terminal for live progress when it is capable. |
| [RunText](../types/io.github.tlaplus.hardening.cli.RunText.md) | record | other | Shared field formatting; attributed text keeps terminal escapes out of width arithmetic. |
| [RunValue](../types/io.github.tlaplus.hardening.cli.RunValue.md) | interface | other | Unrounded, typed values used both for formatting and change comparison. |
| [**RunView** ★](../types/io.github.tlaplus.hardening.cli.RunView.md) | record | view | The statistics shared by live and final reports, without layout or terminal state. |
| [**ShrinkCommand** ★](../types/io.github.tlaplus.hardening.cli.ShrinkCommand.md) | class | entry point | `fuzztla shrink`: reduces a metamorphic counterexample with `MetamorphicShrinker` (ADR 0016). |
| [TechniqueConverter](../types/io.github.tlaplus.hardening.cli.TechniqueConverter.md) | class | other | Reads the `--how` option of `fuzztla init` by the technique's encoded name. |
| [TerminalAcquisition](../types/io.github.tlaplus.hardening.cli.TerminalAcquisition.md) | interface | other | Acquires a live progress display for one run. |
| [**TerminalProgressDisplay** ★](../types/io.github.tlaplus.hardening.cli.TerminalProgressDisplay.md) | class | view | Terminal mechanics of live progress: snapshots, change highlighting, resizing, and screen restoration. |
| [ToolOverride](../types/io.github.tlaplus.hardening.cli.ToolOverride.md) | record | other | One `--tool TOOL=FILE` of `fuzztla init`: the JAR a new corpus copies into ` tools/` in place of the staged one (ADR 0032 §2). |
| [ToolOverrideConverter](../types/io.github.tlaplus.hardening.cli.ToolOverrideConverter.md) | class | other | Reads a `--tool TOOL=FILE` option of `fuzztla init`, TOOL being a `[tools]` key. |

## Decisions

- [ADR 0009: Corpus database](https://github.com/tlaplus/model-checker-hardening/blob/b564eeb2392495e4d19f8c1532f1cffc107963fe/docs/decisions/0009-corpus-database.md)
- [ADR 0016: Metamorphic testing](https://github.com/tlaplus/model-checker-hardening/blob/b564eeb2392495e4d19f8c1532f1cffc107963fe/docs/decisions/0016-metamorphic-testing.md)
- [ADR 0020: Campaign report](https://github.com/tlaplus/model-checker-hardening/blob/b564eeb2392495e4d19f8c1532f1cffc107963fe/docs/decisions/0020-campaign-report.md)
- [ADR 0025: Self-contained corpora, chosen at `init`](https://github.com/tlaplus/model-checker-hardening/blob/b564eeb2392495e4d19f8c1532f1cffc107963fe/docs/decisions/0025-self-contained-corpora.md)
- [ADR 0026: Reproducible runs: seeds chosen at `init`, `run --continue`](https://github.com/tlaplus/model-checker-hardening/blob/b564eeb2392495e4d19f8c1532f1cffc107963fe/docs/decisions/0026-reproducible-runs.md)
- [ADR 0029: Apalache in temporal metamorphic testing](https://github.com/tlaplus/model-checker-hardening/blob/b564eeb2392495e4d19f8c1532f1cffc107963fe/docs/decisions/0029-apalache-temporal-metamorphic-testing.md)
- [ADR 0032: Earlier TLC and Apalache builds](https://github.com/tlaplus/model-checker-hardening/blob/b564eeb2392495e4d19f8c1532f1cffc107963fe/docs/decisions/0032-earlier-checker-builds.md)
