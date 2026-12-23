# Other model checkers

!!! note
    [ADR 0033](../decisions/0033-generic-checker.md) records the design and the probe of
    Manyan it is based on.

A corpus can run one additional model checker that claims compatibility with TLC or
Apalache. FuzzTLA compares its verdicts with those of the other checkers in the corpus.
The checker is called `generic` in the checker list and the corpus, and it is described
by the `[generic]` table of `config.toml`.

## 1. Building a checker

The repository builds seven checkers at pinned revisions:

| checker | target | submodule | override | needs |
| --- | --- | --- | --- | --- |
| [Manyan](https://github.com/soasme/manyan), in C | `make manyan-build` | `checkers/manyan` | `MANYAN_REV` | a C11 compiler |
| [tla-rs](https://github.com/fabracht/tla-rs), in Rust | `make tla-rs-build` | `checkers/tla-rs` | `TLA_RS_REV` | cargo |
| [WarpSpec](https://github.com/praveenperera/warpspec), in Rust | `make warpspec-build` | `checkers/warpspec` | `WARPSPEC_REV` | cargo and a C compiler |
| [everystate](https://github.com/mattzcarey/everystate), in Rust | `make everystate-build` | `checkers/everystate` | `EVERYSTATE_REV` | cargo |
| [tlx](https://github.com/tlaplus-x/tlx), in Rust | `make tlx-build` | `checkers/tlx` | `TLX_REV` | cargo and a C compiler |
| [ttla](https://github.com/voiys/tiger-tla), in Zig | `make ttla-build` | `checkers/ttla` | `TTLA_REV` | Zig 0.17.1 |
| [IronTLA](https://github.com/miolini/irontla), in LLVM IR | `make irontla-build` | `checkers/irontla` | `IRONTLA_REV` | LLVM 18 or later with lld |

Each checker is pinned as a git submodule under `checkers/<checker>` (`.gitmodules`),
which Dependabot tracks (`.github/dependabot.yml`); a normal checkout does not clone the
submodules. `make <checker>-build` reads the repository URL and pinned commit from the
submodule, clones it into `target/checkers/<checker>-src`, and stages the executable
`<checker>` and a `VERSION` file (with the tag at the revision, if there is one, and the
full commit) in `target/checkers/<checker>/`. The path carries no revision, so the presets
in `generic/` stay valid when a pin moves, and a bump edits only the submodule. To build
another revision without touching the pin, pass the override variable, as in
`make manyan-build MANYAN_REV=<sha-or-tag>`. That build replaces the staged copy; a corpus
keeps its own.

IronTLA has no aarch64 Linux target: `make irontla-build` builds its static x86-64 ELF on
any host, which needs AVX2 to run. The ELF calls no libc, so on an arm64 Linux host it runs
under Rosetta or `qemu-x86_64` without an x86-64 sysroot. Set `IRONTLA_LLVM_BIN` to the
directory of `llvm-link`, `opt`, `llc` and `llvm-nm` if they are not in `/usr/bin`.
Install lld separately with the matching LLVM version. For example, on Debian or Ubuntu
with LLVM 19, install `llvm-19` and `lld-19`, then run
`make irontla-build IRONTLA_LLVM_BIN=/usr/lib/llvm-19/bin`. The build defaults to
`ld.lld` in `IRONTLA_LLVM_BIN`. If the linker is installed elsewhere, set
`IRONTLA_LD_LLD` to its absolute path or its executable name on `PATH`.

The `Generic checkers` workflow (`.github/workflows/generic-checkers.yml`) builds every
checker at its pinned revision, one per job, and runs `init --generic` on every preset of
section 2. It runs on changes to `.gitmodules`, `checkers/`, the `Makefile` or `generic/`,
and weekly. A new checker gets a submodule in `.gitmodules` and an entry in its matrix.

## 2. Initializing a corpus

A file with a `[generic]` table describes the checker. The repository ships these:

| file | compares |
| --- | --- |
| `generic/manyan.toml` | Manyan with TLC |
| `generic/manyan-symbolic.toml` | Manyan's bounded mode with Apalache |
| `generic/tla-rs.toml` | tla-rs with TLC, without state counts |
| `generic/warpspec.toml` | WarpSpec CPU with TLC |
| `generic/warpspec-gpu.toml` | WarpSpec NVIDIA GPU with TLC, state invariants only |
| `generic/everystate.toml` | everystate with TLC |
| `generic/tlx.toml` | tlx with TLC, in `-tlc` mode with one worker |
| `generic/ttla.toml` | ttla with TLC |
| `generic/irontla.toml` | IronTLA with TLC, in its interpreter |

Name one at `init`:

```sh
./bin/fuzztla init --how=pbt --corpus corpus-manyan --generic generic/manyan.toml
```

For tlx, run `make tlx-build` and use `--generic generic/tlx.toml`. The preset enables
`-tlc` so automatic reductions do not change the state counts compared with TLC,
keeps the default compiled execution tier, and supports temporal properties, fairness,
and the bundled Apalache and Variants modules. A C compiler builds generated native
code at runtime; without one, the default build can use its JIT.
With `--generic`, `init` writes `[workflow] checkers = ["tlc", "generic"]` in place of the
default `["tlc", "apalache"]`; a base corpus that lists other checkers keeps them.

`init` copies the executable and its `VERSION` into the corpus's `tools/` directory, like
the checker JARs, and writes the table into `config.toml` with the copied paths. Findings
take the checker's revision from `tools/VERSION`. Without
`--generic`, `config.toml` shows the table commented out. `generic/manyan.toml` reads:

```toml
[generic]
name = "Manyan"
compatibility = "tlc"
executable = "../target/checkers/manyan/manyan"
files = ["../target/checkers/manyan/VERSION"]
arguments = ["-workers", "1", "-deadlock", "-config", "{config}", "{module}"]
```

- **The first four keys go together.** A table that sets only some of them is an error.
  `errors`, `fairness`, `apalache`, `properties`, `files`, `config_lines`,
  `parallelism`, `prepare`, `run_workers` and `cache_dir` are optional.
- **`compatibility`** is `tlc` or `apalache`. It decides which configuration file
  FuzzTLA writes and how exit statuses become verdicts.
- **`executable`** is relative to the file that names it. A corpus with a native tool
  runs only on the platform that built it. `init` refuses an executable that is
  missing or not executable.
- **`arguments`** is the command line, one array element per argument. In process mode, use one tool
  worker. In thread mode, use `{workers}` to match the scheduler's CPU reservation.
- **`errors`** is `"exact"` when omitted: the exit statuses mean what they mean to the
  compatibility's checker. `"nonzero"` is for a tool with exit statuses of its own, such
  as tla-rs up to `74717cf`, which exits 0 or 1. With it, FuzzTLA compares only whether the tool exits 0:
  any error matches a counterexample or a failure of another checker. A fatal signal,
  such as status 139 for SIGSEGV, is still a crash. `gbt` corpora reject `"nonzero"`,
  because their oracle compares counterexamples
  ([ADR 0033](../decisions/0033-generic-checker.md) §7).
- **`fairness`** and **`apalache`** are `true` when omitted. Set `fairness = false` for
  a tool that does not check `WF_v(A)` and `SF_v(A)`. Set `apalache = false` for a tool
  that reads neither the `Apalache` nor the `Variants` module. While `generic` runs,
  every checker of the corpus then gets inputs without these features:
  - `fairness = false` sets `max_fairness` to 0 and adds `fairness` to
    `[generator] ignore`;
  - `apalache = false` adds `fold` and `variant` to `ignore`, and the generic checker's
    module does not extend `Apalache` and `Variants`
    ([ADR 0033](../decisions/0033-generic-checker.md) §8).

`init --generic` already lists `generic` among the checkers. Add Manyan's known-defect signatures
([Known-defect signatures](known-defect-signatures.md#73-manyan-database)):

```toml
[workflow]
checkers = ["tlc", "generic"]

[workflow.inputs]
known_defects = ["../signatures/all-defects.toml", "../signatures/manyan-defects.toml"]

[workflow.generic]
timeout_sec = 30
max_heap_mb = 2048   # memory limit of each invocation; 0 for none
workers = 4          # concurrent invocations
```

`max_heap_mb` limits the memory of each invocation of the checker, which runs in a
systemd user scope with that `memory.max` and no swap. A checker that exceeds it is
killed and its result is a crash: `Manyan exited with status 137: status 137 is SIGKILL,
which the memory limit of 2048 MB sends to a process that exceeds it`. The scope needs no
root, only the systemd user manager that every login session on a systemd distribution
runs. Where none runs, such as on CI runners, in most containers and on macOS,
`fuzztla run` stops at startup and says so. Set `max_heap_mb = 0` there to run the
checker without a limit, at the risk of an input that exhausts the host's memory
([ADR 0033](../decisions/0033-generic-checker.md) §9).

Listing `generic` without a `[generic]` table is an error, as is listing it in a corpus
that links a library through `INSTANCE`.

FuzzTLA writes the module, the configuration file, and the `Apalache` and `Variants`
modules that every generated module extends into a fresh working directory for each
invocation, and removes the directory afterwards. With a diff-linked library, such as
`libraries/recursion.toml`, it also writes the TLA<sup>+</sup> modules of the library's
`classpath`, such as `RecursionTLC.tla`, which TLC reads from its class path.

!!! warning
    In the bounded mode of `generic/manyan-symbolic.toml`, Manyan rejects most generated
    modules with a type error. Its type checker infers types from TLA<sup>+</sup>
    source, while Apalache receives typed JSON IR. The rendered source annotates only
    variables and constants ([ADR 0033](../decisions/0033-generic-checker.md#probe),
    P4). A tool that reads Apalache's JSON IR can use `{ir}` instead of `{module}`.

## 3. Placeholders

| placeholder | value |
| --- | --- |
| `{dir}` | the invocation's working directory |
| `{module}` | `{dir}/FuzzInput.tla` |
| `{module_name}` | `FuzzInput` |
| `{config}` | `{dir}/FuzzInput.cfg` |
| `{init}`, `{next}` | the initial predicate and the next-state action |
| `{inv}` | the invariants to check |
| `{temporal}` | the temporal property to check, if any |
| `{length}` | the number of steps a bounded checker unrolls |
| `{ir}` | `{dir}/FuzzInput.json`, the module as Apalache's JSON IR |
| `{workers}` | CPUs reserved per invocation: 1 in process mode, stage workers in thread mode |
| `{cache}` | a persistent directory of the invocation's slot, `<cache_dir>/slot-<k>`; see below |

An unknown placeholder is a configuration error.

## 4. Results

The checker's results are stored under `02gen-*` in the corpus, and its verdicts take
part in every oracle. For a `tlc`-compatible checker that passes, FuzzTLA also reads
TLC's statistics line from its output,
`N states generated, M distinct states found, 0 states left on queue.`, and records
`phase = complete`, `generatedStates = N`, and `distinctStates = M`, plus
`depth = max(0, D - 1)` (0-based, matching TLC) when the closing line
`The depth of the complete state graph search is D.` is present. The
[state-count agreement](exploration-metrics.md) then compares that count with TLC's: an
entry whose completed searches reach different numbers of states fails, and the triager
labels it `STATE_COUNT`. A tool that does not print the line records no count, and an
`apalache`-compatible tool records none. FuzzTLA records no trace lengths, so the graph
oracle checks only the verdict.

A timeout is a crash, as it is for the other checkers. With `errors = "nonzero"`, every
error goes to `02gen-fail` with failure code 1 (`error`), and `02gen-counterexample` stays
empty.

Expect Manyan to differ from TLC on about one pbt entry in five on parsing alone, for
example on `[A]_FALSE` ([ADR 0033](../decisions/0033-generic-checker.md#probe), P2).
Known-defect signatures filter these out of the aggregator's failures.

tla-rs checks a subset of TLA<sup>+</sup>. `generic/tla-rs.toml` sets `apalache = false`,
because tla-rs cannot parse the bundled `Apalache.tla`. Since `3d9db21cd3fb` it parses labels
and the printer's `UNCHANGED (<<x>>)` and `[]([Next]_(<<x>>))`, and a pbt corpus of 1000
entries agrees with TLC on about four entries in five.

IronTLA follows TLC's exit statuses and statistics line, so `generic/irontla.toml` keeps
`errors = "exact"` and the state-count agreement. It sets `apalache = false`, because
IronTLA before `v1.0.8` rejects the definition `__x := __e` in the bundled `Apalache.tla`; no corpus
has tested its Apalache operators since. It passes
`--no-aot` and `--no-gpu`: by default a search past 4096 states compiles itself with the
`llc` on `PATH`, or silently stays interpreted without one, and a host with a Vulkan GPU may
move it there, so the code under test would depend on the host. In a pbt corpus of 200
entries with `5b91dac5f619`, IronTLA agreed with TLC on 164 entries; 21 of the 28
deviations were TLC's [constant-level `FALSE` invariant](../../conformance/constant-false-invariant.md).

Findings cite the tool's revision, together with the FuzzTLA, TLC and Apalache versions.

## 5. WarpSpec CPU and NVIDIA GPU

`make warpspec-build` builds `warpspec` from the pinned `checkers/warpspec` submodule; since v0.3.0 the
generator, formerly `tla-gpu-gen`, is built into it. Both presets install the executable
and `VERSION` into the corpus, so running it needs no source
checkout. The CPU preset needs no Rust toolchain at run time: with the default
`--cpu-backend auto`, WarpSpec's interpreter answers cold checks, which every corpus entry
is, and hands a model it cannot check as TLC does to its Cranelift JIT.

```sh
make warpspec-build
make package
./bin/fuzztla init --how=pbt --corpus corpus-warpspec --generic generic/warpspec.toml
```

`init` selects `checkers = ["tlc", "generic"]` under `[workflow]`. CPU WarpSpec uses the following scheduling:

```toml
[workflow.generic]
workers = 4
max_heap_mb = 2048
timeout_sec = 300
```

The CPU preset selects `parallelism = "threads"`: `workers` means threads per input,
as for TLC. `{workers}` expands to that count, and each invocation reserves that many
CPU permits. At most `floor(--max-cpus / workers)` invocations run concurrently,
subject to the shared budget. With the default `parallelism = "processes"`, workers
instead counts concurrent processes, each reserves one CPU, and `{workers}` is 1.
The configured workers must not exceed `--max-cpus` in either mode.

Both presets pass `--cache-dir {cache}`, which gives every concurrent invocation its own
persistent cache (see [Cache directories](#cache-directories)). WarpSpec keeps compiled
code there and holds the cache's `build.lock` while it builds a GPU or rustc runner, so with
one cache concurrent builds would run one at a time; corpus97, with WarpSpec `6ba9097`,
which built a runner for every model, spent about 20 of each invocation's 21.6 s waiting for
the lock. Since v0.3.0 a check trims its cache to 128 MiB when it finishes
(`WARPSPEC_CACHE_MAX`), so the slot directories stay bounded. The timeout includes
generation and compilation. Where no systemd user manager runs, set `max_heap_mb = 0`, as
described above.

For NVIDIA, use `generic/warpspec-gpu.toml`. It builds the runner and the kernels in a
prepare phase, `check --build-only`, and keeps the GPU to one run at a time with
`run_workers = 1` (see [Prepare and run phases](#prepare-and-run-phases)). Set
`[workflow.generic] workers` to the number of builds to run at once, such as the CPUs
left after TLC.
Install a compatible NVIDIA driver. WarpSpec emits PTX directly; for a model that direct
PTX declines, it needs NVRTC, which `check --install-nvrtc` downloads into the cache. Follow
the [pinned upstream instructions](https://github.com/praveenperera/warpspec/blob/fef03c780c096c6319190effdb05e58911f00e65/docs/cli.md).
The GPU preset has not been run with `fef03c78`. The host-memory limit covers the invocation's
processes, including compilation; it does not limit device memory. WarpSpec's table
and frontier options control device allocations.

The GPU preset sets `properties = false`. Every checker in that corpus receives
invariant-only inputs: temporal and fairness forms are excluded, maximum fairness is
zero, and graph properties are disabled. Metamorphic workflows are rejected because
they check action properties. The generic backend refuses any request requiring a
temporal or action property. Neither preset uses `--skip-liveness`.

Both presets disable unprobed Apalache extensions and append `CHECK_DEADLOCK FALSE`
to match FuzzTLA's TLC deadlock policy. CPU checking retains fairness and temporal
properties within WarpSpec's supported fragment. Unsupported constructs and build
errors exit 1 and are recorded as crashes under exact TLC classification. Passing
searches participate in the existing distinct-state comparison.

### Companion files and configuration lines

`[generic] files = []` lists optional regular files relative to the configuration
file. `init` copies them beside the executable, preserves permissions, and rewrites
their paths. Missing files, directories and destination-name collisions with the
executable, another companion, or a tool JAR are rejected.

`config_lines = []` appends literal nonblank single lines to each generated tool
configuration, including separate metamorphic property runs. These strings do not
expand placeholders. Neither key changes the four required generic keys.

### Prepare and run phases

A tool that builds each model before it checks it, and checks on a device that only one
process should use, such as a GPU, can split an invocation into two phases:

```toml
[generic]
prepare = ["check", "--gpu", "--build-only", "--cache-dir", "{cache}", "{module}", "{config}"]
arguments = ["check", "--gpu", "--cache-dir", "{cache}", "--threads", "1", "{module}", "{config}"]
run_workers = 1
```

- **`prepare`** is the command line of the first phase and takes the placeholders of
  `arguments`. It runs in the same `{dir}` and the same `{cache}` slot as the run, so the
  run finds what the prepare built. Prepares run concurrently, one per invocation, as
  `workers` and `parallelism` allow.
- **The run** (`arguments`) follows only if the prepare exits 0. Otherwise the prepare's exit
  status is the verdict, classified as a run's would be, and the diagnostic reads
  `WarpSpec GPU prepare exited with status 1`.
- **`run_workers`** is the most runs that execute at once. When omitted, runs are not
  limited. An invocation that waits for a run keeps its slot and its CPU reservation.
- **Timeouts.** Each phase gets `timeout_sec`; the wait for a run has no timeout. A prepare
  that times out is a crash, `WarpSpec GPU prepare timed out after PT5M`.

Without `prepare`, an invocation is one process, as before.

### Cache directories

`{cache}` names a directory that one invocation uses at a time and that persists between
invocations and runs: `<root>/slot-<k>`. Each invocation takes the lowest free slot, so a
stage uses as many slots as invocations ran at once. The root is `[generic] cache_dir`,
relative to the configuration file. When it is omitted, the root is
`$XDG_CACHE_HOME/fuzztla/<name>`, or `~/.cache/fuzztla/<name>`, where `<name>` is `name`
in lowercase with other characters than letters and digits replaced by hyphens, such as
`warpspec` and `warpspec-gpu`. Set `cache_dir = ".cache"` to keep the cache in the corpus
instead, at the cost of cold builds for every new corpus. FuzzTLA creates slot
directories only for arguments that name `{cache}`, and never deletes them.

Two runs on one host with the same root share slots. The tool's own locking keeps that
correct, but those runs then contend for builds again. Give concurrent runs different
`cache_dir` values.
