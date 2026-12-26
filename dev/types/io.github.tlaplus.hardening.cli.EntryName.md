# `EntryName`

`io.github.tlaplus.hardening.cli` · class · other · [source](https://github.com/tlaplus/model-checker-hardening/blob/cbbb3606c0a374b9a14850a7585b0513f6be1612/src/main/java/io/github/tlaplus/hardening/cli/EntryName.java#L6) · module [cli](../modules/cli.md)

Names derived from the file of a corpus entry.

| Direction | Relation | Type | Summary |
|---|---|---|---|
| ← | depends | [EntryExport](io.github.tlaplus.hardening.cli.EntryExport.md) | Writes corpus entries as the files TLC checks, all in one JVM: per entry a directory named after the entry's file, with the module and one configuration per TLC invocation, `run1.cfg`, `run2.cfg` and so on. |
| ← | depends | [ShrinkCommand](io.github.tlaplus.hardening.cli.ShrinkCommand.md) | `fuzztla shrink`: reduces a metamorphic counterexample with `MetamorphicShrinker` (ADR 0016). |
