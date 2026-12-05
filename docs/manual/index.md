# FuzzTLA

FuzzTLA tests the TLA<sup>+</sup> model checkers [TLC](https://github.com/tlaplus/tlaplus)
and [Apalache](https://github.com/apalache-mc/apalache). It generates random
TLA<sup>+</sup> specifications, checks each one with both tools, and keeps every
specification on which they disagree, fail or crash. A campaign therefore finds
defects in either checker and documents where their semantics differ.

!!! note "Under active development"
    Input and output formats, configuration keys and corpus layouts may change without
    notice. Initialize a new corpus after upgrading FuzzTLA.

## How it works

```mermaid
flowchart LR
  G[Generate typed IR] -->|TLA+ source| P[Parse with SANY]
  G -->|TLA+ source| T[TLC]
  G -->|Typed IR JSON| A[Apalache]
  P -. pass required .-> T
  P -. pass required .-> A
  T --> C[Compare verdicts]
  A --> C
  C --> Q[Select inputs for mutation]
  Q -. next generation .-> G
```

1. **Generate.** FuzzTLA turns random bytes into a typed intermediate representation
   (IR) of a TLA<sup>+</sup> module. The same bytes always produce the same module.
2. **Parse.** SANY must accept the rendered TLA<sup>+</sup> source before either
   checker runs. Neither checker receives SANY's parse tree.
3. **Check.** Each checker stage regenerates the module from the same input bytes.
   TLC reads TLA<sup>+</sup> source, while Apalache reads the typed IR directly as
   JSON. They check the same `Init`, `Next` and invariant independently and in parallel.
4. **Compare.** If the verdicts differ, for example a pass against a counterexample,
   the entry is a *disagreement*.
5. **Select and mutate.** Agreeing entries that exercise the checkers well seed the
   next generation of inputs.

Every input, verdict and diagnostic is stored in a *corpus*, a directory you can resume,
inspect, query and report on.

## Where to start

- [Getting started](getting-started.md): build FuzzTLA and run your first campaign.
- [The corpus](corpus.md): what a campaign stores and what the verdicts mean.
- [Running campaigns](running.md) and [Configuration](configuration.md): control
  what is generated and how the checkers are run.
- [Inspecting a corpus](inspecting.md): turn a disagreement into a TLA<sup>+</sup>
  module you can rerun, and classify crashes against known issues.
- [Results](results.md): the defects and conformance differences found so far.
