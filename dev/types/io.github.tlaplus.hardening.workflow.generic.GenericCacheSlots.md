# `GenericCacheSlots`

`io.github.tlaplus.hardening.workflow.generic` · class · store · [source](https://github.com/tlaplus/model-checker-hardening/blob/84debf755824a51797bf5afdf207ccbfef52c981/src/main/java/io/github/tlaplus/hardening/workflow/generic/GenericCacheSlots.java#L24) · module [workflow](../modules/workflow.md)

The persistent directories that `{cache}` names: `&lt;root&gt;/slot-&lt;k&gt;`, each used by one invocation at a time and kept between invocations and runs.

```mermaid
classDiagram
  class GenericCacheSlots {
    <<store>>
  }
  class GenericCheckerBackend {
    <<adapter>>
  }
  class GenericCheckerConfig {
    <<config>>
  }
  GenericCheckerBackend --> GenericCacheSlots : has
  GenericCacheSlots ..> GenericCheckerConfig : uses
```

The diagram draws 2 of 3 relations; the table lists them all.

| Direction | Relation | Type | Summary |
|---|---|---|---|
| ← | has | [GenericCheckerBackend](io.github.tlaplus.hardening.workflow.generic.GenericCheckerBackend.md) | Runs the generic checker of ADR 0033 as one native process per input, the lifecycle `ToolBackend` describes for TLC, but without a JVM. |
| → | uses | [GenericCheckerConfig](io.github.tlaplus.hardening.config.GenericCheckerConfig.md) | The `[generic]` table (ADR 0033 §1): a model checker that claims compatibility with TLC or Apalache, run as a native process for each input. |
| → | depends | [GenericCommand](io.github.tlaplus.hardening.config.GenericCommand.md) | Executable, argument templates of its phases, companion files, scheduling and persistent cache root of a generic tool. |
