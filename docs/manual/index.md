# FuzzTLA

FuzzTLA tests the TLA<sup>+</sup> model checkers [TLC](https://github.com/tlaplus/tlaplus)
and [Apalache](https://github.com/apalache-mc/apalache), and can run an additional
compatible checker. It generates random TLA<sup>+</sup> specifications and compares the
configured checkers' verdicts to find defects and differences in semantics.

!!! note "About this manual"
    This user manual was generated with AI.

!!! note "Under active development"
    Input and output formats, configuration keys and corpus layouts may change without
    notice. Initialize a new corpus after upgrading FuzzTLA.

## How it works

```mermaid
flowchart LR
  G[Generate typed IR] -->|TLA+ source| P[Parse with SANY]
  G -->|TLA+ source| T[TLC]
  G -->|Typed IR JSON| A[Apalache]
  G -->|TLA+ source or typed IR JSON| X["Generic checker (optional)"]
  P -. pass required .-> T
  P -. pass required .-> A
  P -. pass required .-> X
  T --> C[Compare verdicts]
  A --> C
  X --> C
  C --> Q[Select inputs for mutation]
  Q -. next generation .-> G
```

1. **Generate.** FuzzTLA turns random bytes into a typed intermediate representation
   (IR) of a TLA<sup>+</sup> module. The same bytes always produce the same module.
2. **Parse.** SANY must accept the rendered TLA<sup>+</sup> source before any
   checker runs. No checker receives SANY's parse tree.
3. **Check.** Each checker stage regenerates the module from the same input bytes.
   TLC reads TLA<sup>+</sup> source, while Apalache reads typed IR JSON. An optional
   [generic checker](generic-checker.md) reads TLA<sup>+</sup> source or typed IR JSON,
   depending on its configuration. The checkers run independently and in parallel.
   In the default campaign, they check a state invariant and, when the input includes
   one, a [temporal property](temporal-properties.md), such as the liveness condition
   “every request eventually receives a response.”
4. **Compare.** If the verdicts differ, for example a pass against a counterexample,
   the entry is a *disagreement*. [Metamorphic](metamorphic-testing.md) and
   [graph-based](graph-based-testing.md) campaigns can also flag an input when the
   checkers agree but their verdict violates the test's expectation.
5. **Select and mutate.** Agreeing entries that exercise the checkers well seed the
   next generation of inputs.

Every input, verdict and diagnostic is stored in a *corpus*, a directory you can resume,
inspect, query and report on.

## Where to start

- [Getting started](getting-started.md): build FuzzTLA and run your first campaign.
- [The corpus](corpus.md): what a campaign stores and what the verdicts mean.
- [Safety, liveness and fairness](temporal-properties.md): what FuzzTLA asks the
  checkers to verify and how to configure temporal tests.
- [Running campaigns](running.md) and [Configuration](configuration.md): control
  what is generated and how the checkers are run.
- [Inspecting a corpus](inspecting.md): turn a disagreement into a TLA<sup>+</sup>
  module you can rerun, and classify crashes against known issues.
- [Results](results.md): the defects and conformance differences found so far.
