# `GenericLibraryModules`

`io.github.tlaplus.hardening.workflow.generic` · class · other · [source](https://github.com/tlaplus/model-checker-hardening/blob/56a916e94c8ff74d95304141fa70e688a44e13ef/src/main/java/io/github/tlaplus/hardening/workflow/generic/GenericLibraryModules.java#L16) · module [workflow](../modules/workflow.md)

The TLA+ modules of the operator library's classpath, which a generated module instantiates through an instance- or diff-linked operator.

```mermaid
classDiagram
  class GenericLibraryModules
  class GenericCheckerBackend {
    <<adapter>>
  }
  GenericCheckerBackend --> GenericLibraryModules : has
```

The diagram draws 1 of 3 relations; the table lists them all.

| Direction | Relation | Type | Summary |
|---|---|---|---|
| ← | has | [GenericCheckerBackend](io.github.tlaplus.hardening.workflow.generic.GenericCheckerBackend.md) | Runs the generic checker of ADR 0033 as one native process per input, the lifecycle `ToolBackend` describes for TLC, but without a JVM. |
| → | depends | [LibrarySources](io.github.tlaplus.hardening.workflow.library.LibrarySources.md) | Materializes an ordered module search path as one source-only snapshot: for SANY in Apalache's library preparation, and for a generic checker, which finds modules only beside the generated one. |
| ← | depends | [CheckerBackends](io.github.tlaplus.hardening.workflow.CheckerBackends.md) | How each model-checker stage builds its backend for one invocation. |
