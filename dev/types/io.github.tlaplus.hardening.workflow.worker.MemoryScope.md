# `MemoryScope`

`io.github.tlaplus.hardening.workflow.worker` · record · other · [source](https://github.com/tlaplus/model-checker-hardening/blob/babdf1233a5ea34704c969b307f1c77b419d94e7/src/main/java/io/github/tlaplus/hardening/workflow/worker/MemoryScope.java#L27) · module [workflow](../modules/workflow.md)

Bounds the memory of a native child process: the process runs in a transient systemd user scope whose `memory.max` is the limit and whose swap limit is zero (ADR 0033 §9).

**Decisions:** [ADR 0033: A generic checker for TLC- and Apalache-compatible tools](https://github.com/tlaplus/model-checker-hardening/blob/babdf1233a5ea34704c969b307f1c77b419d94e7/docs/decisions/0033-generic-checker.md)

```mermaid
classDiagram
  class MemoryScope {
    <<record>>
  }
  class GenericCheckerBackend {
    <<adapter>>
  }
  GenericCheckerBackend --> MemoryScope : has
```

The diagram draws 1 of 4 relations; the table lists them all.

| Direction | Relation | Type | Summary |
|---|---|---|---|
| ← | has | [GenericCheckerBackend](io.github.tlaplus.hardening.workflow.generic.GenericCheckerBackend.md) | Runs the generic checker of ADR 0033 as one native process per input, the lifecycle `ToolBackend` describes for TLC, but without a JVM. |
| → | depends | [Preconditions](io.github.tlaplus.hardening.common.Preconditions.md) | Shared validation of method and constructor arguments. |
| → | depends | [WorkflowException](io.github.tlaplus.hardening.workflow.WorkflowException.md) | Reports an infrastructure or lifecycle failure in a fuzzing workflow. |
| → | depends | [OneShotTool](io.github.tlaplus.hardening.workflow.worker.OneShotTool.md) | A finite CLI invocation, unlike protocol workers which serve a sequence of per-input requests. |
