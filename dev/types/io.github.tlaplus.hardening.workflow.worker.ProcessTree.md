# `ProcessTree`

`io.github.tlaplus.hardening.workflow.worker` · class · other · [source](https://github.com/tlaplus/model-checker-hardening/blob/ae70e39bfce8348a6fa41c8b322e97de4914c14c/src/main/java/io/github/tlaplus/hardening/workflow/worker/ProcessTree.java#L11) · module [workflow](../modules/workflow.md)

Retains descendants before stopping a finite tool, including compilers and model runners.

| Direction | Relation | Type | Summary |
|---|---|---|---|
| ← | depends | [OneShotTool](io.github.tlaplus.hardening.workflow.worker.OneShotTool.md) | A finite CLI invocation, unlike protocol workers which serve a sequence of per-input requests. |
