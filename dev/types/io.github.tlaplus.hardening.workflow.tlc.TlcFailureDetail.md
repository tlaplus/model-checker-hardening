# `TlcFailureDetail`

`io.github.tlaplus.hardening.workflow.tlc` · class · other · [source](https://github.com/tlaplus/model-checker-hardening/blob/20b07c6da99d20caba92b0fd39d7269e829a1022/src/main/java/io/github/tlaplus/hardening/workflow/tlc/TlcFailureDetail.java#L18) · module [workflow](../modules/workflow.md)

Extracts bounded human-readable context from TLC diagnostics.

**Decisions:** [ADR 0033: A generic checker for TLC- and Apalache-compatible tools](https://github.com/tlaplus/model-checker-hardening/blob/20b07c6da99d20caba92b0fd39d7269e829a1022/docs/decisions/0033-generic-checker.md)

| Direction | Relation | Type | Summary |
|---|---|---|---|
| → | depends | [CheckerFailure](io.github.tlaplus.hardening.checker.CheckerFailure.md) | A stable checker failure code with optional bounded diagnostic context. |
| ← | depends | [GenericConvention](io.github.tlaplus.hardening.workflow.generic.GenericConvention.md) | What a compatibility means to the generic checker (ADR 0033 §2): the configuration file written as `{config}`, how an exit status becomes a verdict, and how to extract exploration metrics (§5) and failure detail from the tool's output. |
| ← | depends | [TlcCheckerBackend](io.github.tlaplus.hardening.workflow.tlc.TlcCheckerBackend.md) | Adapts fresh isolated TLC invocations to the shared tool stage. |
