# `GenericCommand`

`io.github.tlaplus.hardening.config` · record · config · [source](https://github.com/tlaplus/model-checker-hardening/blob/36f160b8aecfa6ef884b7816a167985517e72fae/src/main/java/io/github/tlaplus/hardening/config/GenericCommand.java#L18) · module [config](../modules/config.md)

Executable, argument templates of its phases, companion files, scheduling and persistent cache root of a generic tool.

```mermaid
classDiagram
  class GenericCommand {
    <<config>>
  }
  class GenericParallelism {
    <<enum>>
  }
  class GenericPhases {
    <<config>>
  }
  class GenericCheckerConfig {
    <<config>>
  }
  GenericCommand --> GenericParallelism : has
  GenericCommand --> GenericPhases : has
  GenericCheckerConfig --> GenericCommand : has
```

The diagram draws 3 of 8 relations; the table lists them all.

| Direction | Relation | Type | Summary |
|---|---|---|---|
| → | has | [GenericParallelism](io.github.tlaplus.hardening.config.GenericParallelism.md) | Whether stage workers count concurrent processes or threads within each invocation. |
| → | has | [GenericPhases](io.github.tlaplus.hardening.config.GenericPhases.md) | The argument templates of a generic tool's two phases (ADR 0033, revision of 2026-12-04). |
| ← | has | [GenericCheckerConfig](io.github.tlaplus.hardening.config.GenericCheckerConfig.md) | The `[generic]` table (ADR 0033 §1): a model checker that claims compatibility with TLC or Apalache, run as a native process for each input. |
| ← | depends | [ConfigSchema](io.github.tlaplus.hardening.config.ConfigSchema.md) | The declaration of every key in `config.toml`: where it lives, what it means, how its value is read, and how it is written back. |
| ← | depends | [CorpusTools](io.github.tlaplus.hardening.workflow.CorpusTools.md) | The tool JARs a corpus runs (ADR 0025 §3): those of its `[tools]` table, or the ones staged with FuzzTLA for a tool the table leaves out. |
| ← | depends | [GenericCacheSlots](io.github.tlaplus.hardening.workflow.generic.GenericCacheSlots.md) | The persistent directories that `{cache}` names: `&lt;root&gt;/slot-&lt;k&gt;`, each used by one invocation at a time and kept between invocations and runs. |
| ← | depends | [GenericCheckerBackend](io.github.tlaplus.hardening.workflow.generic.GenericCheckerBackend.md) | Runs the generic checker of ADR 0033 as one native process per input, the lifecycle `ToolBackend` describes for TLC, but without a JVM. |
| ← | depends | [LibraryInstall](io.github.tlaplus.hardening.workflow.library.LibraryInstall.md) | Copies into a new corpus every file its configuration names (ADR 0025 §2, §3), so the corpus keeps the releases it was initialized with: the classpath of the operator library, of the rewrite rules and of the edge guards goes to `tla/`. |
