# Timeouts, slow runs and memory kills

A timeout is a finding when the checker does much more work than the model needs. It is not one when the
model is large. The steps below separate the two. The
[manual](../../../../docs/manual/timeout-diagnostics.md) explains the stored thread stacks.

## 1. Rule out the environment

Rerun alone, with a memory limit, on a native build and with a limit well above the campaign's: 300 s,
where TLC finishes in seconds. Emulated executables and a loaded machine are several times slower.
Compare a stored limit with `timeout_sec` and `max_heap_mb` in `config.toml`. Entries that failed within
the same minutes may share a cause of the host, such as a full disk.

A run killed by its memory limit is the same question: exit 137, or "status 137" in the diagnostic.

## 2. Compare with the other checkers

| TLC | Checker | Next step |
| --- | --- | --- |
| finishes in seconds | times out | likely a finding of the checker; most time is worth spending here |
| times out | finishes | a candidate for `findings/tlc-performance/`; compare with the open ones |
| times out | times out | a large model, or an algorithm that both share; go on with step 3 |

A checker that copies TLC's algorithm can be slow in the same place. That is still worth a note in TLC's
finding.

For a metamorphic entry, probe `run1.cfg`, `run2.cfg` and `run3.cfg` separately. If only `run3.cfg` is
slow, compare the original and the rewritten property.

## 3. Find the phase

Use the last line of the output:

- **before the initial states**: parsing, constants, or building the tableau of a property. No state
  exists yet, so the size of the state space is not the reason;
- **no progress after the initial states**: one step is expensive: a quantifier bound, a fold, a
  recursive operator;
- **progress lines with growing counts**: the state space. Bound it, and compare the numbers of distinct
  states between the tools. Equal numbers and another speed are rarely a finding;
- **after the search**: the liveness check, or the output of a trace.

Then rerun without `PROPERTY`, and without `INVARIANT`.

## 4. Find the place

Take about five samples, some seconds apart: `jstack PID` for TLC and Apalache, `perf` or a debugger for a
native checker. The frames that all samples share name the cause; one sample does not. For TLC, compare
them with the timeout signatures in `script/triager.py` first. For example, `TBGraph.findOrCreateNode`
in every sample is `tlc-performance-003`.

A checker with several engines shows more: turn one off, such as tlx with `-interp`.

## 5. Prove the growth

Reduce the module until one number controls the time: the depth of a nesting, the size of a set, the
count of operators. Measure at least four values in both tools and put the table into the finding:

- steps that multiply the time while TLC stays flat show the defect without any time limit;
- if both grow alike, the checker has no defect of its own here, only a constant factor.

Choose the reproduction so that the slow tool needs about a minute and TLC a second. Give the machine,
the memory limit and the revisions. The regression test records 124 or 137, so it needs the distance to
the limits that `add-regression-tests` describes.

## 6. Document

A slow checker gets a finding in `findings/<checker>/`, TLC and Apalache in `findings/tlc-performance/`
and `findings/apalache-performance/`. If the stacks identify the cause, add a
[timeout signature](../../../../docs/manual/timeout-diagnostics.md#3-writing-a-timeout-signature), since a
pattern over the module can rarely describe it. In the report, count the timeouts that were not rerun.
