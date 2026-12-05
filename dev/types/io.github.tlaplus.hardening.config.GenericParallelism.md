# `GenericParallelism`

`io.github.tlaplus.hardening.config` · enum · other · [source](https://github.com/tlaplus/model-checker-hardening/blob/20b07c6da99d20caba92b0fd39d7269e829a1022/src/main/java/io/github/tlaplus/hardening/config/GenericParallelism.java#L4) · module [config](../modules/config.md)

Whether stage workers count concurrent processes or threads within each invocation.

```mermaid
classDiagram
  class GenericParallelism {
    <<enum>>
  }
  class GenericCommand {
    <<config>>
  }
  class ConfigSchema {
    <<config>>
  }
  class ConfigValueType {
    <<record>>
  }
  GenericCommand --> GenericParallelism : has
  ConfigSchema ..> GenericParallelism : uses
  ConfigValueType ..> GenericParallelism : uses
```

The diagram draws 3 of 5 relations; the table lists them all.

| Direction | Relation | Type | Summary |
|---|---|---|---|
| ← | has | [GenericCommand](io.github.tlaplus.hardening.config.GenericCommand.md) | Executable, argument templates of its phases, companion files, scheduling and persistent cache root of a generic tool. |
| ← | uses | [ConfigSchema](io.github.tlaplus.hardening.config.ConfigSchema.md) | The declaration of every key in `config.toml`: where it lives, what it means, how its value is read, and how it is written back. |
| ← | uses | [ConfigValueType](io.github.tlaplus.hardening.config.ConfigValueType.md) | How the value of one configuration key is read from TOML and written back as TOML syntax. |
| ← | depends | [GenericCheckerConfig](io.github.tlaplus.hardening.config.GenericCheckerConfig.md) | The `[generic]` table (ADR 0033 §1): a model checker that claims compatibility with TLC or Apalache, run as a native process for each input. |
| ← | depends | [GenericCheckerBackend](io.github.tlaplus.hardening.workflow.generic.GenericCheckerBackend.md) | Runs the generic checker of ADR 0033 as one native process per input, the lifecycle `ToolBackend` describes for TLC, but without a JVM. |
