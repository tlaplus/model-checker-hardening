# `GenericPhases`

`io.github.tlaplus.hardening.config` · record · config · [source](https://github.com/tlaplus/model-checker-hardening/blob/a083459ab3facdeb0c901c9149274f4c37b6b25b/src/main/java/io/github/tlaplus/hardening/config/GenericPhases.java#L21) · module [config](../modules/config.md)

The argument templates of a generic tool's two phases (ADR 0033, revision of 2026-12-04).

**Decisions:** [ADR 0033: A generic checker for TLC- and Apalache-compatible tools](https://github.com/tlaplus/model-checker-hardening/blob/a083459ab3facdeb0c901c9149274f4c37b6b25b/docs/decisions/0033-generic-checker.md)

```mermaid
classDiagram
  class GenericPhases {
    <<config>>
  }
  class GenericCommand {
    <<config>>
  }
  class GenericPlaceholder {
    <<enum>>
  }
  GenericCommand --> GenericPhases : has
  GenericPhases ..> GenericPlaceholder : uses
```

The diagram draws 2 of 6 relations; the table lists them all.

| Direction | Relation | Type | Summary |
|---|---|---|---|
| ← | has | [GenericCommand](io.github.tlaplus.hardening.config.GenericCommand.md) | Executable, argument templates of its phases, companion files, scheduling and persistent cache root of a generic tool. |
| → | uses | [GenericPlaceholder](io.github.tlaplus.hardening.config.GenericPlaceholder.md) | A placeholder in `[generic] arguments` (ADR 0033 §3), written `{name}`. |
| → | depends | [Preconditions](io.github.tlaplus.hardening.common.Preconditions.md) | Shared validation of method and constructor arguments. |
| ← | depends | [ConfigSchema](io.github.tlaplus.hardening.config.ConfigSchema.md) | The declaration of every key in `config.toml`: where it lives, what it means, how its value is read, and how it is written back. |
| ← | depends | [GenericCheckerConfig](io.github.tlaplus.hardening.config.GenericCheckerConfig.md) | The `[generic]` table (ADR 0033 §1): a model checker that claims compatibility with TLC or Apalache, run as a native process for each input. |
| ← | depends | [GenericCheckerBackend](io.github.tlaplus.hardening.workflow.generic.GenericCheckerBackend.md) | Runs the generic checker of ADR 0033 as one native process per input, the lifecycle `ToolBackend` describes for TLC, but without a JVM. |
