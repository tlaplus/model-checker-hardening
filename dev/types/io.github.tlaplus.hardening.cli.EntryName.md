# `EntryName`

`io.github.tlaplus.hardening.cli` · class · other · [source](https://github.com/tlaplus/model-checker-hardening/blob/6197d213a7aa954aa4053ee5e942b171c77ade7c/src/main/java/io/github/tlaplus/hardening/cli/EntryName.java#L6) · module [cli](../modules/cli.md)

Names derived from the file of a corpus entry.

| Direction | Relation | Type | Summary |
|---|---|---|---|
| ← | depends | [EntryExport](io.github.tlaplus.hardening.cli.EntryExport.md) | Writes corpus entries as the files TLC checks, all in one JVM: per entry a directory named after the entry's file, with the module and one configuration per TLC invocation, `run1.cfg`, `run2.cfg` and so on. |
| ← | depends | [ShrinkCommand](io.github.tlaplus.hardening.cli.ShrinkCommand.md) | `fuzztla shrink`: reduces a metamorphic counterexample with `MetamorphicShrinker` (ADR 0016). |
