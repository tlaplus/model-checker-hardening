# `LibrarySources`

`io.github.tlaplus.hardening.workflow.library` · class · other · [source](https://github.com/tlaplus/model-checker-hardening/blob/5ee5d98a143c3dd51aad112ee925d4fdeced4782/src/main/java/io/github/tlaplus/hardening/workflow/library/LibrarySources.java#L21) · module [workflow](../modules/workflow.md)

Materializes an ordered module search path as one source-only snapshot: for SANY in Apalache's library preparation, and for a generic checker, which finds modules only beside the generated one.

| Direction | Relation | Type | Summary |
|---|---|---|---|
| → | depends | [OperatorId](io.github.tlaplus.hardening.gen.library.OperatorId.md) | Case-sensitive identity of an exported operator, independent of its generated name. |
| → | depends | [StandardModuleResources](io.github.tlaplus.hardening.workflow.worker.StandardModuleResources.md) | Verifies that generated specifications can resolve their packaged standard modules. |
| ← | depends | [GenericLibraryModules](io.github.tlaplus.hardening.workflow.generic.GenericLibraryModules.md) | The TLA+ modules of the operator library's classpath, which a generated module instantiates through an instance- or diff-linked operator. |
| ← | depends | [LibraryPreparation](io.github.tlaplus.hardening.workflow.library.LibraryPreparation.md) | Prepares custom libraries once before decoding; no importer/typechecker Maven dependency. |
| ← | depends | [RuleLibraryPreparation](io.github.tlaplus.hardening.workflow.library.RuleLibraryPreparation.md) | Loads a rule module once, before decoding (ADR 0017 §1, §6): the rewrites of a metamorphic run, its temporal rewrites (ADR 0027 §1), or the edge guards of graph inputs (ADR 0023 §6). |
