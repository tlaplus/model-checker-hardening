# `DamagedEntrySweep`

`io.github.tlaplus.hardening.corpus` · class · other · [source](https://github.com/tlaplus/model-checker-hardening/blob/f1a0d2684a60bc13a64df5a4479b7aab67c60370/src/main/java/io/github/tlaplus/hardening/corpus/DamagedEntrySweep.java#L31) · module [corpus](../modules/corpus.md)

Deletes the corpus entries that cannot be read back, as a power loss can leave them, so that startup recovery can run again.

```mermaid
classDiagram
  class DamagedEntrySweep
  class CorpusEntries
  class CorpusLayout {
    <<store>>
  }
  class DamagedEntry {
    <<record>>
  }
  DamagedEntrySweep --> CorpusEntries : has
  DamagedEntrySweep --> CorpusLayout : has
  DamagedEntrySweep ..> DamagedEntry : uses
```

The diagram draws 3 of 7 relations; the table lists them all.

| Direction | Relation | Type | Summary |
|---|---|---|---|
| → | has | [CorpusEntries](io.github.tlaplus.hardening.corpus.CorpusEntries.md) | Reads corpus entries and states what makes one valid: a decodable CBOR envelope holding an expression, a name that matches its payload digest, a payload the caller's validator accepts, and stage metadata consistent with the directory the entry sits in. |
| → | has | [CorpusLayout](io.github.tlaplus.hardening.corpus.CorpusLayout.md) | Where one corpus keeps its files, how an entry is named, and how a file is written into it. |
| → | uses | [DamagedEntry](io.github.tlaplus.hardening.corpus.DamagedEntry.md) | A file that `CorpusDirectory.removeDamagedEntries` deleted, and why. |
| → | depends | [Diagnostics](io.github.tlaplus.hardening.common.Diagnostics.md) | Human-readable diagnostic formatting for failures. |
| → | depends | [CorpusException](io.github.tlaplus.hardening.corpus.CorpusException.md) | Reports an invalid corpus layout or corpus entry. |
| → | depends | [CorpusPath](io.github.tlaplus.hardening.corpus.CorpusPath.md) | A fixed path in the on-disk corpus layout. |
| ← | depends | [CorpusDirectory](io.github.tlaplus.hardening.corpus.CorpusDirectory.md) | Owns the on-disk layout and integrity checks for one FuzzTLA corpus. |
