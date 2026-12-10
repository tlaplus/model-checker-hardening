# Module `config`

`io.github.tlaplus.hardening.config` · [atlas](../README.md)

The `config.toml` of a corpus: its schema, strict TOML reading and writing, and the typed configuration of input generation and of every workflow stage.

**Depends on:** [common](common.md), [gen](gen.md), [mutation](mutation.md), [corpus](corpus.md)  
**Used by:** [workflow](workflow.md), [cli](cli.md)

## `io.github.tlaplus.hardening.config`

```mermaid
classDiagram
  class CheckerProfile {
    <<config>>
  }
  class ConfigSchema {
    <<config>>
  }
  class FuzzTlaConfig {
    <<config>>
  }
  class TomlConfig {
    <<codec>>
  }
  class WorkflowConfig {
    <<config>>
  }
  ConfigSchema ..> FuzzTlaConfig : uses
  ConfigSchema ..> WorkflowConfig : uses
  FuzzTlaConfig --> WorkflowConfig : has
  TomlConfig ..> FuzzTlaConfig : uses
```

| Type | Kind | Role | Summary |
|---|---|---|---|
| [**CheckerProfile** ★](../types/io.github.tlaplus.hardening.config.CheckerProfile.md) | enum | config | What differs between the configured model checkers: the defaults of their resource settings and the documentation of the settings whose meaning follows from the worker lifecycle. |
| [CheckerStageConfig](../types/io.github.tlaplus.hardening.config.CheckerStageConfig.md) | record | other | Capacity and resource limits for one model-checker stage. |
| [ConfigException](../types/io.github.tlaplus.hardening.config.ConfigException.md) | class | other | Reports invalid contents in a FuzzTLA configuration file. |
| [ConfigPaths](../types/io.github.tlaplus.hardening.config.ConfigPaths.md) | class | other | Resolution of the file paths a configuration file names. |
| [**ConfigSchema** ★](../types/io.github.tlaplus.hardening.config.ConfigSchema.md) | class | config | The declaration of every key in `config.toml`: where it lives, what it means, how its value is read, and how it is written back. |
| [ConfigTableBuilder](../types/io.github.tlaplus.hardening.config.ConfigTableBuilder.md) | class | other | Registers typed keys in document order, then snapshots them as an immutable schema table. |
| [ConfigValueType](../types/io.github.tlaplus.hardening.config.ConfigValueType.md) | record | other | How the value of one configuration key is read from TOML and written back as TOML syntax. |
| [**FuzzTlaConfig** ★](../types/io.github.tlaplus.hardening.config.FuzzTlaConfig.md) | record | config | Complete configuration of input generation and workflow execution. |
| [GeneratorLimitSchema](../types/io.github.tlaplus.hardening.config.GeneratorLimitSchema.md) | class | other | Declares and assembles the expression and module limit keys in the generator table. |
| [GenericCapabilities](../types/io.github.tlaplus.hardening.config.GenericCapabilities.md) | record | config | What a generic checker supports of the reference checker's conventions (ADR 0033 §7, §8). |
| [GenericCheckerConfig](../types/io.github.tlaplus.hardening.config.GenericCheckerConfig.md) | record | config | The `[generic]` table (ADR 0033 §1): a model checker that claims compatibility with TLC or Apalache, run as a native process for each input. |
| [GenericCommand](../types/io.github.tlaplus.hardening.config.GenericCommand.md) | record | config | Executable, argument templates of its phases, companion files, scheduling and persistent cache root of a generic tool. |
| [GenericCompatibility](../types/io.github.tlaplus.hardening.config.GenericCompatibility.md) | enum | other | The reference checker whose conventions a generic checker follows (ADR 0033 §2): the configuration file FuzzTLA writes for it and how its exit status becomes a verdict. |
| [GenericErrors](../types/io.github.tlaplus.hardening.config.GenericErrors.md) | enum | other | How much of a generic checker's exit status the aggregator compares (ADR 0033 §7). |
| [GenericParallelism](../types/io.github.tlaplus.hardening.config.GenericParallelism.md) | enum | other | Whether stage workers count concurrent processes or threads within each invocation. |
| [GenericPhases](../types/io.github.tlaplus.hardening.config.GenericPhases.md) | record | config | The argument templates of a generic tool's two phases (ADR 0033, revision of 2026-12-04). |
| [GenericPlaceholder](../types/io.github.tlaplus.hardening.config.GenericPlaceholder.md) | enum | other | A placeholder in `[generic] arguments` (ADR 0033 §3), written `{name}`. |
| [InputStageConfig](../types/io.github.tlaplus.hardening.config.InputStageConfig.md) | record | other | The input stage's occupancy limit and the known-defect databases its admission consults. |
| [MetamorphicConfig](../types/io.github.tlaplus.hardening.config.MetamorphicConfig.md) | record | other | The `[metamorphic]` table (ADR 0016 §7, ADR 0017 §1, ADR 0027 §1): what an `mt` corpus reads besides the generator settings. |
| [MutatorConfig](../types/io.github.tlaplus.hardening.config.MutatorConfig.md) | record | other | Generations, the quality gate's selection, and the mutator's share and operators (ADR 0010). |
| [OperatorLibraryConfig](../types/io.github.tlaplus.hardening.config.OperatorLibraryConfig.md) | record | other | Source-only library settings. |
| [ParserStageConfig](../types/io.github.tlaplus.hardening.config.ParserStageConfig.md) | record | other | Capacity and timeout limits for the parser stage. |
| [PbtConfig](../types/io.github.tlaplus.hardening.config.PbtConfig.md) | record | other | Limits and collection-richness controls for property-based input generation. |
| [QualityGateConfig](../types/io.github.tlaplus.hardening.config.QualityGateConfig.md) | record | other | What the quality gate keeps of a settled generation (ADR 0010, ADR 0013). |
| [RuleLibraryConfig](../types/io.github.tlaplus.hardening.config.RuleLibraryConfig.md) | record | config | A rule module and its weights (ADR 0017 §1), as `[metamorphic]` configures the rewrites of `mt` corpora and `[graph]` the tautological edge guards of ADR 0023 §6. |
| [RuleLibrarySchema](../types/io.github.tlaplus.hardening.config.RuleLibrarySchema.md) | class | other | Declares and assembles the `rules` and `weights` keys of a table that names a rule module (ADR 0017 §1), so every such table reads them alike. |
| [SeedConfig](../types/io.github.tlaplus.hardening.config.SeedConfig.md) | record | config | The `[seeds]` table (ADR 0026): every random seed a run uses. |
| [StageLimits](../types/io.github.tlaplus.hardening.config.StageLimits.md) | interface | other | The limits every configured tool stage takes: its result capacity and a per-input time limit. |
| [**TomlConfig** ★](../types/io.github.tlaplus.hardening.config.TomlConfig.md) | class | codec | Reads and writes the strict `config.toml` format used by a corpus. |
| [ToolJar](../types/io.github.tlaplus.hardening.config.ToolJar.md) | enum | other | A checker distribution that a corpus copies into its `tools/` directory, so its entries keep being checked, and its libraries typed, with the release they were admitted under (ADR 0025 §3). |
| [ToolsConfig](../types/io.github.tlaplus.hardening.config.ToolsConfig.md) | record | config | The tools a corpus checks and types with: the JARs of the `[tools]` table (ADR 0025 §3), and the generic checker of the `[generic]` table (ADR 0033). |
| [**WorkflowConfig** ★](../types/io.github.tlaplus.hardening.config.WorkflowConfig.md) | record | config | Global and per-stage limits for the implemented fuzzing workflow. |

## Decisions

- [ADR 0010: Generational mutation](https://github.com/tlaplus/model-checker-hardening/blob/ae70e39bfce8348a6fa41c8b322e97de4914c14c/docs/decisions/0010-mutation.md)
- [ADR 0013: Behaviour archive and operator-edge coverage](https://github.com/tlaplus/model-checker-hardening/blob/ae70e39bfce8348a6fa41c8b322e97de4914c14c/docs/decisions/0013-behaviour-archive-and-operator-coverage.md)
- [ADR 0016: Metamorphic testing](https://github.com/tlaplus/model-checker-hardening/blob/ae70e39bfce8348a6fa41c8b322e97de4914c14c/docs/decisions/0016-metamorphic-testing.md)
- [ADR 0017: Rewrite rules as a TLA+ library](https://github.com/tlaplus/model-checker-hardening/blob/ae70e39bfce8348a6fa41c8b322e97de4914c14c/docs/decisions/0017-rewrite-rule-library.md)
- [ADR 0023: Graph-based testing](https://github.com/tlaplus/model-checker-hardening/blob/ae70e39bfce8348a6fa41c8b322e97de4914c14c/docs/decisions/0023-graph-based-testing.md)
- [ADR 0025: Self-contained corpora, chosen at `init`](https://github.com/tlaplus/model-checker-hardening/blob/ae70e39bfce8348a6fa41c8b322e97de4914c14c/docs/decisions/0025-self-contained-corpora.md)
- [ADR 0026: Reproducible runs: seeds chosen at `init`, `run --continue`](https://github.com/tlaplus/model-checker-hardening/blob/ae70e39bfce8348a6fa41c8b322e97de4914c14c/docs/decisions/0026-reproducible-runs.md)
- [ADR 0027: Metamorphic testing of temporal properties](https://github.com/tlaplus/model-checker-hardening/blob/ae70e39bfce8348a6fa41c8b322e97de4914c14c/docs/decisions/0027-temporal-metamorphic-testing.md)
- [ADR 0033: A generic checker for TLC- and Apalache-compatible tools](https://github.com/tlaplus/model-checker-hardening/blob/ae70e39bfce8348a6fa41c8b322e97de4914c14c/docs/decisions/0033-generic-checker.md)
