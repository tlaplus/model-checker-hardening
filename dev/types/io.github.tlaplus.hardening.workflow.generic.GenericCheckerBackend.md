# `GenericCheckerBackend`

`io.github.tlaplus.hardening.workflow.generic` · class · adapter · key · [source](https://github.com/tlaplus/model-checker-hardening/blob/ae70e39bfce8348a6fa41c8b322e97de4914c14c/src/main/java/io/github/tlaplus/hardening/workflow/generic/GenericCheckerBackend.java#L56) · module [workflow](../modules/workflow.md)

Runs the generic checker of ADR 0033 as one native process per input, the lifecycle `ToolBackend` describes for TLC, but without a JVM.

**Decisions:** [ADR 0033: A generic checker for TLC- and Apalache-compatible tools](https://github.com/tlaplus/model-checker-hardening/blob/ae70e39bfce8348a6fa41c8b322e97de4914c14c/docs/decisions/0033-generic-checker.md)

```mermaid
classDiagram
  class GenericCheckerBackend {
    <<adapter>>
  }
  class ToolBackend {
    <<contract>>
  }
  class CheckerStageConfig {
    <<record>>
  }
  class GenericCheckerConfig {
    <<config>>
  }
  class CorpusStage {
    <<model>>
  }
  class GenericCacheSlots {
    <<store>>
  }
  class GenericConvention {
    <<policy>>
  }
  class GenericLibraryModules
  class MemoryScope {
    <<record>>
  }
  class SpecArtifact {
    <<model>>
  }
  class ToolWorker {
    <<contract>>
  }
  class ToolInput {
    <<model>>
  }
  class ToolResult {
    <<model>>
  }
  ToolBackend <|.. GenericCheckerBackend
  GenericCheckerBackend --> CheckerStageConfig : has
  GenericCheckerBackend --> GenericCheckerConfig : has
  GenericCheckerBackend --> CorpusStage : has
  GenericCheckerBackend --> GenericCacheSlots : has
  GenericCheckerBackend --> GenericConvention : has
  GenericCheckerBackend --> GenericLibraryModules : has
  GenericCheckerBackend --> MemoryScope : has
  GenericCheckerBackend ..> SpecArtifact : uses
  GenericCheckerBackend ..> ToolWorker : uses
  GenericCheckerBackend ..> ToolInput : uses
  GenericCheckerBackend ..> ToolResult : uses
```

The diagram draws 12 of 32 relations; the table lists them all.

| Direction | Relation | Type | Summary |
|---|---|---|---|
| → | implements | [ToolBackend](io.github.tlaplus.hardening.workflow.tool.ToolBackend.md) | Tool-specific behavior injected into the shared `ToolStage`. |
| → | has | [CheckerStageConfig](io.github.tlaplus.hardening.config.CheckerStageConfig.md) | Capacity and resource limits for one model-checker stage. |
| → | has | [GenericCheckerConfig](io.github.tlaplus.hardening.config.GenericCheckerConfig.md) | The `[generic]` table (ADR 0033 §1): a model checker that claims compatibility with TLC or Apalache, run as a native process for each input. |
| → | has | [CorpusStage](io.github.tlaplus.hardening.corpus.CorpusStage.md) | One implemented stage of the fuzzing pipeline, and the corpus directories it owns. |
| → | has | [GenericCacheSlots](io.github.tlaplus.hardening.workflow.generic.GenericCacheSlots.md) | The persistent directories that `{cache}` names: `&lt;root&gt;/slot-&lt;k&gt;`, each used by one invocation at a time and kept between invocations and runs. |
| → | has | [GenericConvention](io.github.tlaplus.hardening.workflow.generic.GenericConvention.md) | What a compatibility means to the generic checker (ADR 0033 §2): the configuration file written as `{config}`, how an exit status becomes a verdict, and how to extract exploration metrics (§5) and failure detail from the tool's output. |
| → | has | [GenericLibraryModules](io.github.tlaplus.hardening.workflow.generic.GenericLibraryModules.md) | The TLA+ modules of the operator library's classpath, which a generated module instantiates through an instance- or diff-linked operator. |
| → | has | [MemoryScope](io.github.tlaplus.hardening.workflow.worker.MemoryScope.md) | Bounds the memory of a native child process: the process runs in a transient systemd user scope whose `memory.max` is the limit and whose swap limit is zero (ADR 0033 §9). |
| → | uses | [SpecArtifact](io.github.tlaplus.hardening.workflow.spec.SpecArtifact.md) | One assembled module, what its checkers are asked about it, and what its decoder produced. |
| → | uses | [ToolWorker](io.github.tlaplus.hardening.workflow.tool.ToolWorker.md) | Worker-local tool state used for one or more sequential inputs. |
| → | uses | [ToolInput](io.github.tlaplus.hardening.workflow.worker.ToolInput.md) | One rendered specification and what the receiving checker is asked about it. |
| → | uses | [ToolResult](io.github.tlaplus.hardening.workflow.worker.ToolResult.md) | One request result returned by an isolated tool worker. |
| → | depends | [Diagnostics](io.github.tlaplus.hardening.common.Diagnostics.md) | Human-readable diagnostic formatting for failures. |
| → | depends | [FileTrees](io.github.tlaplus.hardening.common.FileTrees.md) | File-tree operations shared by the corpus and by isolated worker processes. |
| → | depends | [Preconditions](io.github.tlaplus.hardening.common.Preconditions.md) | Shared validation of method and constructor arguments. |
| → | depends | [GenericCapabilities](io.github.tlaplus.hardening.config.GenericCapabilities.md) | What a generic checker supports of the reference checker's conventions (ADR 0033 §7, §8). |
| → | depends | [GenericCommand](io.github.tlaplus.hardening.config.GenericCommand.md) | Executable, argument templates of its phases, companion files, scheduling and persistent cache root of a generic tool. |
| → | depends | [GenericCompatibility](io.github.tlaplus.hardening.config.GenericCompatibility.md) | The reference checker whose conventions a generic checker follows (ADR 0033 §2): the configuration file FuzzTLA writes for it and how its exit status becomes a verdict. |
| → | depends | [GenericErrors](io.github.tlaplus.hardening.config.GenericErrors.md) | How much of a generic checker's exit status the aggregator compares (ADR 0033 §7). |
| → | depends | [GenericParallelism](io.github.tlaplus.hardening.config.GenericParallelism.md) | Whether stage workers count concurrent processes or threads within each invocation. |
| → | depends | [GenericPhases](io.github.tlaplus.hardening.config.GenericPhases.md) | The argument templates of a generic tool's two phases (ADR 0033, revision of 2026-12-04). |
| → | depends | [GenericPlaceholder](io.github.tlaplus.hardening.config.GenericPlaceholder.md) | A placeholder in `[generic] arguments` (ADR 0033 §3), written `{name}`. |
| → | depends | [WorkflowException](io.github.tlaplus.hardening.workflow.WorkflowException.md) | Reports an infrastructure or lifecycle failure in a fuzzing workflow. |
| → | depends | [ApalacheIrJson](io.github.tlaplus.hardening.workflow.apalache.ApalacheIrJson.md) | Renders an assembled module as the typed Apalache IR JSON that Apalache consumes. |
| → | depends | [GenericInvocation](io.github.tlaplus.hardening.workflow.generic.GenericInvocation.md) | The files and the command line of one generic checker invocation in its working directory (ADR 0033 §3, §4). |
| → | depends | [SpecText](io.github.tlaplus.hardening.workflow.spec.SpecText.md) | Renders an assembled module as the TLA+ source that the parser and TLC consume. |
| → | depends | [PropertyRunsVerdict](io.github.tlaplus.hardening.workflow.tool.PropertyRunsVerdict.md) | Folds the relation run of a metamorphic module and its two property runs into the one outcome of a checker stage (ADR 0027 §4, ADR 0029 §1). |
| → | depends | [CheckKind](io.github.tlaplus.hardening.workflow.worker.CheckKind.md) | What one checker invocation checks in an assembled module: which side's specification it explores, and whether it checks the invariant, the action invariant of a metamorphic module and a temporal property. |
| → | depends | [CheckRequest](io.github.tlaplus.hardening.workflow.worker.CheckRequest.md) | What a checker is asked about one assembled module. |
| → | depends | [OneShotTool](io.github.tlaplus.hardening.workflow.worker.OneShotTool.md) | A finite CLI invocation, unlike protocol workers which serve a sequence of per-input requests. |
| → | depends | [StageOutcome](io.github.tlaplus.hardening.workflow.worker.StageOutcome.md) | Common result of processing one input in a checking stage. |
| ← | depends | [CheckerBackends](io.github.tlaplus.hardening.workflow.CheckerBackends.md) | How each model-checker stage builds its backend for one invocation. |
