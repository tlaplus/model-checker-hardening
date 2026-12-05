# `GenericInvocation`

`io.github.tlaplus.hardening.workflow.generic` · record · model · [source](https://github.com/tlaplus/model-checker-hardening/blob/babdf1233a5ea34704c969b307f1c77b419d94e7/src/main/java/io/github/tlaplus/hardening/workflow/generic/GenericInvocation.java#L27) · module [workflow](../modules/workflow.md)

The files and the command line of one generic checker invocation in its working directory (ADR 0033 §3, §4).

**Decisions:** [ADR 0033: A generic checker for TLC- and Apalache-compatible tools](https://github.com/tlaplus/model-checker-hardening/blob/babdf1233a5ea34704c969b307f1c77b419d94e7/docs/decisions/0033-generic-checker.md)

```mermaid
classDiagram
  class GenericInvocation {
    <<model>>
  }
  class CheckRequest {
    <<record>>
  }
  class GenericPlaceholder {
    <<enum>>
  }
  GenericInvocation --> CheckRequest : has
  GenericInvocation ..> GenericPlaceholder : uses
```

The diagram draws 2 of 6 relations; the table lists them all.

| Direction | Relation | Type | Summary |
|---|---|---|---|
| → | has | [CheckRequest](io.github.tlaplus.hardening.workflow.worker.CheckRequest.md) | What a checker is asked about one assembled module. |
| → | uses | [GenericPlaceholder](io.github.tlaplus.hardening.config.GenericPlaceholder.md) | A placeholder in `[generic] arguments` (ADR 0033 §3), written `{name}`. |
| → | depends | [ApalacheArguments](io.github.tlaplus.hardening.workflow.apalache.ApalacheArguments.md) | The Apalache command line for one checked module. |
| → | depends | [FuzzInputModule](io.github.tlaplus.hardening.workflow.spec.FuzzInputModule.md) | Assembles the module checked by the parser and model-checker stages. |
| → | depends | [CheckKind](io.github.tlaplus.hardening.workflow.worker.CheckKind.md) | What one checker invocation checks in an assembled module: which side's specification it explores, and whether it checks the invariant, the action invariant of a metamorphic module and a temporal property. |
| ← | depends | [GenericCheckerBackend](io.github.tlaplus.hardening.workflow.generic.GenericCheckerBackend.md) | Runs the generic checker of ADR 0033 as one native process per input, the lifecycle `ToolBackend` describes for TLC, but without a JVM. |
