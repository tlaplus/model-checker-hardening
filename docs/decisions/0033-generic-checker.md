# 0033: A generic checker for TLC- and Apalache-compatible tools

**Authors:** Igor Konnov and Claude

**Status:** Implemented

**Date:** 2026-11-24

**Implementation.** Stacked branches:
- `make manyan-build` and `signatures/manyan-defects.toml`: `igor/generic-checker-build`;
- the `[generic]` table and `init --generic FILE`: `igor/generic-checker-config`;
- `CorpusStage.GENERIC`, `workflow.generic`, the database view, the campaign report
  and the triager: `igor/generic-checker-stage`.

A 60-entry pbt campaign with `checkers = ["tlc", "generic"]` and Manyan ran end to
end: Manyan took 2 s of worker time against TLC's 37 s, the aggregator agreed on 55
entries and differed on one, a `spec_eval` failure of Manyan where TLC passes.

The first instance is [Manyan](https://github.com/soasme/manyan), `v0.17.0`
(`a9ca4f38`).

**Revision: a memory limit per invocation (2026-12-01).** Section 1 had the generic
checker ignore `max_heap_mb`, so a native tool could take all of the host's memory.
Section 9 now runs each invocation in a systemd user scope whose `memory.max` is
`max_heap_mb`, and `0` lifts the limit. Branch: `igor/generic-memory-cap`.

## Revision: library modules (2026-12-10)

Section 4 wrote only the module, its configuration, `Apalache.tla` and `Variants.tla`. A module
generated with instance- or diff-linked custom operators
([ADR 0014](0014-per-checker-library-linking.md), [ADR 0015](0015-diff-linked-libraries.md))
also names a library module, such as `INSTANCE RecursionTLC`, which the parser and TLC resolve
from their class path and a generic checker only from its working directory. In
corpus102-everystate, everystate stopped with "Cannot find source file for module
RecursionTLC", exit 150, on the 103,414 of 200,000 entries that applied a `recursion`
operator.

The stage now snapshots the TLA+ sources of the operator library's classpath once, with
`LibrarySources`, the snapshot that the library preparation takes for Apalache, and copies
them into each working directory after the bundled modules (`GenericLibraryModules`). A
source named like a standard module of the Apalache distribution, `Apalache.tla` included, is
left out, so a library never replaces a bundled or standard module. A tool that reads the JSON
IR gets none: the IR is self-contained. Diff-linked libraries, which loading a configuration
admits with `generic`, now reach the tool; instance-linked ones stay refused until probe P5.
Branch: `igor/generic-stage-classpath`.

## Revision: multi-file tools and internal parallelism (2026-12-03)

WarpSpec requires a CLI and a companion generator, compiles each model, and supports
CPU threads per invocation. The generic interface now extends the original decision:

- `files` installs companion regular files beside the executable, preserving permissions
  and rejecting name collisions. All paths are relative to the configuration file.
- `config_lines` appends literal single lines to every generated configuration. WarpSpec
  uses `CHECK_DEADLOCK FALSE` to match TLC's command-line deadlock policy.
- `parallelism = "processes"` retains concurrent-process workers and one CPU permit per
  invocation. `"threads"` gives workers TLC's meaning, reserves that many permits per
  invocation, and runs at most `floor(maximumCpus / workers)` invocations. `{workers}`
  expands to the permits reserved for one invocation.
- `properties = false` restricts the whole corpus to state invariants: no temporal or
  fairness forms, no fairness conditions, and no graph properties. Metamorphic workflows
  are rejected. The backend refuses requests requiring temporal or action properties.
- Finite invocation cleanup retains descendant handles before termination and stops
  compilers and model runners on timeout or cancellation, with bounded signal-based waits.

`make warpspec-build` pins the CLI and generator to one commit. CPU and NVIDIA GPU
presets share the installed bundle and exact TLC verdict/state-count conventions. The
GPU preset is invariant-only; it does not silently skip requested properties. These
extensions preserve the generic stage identity and package dependency boundaries.

## Revision: a cache directory per invocation slot (2026-12-03)

WarpSpec (`6ba9097e`) builds a runner per model and holds `<cache>/build.lock` for the
whole `cargo build`, because all runners share `<cache>/target/`. Every invocation used
the default cache, so builds ran one at a time. In corpus97-warpspec, each compiled input
took 21–22 s (p50 21 s, p90 22 s) against TLC's 0–1 s. About 16 invocations ran at once,
which works out to about 1.4 s per build and about 20 s waiting for the lock.

The placeholder `{cache}` expands to `<root>/slot-<k>`, a persistent directory that one
invocation holds at a time; an invocation takes the lowest free slot. The root is
`[generic] cache_dir`, relative to the configuration file, or else
`$XDG_CACHE_HOME/fuzztla/<slug of name>` (by default `~/.cache/fuzztla/...`). The key
belongs in `[generic]`, not `[workflow.generic]`: checker-stage tables share one schema
across checkers. Both WarpSpec presets pass `--cache-dir {cache}`. Each slot pays one cold
dependency build. A model cache hit across invocations remains impossible, because the
generated runner source embeds the path of the invocation's temporary directory.

## Revision: a prepare phase and a limit on runs (2026-12-04)

corpus99-warpspec-gpu ran WarpSpec GPU (`6ba9097e`) against TLC (`faafd17`) with FuzzTLA
`90107bd9` for 11.3 h. It used `[workflow.generic] workers = 1`, because concurrent runs
compete for the one GPU. The generic stage was busy for 11.1 h of the 11.3 h:
- the 4087 inputs that WarpSpec accepted took 9–10 s each (p50 10 s, p90 10 s), whatever
  the verdict;
- the 4243 inputs that it rejected at generation took 0.2 s;
- TLC checked the same inputs in about 1 s.

The time goes to building a runner and GPU kernels for each model. The build needs no GPU
and has its own cache slot. Only the search needs the GPU. When the run ended, 989 entries
were waiting for the generic stage.

Two optional `[generic]` keys split an invocation into phases. `GenericPhases` holds them
together with `arguments`:
- **`prepare`** is the command line of a first phase, such as WarpSpec's
  `check --build-only`, with the placeholders of `arguments`. It runs in the invocation's
  `{dir}` and `{cache}` slot, so the run finds its build. WarpSpec's runner source embeds the
  working directory's path, so only the same directory hits the cache. Prepares run
  concurrently, as `workers` and `parallelism` allow.
- **The run** (`arguments`) follows only if the prepare exits 0. Otherwise the prepare's
  status and output are classified as a run's would be, and the diagnostic reads
  `<name> prepare exited with status N`.
- **`run_workers`**, at least 1, is the most runs that execute at once across the stage.
  When omitted, runs are not limited. A fair semaphore of the backend enforces it. The
  invocation waits for it interruptibly, so shutdown signals the wait and nothing polls.
- **Timeouts.** Each phase gets `timeout_sec`, and the wait has none. A prepare timeout is a
  crash, `<name> prepare timed out after …`, which the triager files under `TIMEOUT`.
- **Resources.** The memory scope of §9 wraps each phase separately. The invocation keeps its
  cache slot and its CPU permits while it waits for a run. The stage's start and end times
  still span the whole invocation.

`ToolBackend`'s javadoc states the lifecycle: a generic invocation may run two processes, and
its run may wait for a permit shared by the stage's workers. The revision keeps the stage
identity, the classifiers and the package dependencies. `generic/warpspec-gpu.toml` sets
`prepare` and `run_workers = 1`. With these keys, `workers` counts concurrent builds.

**Not yet probed.** The split assumes two things that need a GPU host to check:
- on inputs that WarpSpec rejects, `--build-only` exits with the status and message of a
  single `check`;
- on inputs that it accepts, a `check` after `--build-only` in the same directory and cache
  skips the build.

## Context

FuzzTLA runs three checker branches: `tlc`, `tlcn` and `apalache`
([ADR 0016][adr-0016] §5, [ADR 0018][adr-0018]). Each one is a `CorpusStage` constant,
a `CheckerProfile`, a `CheckerBackends` factory, and an adapter package that drives
the tool inside a child JVM.

Some independent model checkers claim compatibility with TLC or Apalache. They accept
the same inputs, configuration and command line, and they report verdicts through the
same exit statuses. Manyan is one of them. It is an MIT-licensed checker written in C11,
and its README describes it as follows:
- TLC 1.8.0 is its oracle for explicit-state checking, and Apalache 0.63.0 is its oracle
  for `-symbolic`.
- It reads TLC's `.cfg` and accepts TLC's `-config`, `-workers` and `-deadlock`.
- It exits with TLC's statuses: 0, 10–14, 75–77, 150, 151 and 255.
- Safety counterexamples are shortest.
- `-symbolic -length N` is bounded model checking. It supports no fairness.

A tool like this is a cheap conformance target. If it is compatible, FuzzTLA needs no
tool-specific adapter to compare it with the checker it claims to match. Giving each
such tool its own stage would repeat the stage, profile, paths and adapter every time.

## Decision

### 1. One configurable checker branch, `generic`

`CorpusStage.GENERIC` (`metadataName` `generic`) is a checker branch like the others.
It owns `02gen-{inputs,pass,counterexample,fail,crash}` and `.work/generic-tmp`. A corpus
runs it when `[workflow] checkers` lists `generic`, for example `["tlc", "generic"]`.
`[workflow.generic]` takes the usual limits: `max_entries`, `timeout_sec`,
`max_heap_mb` and `workers`. For the native tool, `max_heap_mb` is the memory limit of
each invocation (section 9).

The tool is described by a new top-level table:

```toml
[generic]
name = "Manyan"
compatibility = "tlc"
executable = "tools/manyan"
arguments = ["-workers", "1", "-deadlock", "-config", "{config}", "{module}"]
```

| key | meaning |
| --- | --- |
| `name` | The tool's name in progress output, diagnostics and reports. |
| `compatibility` | `tlc` or `apalache`: the checker whose conventions the tool follows (section 2). |
| `executable` | The tool's path, relative to the configuration file. `init --generic` copies it into `tools/` (section 4). |
| `arguments` | The command-line arguments. Each one may contain placeholders (section 3). |

The four keys go together: a table that sets some of them is a configuration error.
Loading also rejects an unknown `compatibility` or placeholder. Listing `generic` without
a `[generic]` table is a configuration error. A corpus runs at most one generic checker.
Comparing two compatible tools takes two corpora.

### 2. Compatibility selects conventions, not code paths

`GenericCompatibility` is an enum in `config`, which reads it from the table. The
conventions below live in `workflow`, above `config`, so the backend keys them by the
enum in one map, and loading fails if a constant has none, as `CheckerBackends` does
for the checker stages. No `switch` elsewhere names a compatibility:

| fact | `tlc` | `apalache` |
| --- | --- | --- |
| configuration written as `{config}` | `TlcConfiguration.text`: `SPECIFICATION`, `INVARIANT Inv`, `PROPERTY` | `INIT`, `NEXT`, `INVARIANT Inv`, `PROPERTY Liveness` (or the side's property in a property run), the entry points `ApalacheArguments` passes |
| exit status → verdict | `TlcOutcomeClassifier.classifyCommandLine`: TLC's exit statuses, plus integer overflow at 255 as `spec_eval` (probe P2) | `ApalacheOutcomeClassifier.classify` |
| deadlock | the tool's own flag; TLC's is `-deadlock` | not checked, as with `--no-deadlock` |
| unrolling length `{length}` | not meaningful | `CheckRequest.unrollingLength()` |

Both conventions write the module as TLA<sup>+</sup> source (`SpecText.render`), and
neither uses Apalache's JSON IR. Both classifiers are reused as they are. They become
visible to the new package, and a test pins the exit statuses Manyan documents to TLC's
table.

A metamorphic module whose properties are checked apart takes up to three invocations
([ADR 0027][adr-0027] §4, [ADR 0029][adr-0029] §1). `PropertyRunsVerdict.fold` combines
them, as it does for TLC.

### 3. Placeholders are a closed set

`GenericPlaceholder` is an enum. `{name}` in an argument expands as follows:

| placeholder | value |
| --- | --- |
| `{dir}` | the invocation's fresh working directory |
| `{module}` | `{dir}/FuzzInput.tla` |
| `{module_name}` | `FuzzInput` |
| `{config}` | `{dir}/FuzzInput.cfg` |
| `{init}`, `{next}` | the requested side's entry points (`FuzzInputModule.entryPoints`) |
| `{inv}` | `Inv`, or `Inv,Step` for a relation with an action invariant |
| `{temporal}` | `Liveness`, or the side's property in a property run |
| `{length}` | `CheckRequest.unrollingLength()` |
| `{ir}` | `{dir}/FuzzInput.json`, the module as Apalache's JSON IR (`ApalacheIrJson`), written only when an argument names it (probe P4) |

Loading the configuration rejects an unknown placeholder, and arguments that name both
`{module}` and `{ir}`: a stage passes one rendering of the module to its tool, TLA<sup>+</sup>
source or, when an argument names `{ir}`, Apalache's JSON IR. A placeholder whose value
the request lacks, such as `{temporal}` for an invariant-only request, expands to an
empty argument. Placeholders are expanded inside a single argument and never split one into
several, so there is no quoting to get wrong.

### 4. One native process per input

`GenericCheckerBackend` implements `ToolBackend` with the one-process-per-input
lifecycle that TLC uses, except that the process is the tool itself rather than a child
JVM. For each invocation, it:
1. creates a fresh directory under the stage's scratch directory, and writes into it the
   module, `{config}`, the bundled `Apalache.tla` and `Variants.tla` (probe P1), and, for
   TLA+ source, the modules of the operator library's classpath that the parser and TLC read
   from their class path (see [Revision: library modules](#revision-library-modules-2026-12-10));
2. runs the executable through `OneShotTool.attempt`, which bounds the captured output,
   kills the process on timeout or interruption, and reports a timeout in its result;
3. classifies the exit status by the compatibility.

A timeout becomes a crash whose diagnostic reads `<name> timed out after PT30S`, the
same form as the JVM workers' ([ADR 0021][adr-0021]), so the triager files it under
`TIMEOUT`. A native tool leaves no thread dump.

`ToolBackend`'s javadoc names this lifecycle. `cpuPermits` is 1, so the tool's own
parallelism has to be set to one worker through `arguments`.

`fuzztla init --generic FILE` reads a file that holds exactly a `[generic]` table, with
`executable` relative to FILE. It copies the executable into `tools/` under its own
name, keeping its permissions, and writes the table with the copied path, as `init`
does for the JARs ([ADR 0025][adr-0025] §3). `init` refuses an executable that is
missing, is not executable, or shares the name of a tool JAR. A table added to
`config.toml` by hand is read like any other, but its executable is not copied. A
corpus with a native tool runs only on the platform that built the tool.

### 5. Oracle participation

A generic checker records a verdict and a failure code. A `tlc`-compatible checker also
records the size of a completed search. When it passes and the last statistics line of
its output reads `N states generated, M distinct states found, 0 states left on queue.`,
as TLC's command line prints it, the stage records `phase = complete`,
`generatedStates = N`, and `distinctStates = M`, plus `depth = max(0, D - 1)` (0-based,
matching `TlcStateMetrics`) when `The depth of the complete state graph search is D.` is
printed. `TlcCommandLineMetrics` reads the lines, and `GenericConvention`
keys the reader by compatibility. An `apalache`-compatible checker records no metrics,
as Apalache counts no states. A tool that does not print the line, such as tla-rs,
records none either.

Every oracle compares the verdict. The state-count agreement of [ADR 0019][adr-0019]
then compares Manyan's count with TLC's, unchanged: `Oracle.agree` already compares
every checker that records `distinctStates` for a completed search, and skips one
without it. The trace-length check of the graph oracle ([ADR 0023][adr-0023] §5) is
still skipped: `ExpectedOutcome.admits` accepts a counterexample without a recorded
length.

*Revision.* The original decision recorded no metrics at all, which made the
state-count agreement skip the generic checker. Probe P3 showed that Manyan's counts
equal TLC's printed counts, and corpus89-manyan showed what the gap hides
([report](../reports/corpus89-manyan-pbt.md) §3): Manyan before `5a1aa3a` missed a
successor under `(ENABLED A)'`, and with `-deadlock` that changes only the number of
reachable states. Comparing the counts needed a fix on TLC's side as well. With a
temporal property, TLC's worker reports a stuttering self-loop of every state to the
state writer as a transition to a new state (`Worker.doNextCheckLiveness`,
`Visualization.STUTTERING`). `TlcStateMetrics` counted it, which doubled TLC's
`distinctStates` and inflated `generatedStates` on every run with a property. It now
ignores that callback. On 3,000 pass/pass entries of corpus89-manyan, Manyan's printed
count equalled TLC's recorded count on all 2,419 runs without a property, and was half
of it on 407 of the 581 runs with one. The fix removes the halves.

`GENERIC` declares `CounterexampleSearch.ANY`, which is the right declaration for a
tool whose search order is unknown. The quality gate ranks on TLC's metadata and
needs TLC in the checker set, as it does now.

*Amendment (corpus115-manyan).* A corpus with `checkers = ["generic"]` ran its first
generation and then failed in the gate, which read TLC's metadata of every entry. TLC
is no longer required. Without it, an entry is not admissible, so the gate keeps
nothing, moves the generation to `04quality-fail`, and still marks it gated. The
mutator would then have no parents, so `FuzzTlaConfig` requires the new key `[mutator]
enabled = false`. An `mt` corpus over a generic checker alone still draws parents from
`base_corpus`, whose gate ran with TLC, and so spends no time on TLC itself. The generic
checker's metrics are not enough for the gate: its rankings and shallow patterns read
counts, such as `projectedDepth` and `actionsDiscovering`, that only FuzzTLA's TLC
instrumentation measures.

### 6. Building Manyan

`make manyan-build` clones the repository pinned by the `checkers/manyan` submodule (or
`MANYAN_REPO` / `MANYAN_REV` when overridden) into `target/checkers/manyan-src` and builds
it with `make manyan PGO_TOOLS=`. This is a plain build: no profile-guided training run,
and none of Manyan's own test suites. The target stages the result as
`target/checkers/manyan/manyan`, beside a `VERSION` file with the tag at the revision, if
any, and the full commit. Findings cite the revision, as they cite TLC's and Apalache's
commits.

Amendment ([#518](https://github.com/tlaplus/model-checker-hardening/issues/518)): the
staged path first carried the revision, `target/checkers/manyan-<rev12>`, which every preset,
the configuration example and this record repeated, so a pin bump touched eight files. The
revision now lives only in the git submodule `checkers/<name>` (`.gitmodules`, tracked by
Dependabot's `gitsubmodule` ecosystem in `.github/dependabot.yml`) and in the staged
`VERSION`, with `<NAME>_REV` kept as a command-line override. Every checker the Makefile
builds follows the same layout, and a normal checkout needs no initialized submodules.

The repository ships two files for `init --generic`, pre-filled for Manyan:
- `generic/manyan.toml` compares it with TLC;
- `generic/manyan-symbolic.toml` compares its bounded mode with Apalache, which rejects
  most modules (probe P4).

Their `executable` is the staged binary, `../target/checkers/manyan/manyan`, and their
`files` name its `VERSION`, which `init` copies into the corpus's `tools/` with it. A
`config.toml` without a generic checker shows the table commented out, as Manyan in TLC
mode:

```toml
[generic]
# name = "Manyan"
# compatibility = "tlc"
# executable = "tools/manyan"
# arguments = ["-workers", "1", "-deadlock", "-config", "{config}", "{module}"]
```

### 7. Comparing exit status alone

Some tools read the reference checker's inputs but have exit statuses of their own.
[tla-rs](https://github.com/fabracht/tla-rs) reads TLC's `.cfg` and exits 0 or 1. Under
`compatibility = "tlc"`, a 1 is not one of TLC's statuses, so every error would be a
crash. The optional key `errors` selects how much of the status the aggregator compares:
- **`"exact"`, the default,** classifies the status by the compatibility, as in §2.
  tla-rs itself exits with TLC's statuses since `cf09881`, and its preset uses this mode now.
- **`"nonzero"`** classifies 0 as a pass and any other status as a failure. Its failure
  code is a new one, `error` (encoded 1), because a stored failure carries a code. A process killed by a fatal signal is still a crash: the statuses
  132–137 and 139, which are SIGILL, SIGTRAP, SIGABRT, SIGBUS, SIGFPE, SIGKILL and
  SIGSEGV. A timeout is still a crash too. Other statuses above 128 belong to the tool,
  such as TLC's 150.

The aggregator gets these checkers as `CheckingPolicy.exitStatusOnly`. `Oracle.agree`
requires two things:
- every checker agrees on whether it passed;
- the checkers compared exactly agree on their verdicts.

A failure of a nonzero checker thus matches a counterexample or a failure of TLC. A
counterexample of TLC against a failure of Apalache still disagrees. The metamorphic
oracle keeps its meaning, since a nonzero checker reports no counterexample. The graph
oracle judges counterexamples and their lengths, so the configuration rejects
`"nonzero"` with `gbt`.

### 8. Capabilities shape generation

A tool may lack features that generated modules use. Two optional keys, both `true` when
omitted, declare that it does:
- **`fairness = false`:** the tool does not check `WF_v(A)` or `SF_v(A)`.
- **`apalache = false`:** the tool reads neither the `Apalache` nor the `Variants`
  module.

Every checker of a corpus checks the same inputs, so a missing capability restricts
generation for the whole corpus while `generic` is in `checkers`:
- **Without fairness,** `[generator] max_fairness` becomes 0, and the generator ignores
  a new category, `fairness`. That category holds the weak and strong fairness forms,
  which properties draw from the `temporal` category.
- **Without Apalache,** the generator ignores the `fold` and `variant` categories, whose
  forms are the only users of the two modules. The generic checker gets its module
  without `Apalache` and `Variants` in `EXTENDS`, and no bundled modules in its working
  directory. TLC and Apalache keep the full `EXTENDS`, which is harmless.

`FuzzTlaConfig` applies the restriction (`GenericCapabilities.restrict`), so every
consumer of `generator()` sees it. A config rendered from it lists the added categories
under `ignore`. `errors` (§7) and the two capabilities form `GenericCapabilities`.

### 9. A memory limit per invocation

A native tool has no heap flag, and an input whose state space grows geometrically
makes it allocate until the host runs out of memory. In `corpus95-manyan`, Manyan grew
past 14 GB on one entry within a minute under emulation, where TLC stopped at its 2 GB
heap. On the amd64 host of that campaign, the run stopped twice while Manyan checked
that entry, the second time right after the check reached its 300 s timeout.

`GenericCheckerBackend` therefore runs every invocation through `MemoryScope`, which
prefixes the command with

```sh
systemd-run --user --scope --quiet --collect \
  -p MemoryMax=<max_heap_mb>M -p MemorySwapMax=0 -p OOMPolicy=continue --
```

- **No privileges.** The systemd user manager owns `user@UID.service` and has the
  `memory` controller delegated to it, so it creates the scope for an unprivileged
  user. FuzzTLA cannot write `memory.max` itself: it runs in the session scope, which
  root owns.
- **Same process.** `systemd-run --scope` registers the scope and then executes the
  command, so `OneShotTool` still terminates the tool itself on timeout or shutdown.
- **A kill is a crash.** The kernel kills a process that exceeds the limit with
  `SIGKILL`, and the tool exits with status 137. That status is a crash under both
  compatibilities and both `errors` modes, and the diagnostic reads
  `<name> exited with status 137: status 137 is SIGKILL, which the memory limit of N MB
  sends to a process that exceeds it`. `OOMPolicy=continue` keeps systemd from then
  stopping the scope, which would send `SIGTERM` to a wrapper script around the tool
  and turn 137 into 143. `MemorySwapMax=0` keeps the tool from paging instead of
  failing. `--collect` removes the failed scope.
- **Checked at startup.** Without a user manager, as on CI runners, in most containers
  and on macOS, `systemd-run` exits 1 before the tool starts, which is
  indistinguishable from the tool's own status 1. `fuzztla run` and `fuzztla shrink`
  therefore start `true` in such a scope before they lock the corpus
  (`CheckerBackends.requireRunnable`), and stop with a diagnostic that names the remedy,
  `max_heap_mb = 0`.
- **`0` lifts the limit.** `CheckerProfile.minimumHeapMegabytes` is 0 for the generic
  checker and 1 for the JVM checkers, so only `[workflow.generic]` accepts `0`.

The default stays 512 MB, as for TLC.

## Probe

**Setup.**
- Manyan `v0.17.0` (`a9ca4f38`), a plain build (`make manyan PGO_TOOLS=`).
- FuzzTLA `f8e3696a`.
- TLC `7e64fd03` from corpus87's `tools/`, and TLC `d8fb231d` for the gbt corpus.
- Entries: 430 pbt entries of corpus87, drawn from the TLC verdict directories (pass
  100, counterexample 200, fail 100, crash 30). Also the 12 entries of a small gbt
  corpus. No mt corpus was available.

**Method.**
- A scratch class rendered each entry as the TLC stage does: `SpecText.render` and
  `TlcConfiguration.texts`.
- Manyan ran it with `-workers 1 -deadlock -config FuzzInput.cfg FuzzInput` under a
  60-second limit.
- Manyan's exit status was compared with the TLC verdict and failure code recorded in
  each entry's envelope.

**P1. Standard modules.** Manyan resolves neither `Apalache` nor `Variants`, and every
entry extends both. All 430 entries failed with exit 150 (`Cannot find source file for
module Variants`). After `Apalache.tla` and `Variants.tla` were copied from
`fuzztla.jar` into the working directory, all 430 entries parsed or failed on their own
merits. **Decision:** the backend writes `StandardModuleResources.BUNDLED` into `{dir}`
before every invocation.

**P2. TLC compatibility, pbt.** TLC's verdict against Manyan's exit status:

| TLC | Manyan agrees | Manyan differs |
| --- | --- | --- |
| pass (100) | 68 (exit 0) | 13 parse (150), 18 evaluation error (255), 1 tautology (77) |
| counterexample (200) | 156 (exit 12 or 13) | 27 parse (150), 10 evaluation error (255), 5 no error (0), 2 tautology (77) |
| fail, `spec_eval` (94) | 61 (exit 75) | 22 parse (150), 11 at exit 255 (10 `TLC can't handle a number this big.`) |
| fail, `parse` (6) | 5 (exit 150 or 151) | 1 evaluation error (75) |
| crash (30) | — | 18 parse (150), 10 at 255, 2 at 75 |

On the 12 gbt entries, Manyan agreed with TLC on 9. The other 3 were evaluation errors
at exit 255 where TLC reported `spec_eval`.

Most differences fall into a few groups:
- **Parse differences: 82 entries (19%).** Manyan rejects them at parsing, and SANY
  accepted all 82 in the parser stage.
  - 64 fail with `Encountered "FALSE": expected a subscript`. These are actions of the
    form `[A]_FALSE`.
  - 18 fail with `Label … must contain formal parameter …`.
- **Exit 255 for evaluation errors.** TLC's command line also exits 255 for integer
  overflow. FuzzTLA records `spec_eval` for it only because `TlcOutcomeClassifier`
  special-cases `EC.TLC_INTEGER_TOO_BIG`, a check it can make in process. **Decision:**
  the `tlc` compatibility classifies exit 255 with `TLC can't handle a number this big.`
  in its diagnostics as `spec_eval`, as `ApalacheOutcomeClassifier` matches input
  limitations by message. Every other exit 255 stays a crash.
- **Liveness: 5 entries.** TLC reports a temporal violation and Manyan reports no error
  (`026915cc`, `3e404d45`, `4d6da981`, `9f60da69`, `cc0c3efe`). A rerun of TLC's command
  line confirmed exit 13 on all five.
- **Evaluation strictness: 31 entries.** Manyan raises an evaluation error where TLC
  passes or finds a counterexample. In `01492b23`, TLC's command line prints the same
  `%` error as Manyan but exits 0, and FuzzTLA recorded a pass. That one may be a TLC
  defect.

**P3. State counts.** Of the 68 entries that both checkers passed, Manyan's
`distinct` count (from `-result`) equals TLC's recorded `distinctStates` on 65. The
other 3 (`27db0ae5`, `30f4921b`, `96a4ca0e`) check a temporal property, and there TLC's
recorded count is twice Manyan's (12 against 6, 2 against 1). On `27db0ae5` and
`30f4921b`, a rerun of TLC's command line prints Manyan's count. So FuzzTLA's TLC
metric differs from TLC's printed count on liveness runs, and Manyan does not. The
counts are a usable oracle. Section 5's revision records them and corrects TLC's metric.

**P4. Apalache compatibility through source.** For `-symbolic -length N`, each entry
got a `.cfg` with `INIT Init`, `NEXT Next`, `INVARIANT Inv`, and `PROPERTY Liveness`
when the request has one. Manyan's type checker rejected 310 of 430 entries (exit 120),
most with `Annotation required … ((a, b) => <<a, b>>) or ((a, a) => Seq(a))` on a
`LET` operator or a `LAMBDA`. Another 82 failed parsing, for the reasons in P2. The
Apalache stage never typechecks source: it receives typed JSON IR (`ApalacheIrJson`).
The rendered source carries type annotations only on variables and constants, which is
not enough for a checker that infers types from source. **Decision:**
- `apalache` compatibility stays in the design, with one more placeholder, `{ir}`. It
  is the module as Apalache's JSON IR, written only when an argument names it.
- The Manyan example for this mode is documented as not yet usable. Annotating the
  rendered source's operators is out of scope.

The action-invariant question (whether `-symbolic` accepts `Step` as an `INVARIANT`)
was not reached: no metamorphic corpus was available, and typechecking failed first.

**P5. Instance-linked libraries.** Neither corpus links a library by `INSTANCE`
([ADR 0014][adr-0014]). This is still open. Until it is probed, loading a configuration
refuses `generic` in `checkers` together with a `link = "instance"` library.

**Consequence for campaigns.** About 19% of pbt entries would differ on parsing alone.
Known-defect signatures for `[A]_FALSE` and parameterized labels have to exist before
a campaign. Otherwise the aggregator's failures are dominated by these two causes.

## Implementation notes

- **Output capture.** `OneShotTool` read a tool's output before draining the capture
  thread, so a tool that ends at once, as Manyan does, could lose its output. It now
  drains first. The race affected `OneShotTool.run` before, too.
- **Bundled modules.** Only `Apalache.tla` and `Variants.tla` are written, from FuzzTLA's
  class path. `Integers` is left to the tool.
- **Shared Apalache entry points.** `ApalacheArguments.invariants` and `temporal` give the
  invariants and the temporal property of a request, which the Apalache command line,
  `{inv}`, `{temporal}` and the `apalache` configuration file all use.

## Alternatives considered

- **A stage per tool (`MANYAN`).** Each additional tool would repeat the stage, paths,
  profile and adapter. Tool-specific metrics parsing would come with it, but nothing
  else needs it yet.
- **A command template with one string.** Splitting a string into arguments would need
  quoting rules. An argument array has none.
- **Several generic checkers per corpus.** That would make stages dynamic, which
  `CorpusStage`, the corpus layout and the database views do not support. Two corpora
  serve the same purpose.
- **Metrics from the tool's JSON output.** Manyan's `-result` and `-dumpTrace json`
  would restore the ADR 0019 and ADR 0023 checks, but the formats are tool-specific.
  The revision of section 5 reads TLC's statistics line instead, which every
  `tlc`-compatible tool that follows TLC's output prints. Trace lengths stay deferred:
  a later `metrics` key could name a format.

## Consequences

- **Adding a compatible tool needs no code,** only a `[generic]` table.
- **The comparison is weaker than TLC against TLC-n.** A `tlc`-compatible checker's
  completed searches are compared by state count (section 5), but no trace length is
  recorded.
- **Recorded TLC counts change on runs with a temporal property.** Corpora written
  before the revision of section 5 hold doubled `distinctStates` and inflated
  `generatedStates` for such runs, so their exploration metrics are not comparable with
  new ones. The state-count agreement is unaffected for them: `tlc` and `tlcn` were
  doubled alike.
- **The database's `verdictPair` view gains `generic` columns,** which bumps the schema
  version. The campaign report and the triager learn the stage.
- **Corpora become platform-specific** when they run a native tool.
- **A memory limit needs a systemd user manager (§9).** A host without one runs the
  generic checker only with `max_heap_mb = 0`, which risks the run on inputs that
  exhaust memory.
- **A missing capability (§8) weakens the corpus for every checker,** since TLC and
  Apalache no longer see fairness or the Apalache operators. A corpus that tests those
  needs a separate run without the generic checker.
- **A nonzero checker (§7) finds fewer differences.** It cannot tell a counterexample
  from an evaluation error, so it finds only differences between a pass and an error.
- **Architecture.** [fuzzing-workflows.md][workflows] gains a checker branch whose tool
  comes from configuration. Every other branch is fixed at build time.

## Implementation phases

1. `make manyan-build`, and known-defect signatures for the parse differences of
   probe P2.
2. The `[generic]` table: `GenericCheckerConfig`, `GenericCompatibility`,
   `GenericPlaceholder`, the commented example, and the shipped examples.
3. `init --generic FILE` copies the executable into `tools/`.
4. `CorpusStage.GENERIC`, its paths, profile and backend.
5. The database view, the campaign report and the triager.

[adr-0014]: 0014-per-checker-library-linking.md
[adr-0016]: 0016-metamorphic-testing.md
[adr-0018]: 0018-parallel-tlc-stage.md
[adr-0019]: 0019-state-count-agreement.md
[adr-0021]: 0021-timeout-diagnostics.md
[adr-0023]: 0023-graph-based-testing.md
[adr-0025]: 0025-self-contained-corpora.md
[adr-0027]: 0027-temporal-metamorphic-testing.md
[adr-0029]: 0029-apalache-temporal-metamorphic-testing.md
[workflows]: ../architecture/fuzzing-workflows.md
