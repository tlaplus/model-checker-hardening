# `OneShotTool`

`io.github.tlaplus.hardening.workflow.worker` · class · other · [source](https://github.com/tlaplus/model-checker-hardening/blob/e6228c6ef543f6a5b2305d0aaf8862ff3f79a819/src/main/java/io/github/tlaplus/hardening/workflow/worker/OneShotTool.java#L12) · module [workflow](../modules/workflow.md)

A finite CLI invocation, unlike protocol workers which serve a sequence of per-input requests.

| Direction | Relation | Type | Summary |
|---|---|---|---|
| → | depends | [WorkflowException](io.github.tlaplus.hardening.workflow.WorkflowException.md) | Reports an infrastructure or lifecycle failure in a fuzzing workflow. |
| → | depends | [BoundedOutputCapture](io.github.tlaplus.hardening.workflow.worker.BoundedOutputCapture.md) | Continuously drains a process stream while retaining only a bounded prefix. |
| → | depends | [WorkerLaunch](io.github.tlaplus.hardening.workflow.worker.WorkerLaunch.md) | Brings one isolated worker up: private scratch storage, a private loopback listener, the child JVM, and an authenticated control connection. |
| ← | depends | [GenericCheckerBackend](io.github.tlaplus.hardening.workflow.generic.GenericCheckerBackend.md) | Runs the generic checker of ADR 0033 as one native process per input, the lifecycle `ToolBackend` describes for TLC, but without a JVM. |
| ← | depends | [LibraryTypechecker](io.github.tlaplus.hardening.workflow.library.LibraryTypechecker.md) | Finite, isolated Snowcat invocation producing a typed module rather than a checker verdict. |
| ← | depends | [MemoryScope](io.github.tlaplus.hardening.workflow.worker.MemoryScope.md) | Bounds the memory of a native child process: the process runs in a transient systemd user scope whose `memory.max` is the limit and whose swap limit is zero (ADR 0033 §9). |
