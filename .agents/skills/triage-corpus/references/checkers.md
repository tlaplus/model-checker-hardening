# Notes per checker

Hints from earlier campaigns. Checkers change quickly: confirm a hint with a run before relying on it.
The presets in [`generic/`](../../../../generic/) hold the arguments of the campaigns; findings are under
`findings/<checker>/`.

## Building another revision

`make <checker>-build` replaces the staged copy in `target/checkers/`. Build other revisions into a
directory of their own, and pass the executable to `regression.py --binary`:

```sh
make tlx-build TLX_REV=<commit> CHECKERS_DIR=/path/outside/the/repository/heads
```

The [manual](../../../../docs/manual/generic-checker.md#1-building-a-checker) lists the variables and what
each build needs. Some projects publish binaries, which saves installing their compiler. An executable
from a corpus may be for another processor architecture; build the same commit natively then.

## Attribution tricks

- `Print(tag, e)` around a subexpression shows whether and when TLC evaluates it.
- Laziness of variants: define `Variant(t, v)` as `IF v = v THEN [..] ELSE [..]` in the run directory's
  `Variants.tla`. If TLC then fails like the checker, TLC was deferring `v`.
- Order of the search: compare the depth of the traces, and start TLC from the state that the checker
  reports, as `INIT`.
- Upstream fixes: build the commits between the campaign and the head once each, then bisect all
  classes together.

## TLC

- As a process, TLC needs `mailapi.jar` and `gson.jar` behind `tla2tools.jar` on the class path
  (`make package` stages them in `target/`). Without them it exits 255 with `NoClassDefFoundError`.
- Exit statuses: 0 pass, 12 invariant, 13 property, 75 and 76 evaluation error, 150 and 151 parse or
  semantic error, 255 anything else.
- TLC's own exit statuses vary where a checker's do not. Before blaming the checker, compare with
  `tlc-002`, `tlc-009`, `tlc-010` and `tlc-030` (255 for an evaluation error), `tlc-026` and `tlc-029`
  (75 or 255 after an error on a state that the property also visits; rerun without `PROPERTY` or
  `INVARIANT`), and `tlc-015` (error 2280 for a property without `ENABLED`).
- An `OutOfMemoryError` or `StackOverflowError` of TLC leaves no reference. If the checker crashes too,
  its crash is still a finding.

## Apalache

- The rendered TLA+ of an entry often fails Apalache's type checker. Rerun and reduce the JSON of
  `print --apalache-ir` instead.

## Manyan

- Upstream: `soasme/manyan`. Fixes arrive within days; read the commits since the campaign first.
- Limit its memory with a control group, not the address space (`ulimit -v`, `prlimit --as`): the
  reservation of its liveness checker then fails and looks like a crash.
- A segmentation fault is always worth a finding. Compare the crash site in a debugger to tell two apart.
- Empty first bounds of a set map have deviated repeatedly: try `{}`, `label :: {}`, `UNION {}` and
  `DOMAIN <<>>`.

## tlx

- Upstream: `tlaplus-x/tlx`.
- Exit 255 where TLC exits 75, with "Implied-temporal checking" in the output, is usually `tlc-026`.
- Timeouts: before "Starting..." it evaluates constant parts of `Next` (`tlx-016`). If the search is
  fast with `-interp`, the compiled tier is the cause (`tlx-015`).

## ttla

- Upstream: `voiys/tiger-tla`. Releases are frequent, with binaries; rerun on the latest first.
- Results can depend on how states are stored. Compare `--tier general`, `bitpack` and `compare`; a
  variable that changes its type selects the general tier.

## everystate

- Upstream: `mattzcarey/everystate`.
- Rerun without `PROPERTY`: if it then agrees with TLC, compare with `everystate-005` and
  `everystate-008`.
- For errors inside `Variant(...)` or `[x \in S |-> ...]`, compare with `everystate-007`.

## tla-rs

- Upstream: `fabracht/tla-rs`. Its maintainer runs FuzzTLA and files precise issues: search open and
  closed ones before anything else.
- Its preset compares only zero with nonzero exit statuses (`errors = "nonzero"`), and the envelopes hold
  no output. Rerun to see the messages; newer revisions exit with TLC's statuses.
- By default `Nat` and `Int` are small ranges. `--symbolic-integers` follows TLC; the preset does not set
  it.
- Names of standard-module operators are keywords in every module (fabracht/tla-rs#401), so it rejects
  modules that define `Any`, as `RecursionTLC` does.
- It allocates without bound on some inputs. Use a small memory limit and few processes.

## IronTLA

- Upstream: `miolini/irontla`. The build is a static x86-64 executable.
- The preset disables the AOT tier and the GPU. With AOT it calls `llc` from `PATH` and falls back
  silently without it.
- Read its output even when it exits 0: it has printed errors after "No error has been found".
- The line of an error does not name its module, which may be a library module.

## WarpSpec

- Upstream: `praveenperera/warpspec`.
- `--cpu-backend jit` runs the compiled pipeline, as the GPU does. The default starts in an interpreter,
  which can agree with TLC where the pipeline does not. Rerun with both and report both.
- Integers outside 32 bits deviate on purpose
  ([conformance](../../../../conformance/integer-outside-tlc-range.md)); `--tlc-ints` follows TLC.
- Give each parallel run its own `--cache-dir`. A first run compiles and takes seconds.
