# `DamagedEntry`

`io.github.tlaplus.hardening.corpus` · record · other · [source](https://github.com/tlaplus/model-checker-hardening/blob/2fed24303f57b4ae069a871d61c35b71cd6497c2/src/main/java/io/github/tlaplus/hardening/corpus/DamagedEntry.java#L13) · module [corpus](../modules/corpus.md)

A file that `CorpusDirectory.removeDamagedEntries` deleted, and why.

```mermaid
classDiagram
  class DamagedEntry {
    <<record>>
  }
  class CorpusDirectory {
    <<facade>>
  }
  class DamagedEntrySweep
  CorpusDirectory ..> DamagedEntry : uses
  DamagedEntrySweep ..> DamagedEntry : uses
```

The diagram draws 2 of 3 relations; the table lists them all.

| Direction | Relation | Type | Summary |
|---|---|---|---|
| ← | uses | [CorpusDirectory](io.github.tlaplus.hardening.corpus.CorpusDirectory.md) | Owns the on-disk layout and integrity checks for one FuzzTLA corpus. |
| ← | uses | [DamagedEntrySweep](io.github.tlaplus.hardening.corpus.DamagedEntrySweep.md) | Deletes the corpus entries that cannot be read back, as a power loss can leave them, so that startup recovery can run again. |
| ← | depends | [RunCommand](io.github.tlaplus.hardening.cli.RunCommand.md) | `fuzztla run`: reads a corpus configuration and runs `WorkflowRunner` with live progress output. |
