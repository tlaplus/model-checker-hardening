# corpus105-irontla: a pbt campaign of TLC against IronTLA 5b91dac

This report records what corpus105-irontla found. It is the first campaign of TLC against
[IronTLA](https://github.com/miolini/irontla), a model checker written in LLVM IR that states
it is a drop-in replacement for TLC with TLC's exit statuses. IronTLA runs as the generic checker
([ADR 0033](../decisions/0033-generic-checker.md)) with `generic/irontla.toml`, in its
interpreter (`--no-aot --no-gpu`), so the aggregator compares its exit statuses with TLC's. It
is a `pbt` campaign of 50,000 `module` entries with the recursion library, against TLC
`308bdb6` and IronTLA `5b91dac` (v0.17.1). The head of IronTLA's `main` on 2026-12-11,
`8909a10`, changes only `README.md` and `PROGRESS.md`, so every result holds for it.

"Known" means recorded in [`findings/`](../../findings/) or
[`conformance/`](../../conformance/) at FuzzTLA `91a90292`. miolini/irontla had one issue on
2026-12-11, closed and unrelated.

## Summary

- **IronTLA, wrong results.** Three findings make IronTLA miss violations or explore the wrong
  state space, without any message:
  - [`irontla-001`](../../findings/irontla/irontla-001.md): `[A]_c` with a constant subscript,
    such as `[FALSE]_FALSE`, is `FALSE` in an action, so the action is disabled. These are the
    only 3 state-count deviations; on a hand-made module IronTLA misses an invariant violation.
  - [`irontla-002`](../../findings/irontla/irontla-002.md), 395 deviations: the state-level part
    of a property is not checked. On 160 of them TLC reports the property violated and IronTLA
    passes.
  - [`irontla-003`](../../findings/irontla/irontla-003.md), 148 deviations: `ENABLED A` stops
    with "State variable not assigned" when `A` leaves a variable unassigned, also inside `WF`
    and `SF`.
- **IronTLA, rejected inputs.** [`irontla-004`](../../findings/irontla/irontla-004.md): labels
  with parameters do not parse, which stops IronTLA on 7,958 entries, one in six, 884 of them
  deviations. [`irontla-005`](../../findings/irontla/irontla-005.md), 402 deviations: properties
  with nested temporal operators are "unsupported".
  [`irontla-008`](../../findings/irontla/irontla-008.md), 13: `Nat` and `Int` used as values are
  undefined. [`irontla-015`](../../findings/irontla/irontla-015.md): a definition of `:=` does
  not parse, so the preset sets `apalache = false`.
- **IronTLA, TLC's errors.** IronTLA checks what TLC rejects or fails on:
  [`irontla-006`](../../findings/irontla/irontla-006.md), 2,317 deviations, constant `FALSE`
  invariants and tautological properties;
  [`irontla-007`](../../findings/irontla/irontla-007.md), 83, `0^0`, negative exponents and
  64-bit integers; [`irontla-012`](../../findings/irontla/irontla-012.md), 18, `A` of `[][A]_v`;
  [`irontla-013`](../../findings/irontla/irontla-013.md), 19, liveness checked after the search;
  [`irontla-011`](../../findings/irontla/irontla-011.md), 16, a `CASE` without a true arm in an
  action; [`irontla-014`](../../findings/irontla/irontla-014.md), 9, `{} \subseteq S`.
- **IronTLA, errors TLC does not have.**
  [`irontla-009`](../../findings/irontla/irontla-009.md), 42 deviations: unused operator
  arguments are evaluated. [`irontla-010`](../../findings/irontla/irontla-010.md): every
  disjunct of a state-level disjunction in `Init` and `Next` is evaluated.
- **Recursion library.** IronTLA evaluates the recursive operators like TLC, except under
  `ENABLED` (`irontla-003`) and where an operator of the form `base \/ step` is used in an action
  (`irontla-010`). The 4 IronTLA timeouts use `SetPowersetFun` over large sets; TLC also timed
  out on 2, and found a counterexample on the other 2 because it checks liveness during the
  search (`irontla-013`).
- **Agreement.** On the 7,125 entries where both passed, IronTLA found as many states as TLC,
  except the 3 of `irontla-001`. IronTLA took 62 minutes of worker time, TLC 539.
- **TLC.** No new TLC defect. The crashes are the known `tlc-010` (471), `tlc-009` (316),
  `tlc-002` (127), the documented temporal-formula limits (67) and small groups.

## Setup

| Item | Value |
|---|---|
| Technique, kind | `pbt`, `module`; `ignore = ["unbound", "exotic"]`, and `fold` and `variant` by `apalache = false`; `always`, `eventually`, `leads_to` and `enum_set` weighted ×16, `name` ×8; the `recursion` library as custom operators, `link = "diff"` |
| Generator | `max_steps = 5`, `max_variables = 3`, `integer_literals = "boundary"`, `max_collection_size = 8`, seed `966708862223352738`; 50 generations of 1,000 with `feedback_ratio = 0.5` |
| Checkers | `tlc` (1 worker, 2,048 MB) and `generic` (4 concurrent invocations, 2,048 MB); timeouts 120 s for both |
| Known-defect quarantine | `signatures/known-defects.toml`; 6,260 matching candidates, 957 kept in `00-known-defects` |
| TLC | `tools/tla2tools.jar`, tlaplus/tlaplus `308bdb6` (`308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11), `-fp 107` |
| IronTLA | `tools/irontla-5b91dac5f619`, miolini/irontla `5b91dac5f619cbd7f8817953617c332ed7201331` (v0.17.1, 2026-12-09), the static x86-64 ELF of `make irontla-build` with LLVM 18.1.3; arguments `--no-aot --no-gpu -workers 1 -deadlock -config {config} {module}`, `apalache = false` |
| Apalache | not run |
| FuzzTLA | `91a90292`, the head of `main` when the campaign started, used to triage, render and rerun the entries |
| Run | 2026-12-11 17:32 to 19:06 (CET) on aarch64 Linux, 8 CPUs; TLC took 539 minutes of worker time, IronTLA 62 |

| Directory | Entries | Classified by the triager | `NEW` after triage |
|---|---:|---:|---:|
| `01parser-fail` | 3 | not read | — |
| `02tlc-crash` | 989 | 921 | 68 |
| `02gen-crash` | 4 | 4 (timeouts) | 0 |
| `02gen-fail` | 711 | 0 | 711 |
| `02gen-counterexample` | 246 | — | — |
| `02gen-pass` | 30 | — | — |
| `03aggregator-fail` | 4,397 | 2,697 | 1,700 |

The triager has no rules for the generic checker; its labels on aggregator entries describe
TLC's side, such as `constant-false-invariant.md`. The 50,000 entries split by outcome pair;
`spec_eval` and `parse` are FuzzTLA's failure codes for TLC's exit 75 and 150 or 151, and for
IronTLA's 75 or 76 and 150.

| TLC | IronTLA | Aggregator | Entries |
|---|---|---|---:|
| counterexample | counterexample | pass | 15,114 |
| fail (`spec_eval`) | fail (`spec_eval`) | pass | 14,491 |
| pass | pass | pass | 7,125 |
| fail (`spec_eval`) | fail (`parse`) | pass | 6,454 |
| fail (`parse`) | counterexample | fail | 2,103 |
| crash | fail (711), counterexample (246), pass (30), timeout (2) | — | 989 |
| fail (`parse`) | fail (`spec_eval`) | pass | 941 |
| counterexample | fail (`parse`) | fail | 633 |
| fail (`parse`) | fail (`parse`) | pass | 484 |
| counterexample | fail (`spec_eval`) | fail | 417 |
| pass | fail (`parse`) | fail | 251 |
| pass | fail (`spec_eval`) | fail | 234 |
| fail (`spec_eval`) | pass | fail | 215 |
| fail (`parse`) | pass | fail | 214 |
| fail (`spec_eval`) | counterexample | fail | 163 |
| counterexample | pass | fail | 163 |
| pass | pass | fail (state count) | 3 |
| parser failure | — | — | 3 |
| counterexample | timeout | — | 2 |
| pass | counterexample | fail | 1 |

An entry where TLC crashed is stored in `02tlc-crash` and, with IronTLA's result, in `02gen-*`;
the 991 entries in `02gen-*` are these 989 and the 2 where IronTLA timed out and TLC found a
counterexample.

## 1. IronTLA

5,388 entries were rendered and rerun on IronTLA `5b91dac` and on TLC: the 4,397 aggregator
deviations and every entry in `02gen-*`. Every rerun gave the stored IronTLA verdict, and TLC
gave the stored verdict on all but 3 crashes, which did not recur.

### 1.1. Deviations

| Deviations (of 4,397) | TLC | IronTLA | Cause | Document |
|---:|---|---|---|---|
| 2,317 | fail (`parse`) | counterexample (2,103), pass (214) | Constant `FALSE` invariant or property, tautology | [`irontla-006`](../../findings/irontla/irontla-006.md) |
| 884 | counterexample (633), pass (251) | fail (`parse`) | Label with parameters | [`irontla-004`](../../findings/irontla/irontla-004.md) |
| 402 | counterexample (253), pass (149) | fail | Nested temporal operators | [`irontla-005`](../../findings/irontla/irontla-005.md) |
| 395 | counterexample (181), fail (214) | pass (319), counterexample (55), fail (21) | State-level part of a property | [`irontla-002`](../../findings/irontla/irontla-002.md) |
| 148 | counterexample (91), pass (55), fail (2) | fail | `ENABLED` with an unassigned variable | [`irontla-003`](../../findings/irontla/irontla-003.md) |
| 83 | fail | counterexample (67), pass (16) | `0^0`, negative exponent, 64-bit integers | [`irontla-007`](../../findings/irontla/irontla-007.md) |
| 42 | counterexample (26), pass (16) | fail | Unused operator argument evaluated | [`irontla-009`](../../findings/irontla/irontla-009.md) |
| 19 | fail | counterexample | Liveness checked after the search | [`irontla-013`](../../findings/irontla/irontla-013.md) |
| 18 | fail | pass (17), counterexample (1) | `A` of `[][A]_v` on stuttering steps | [`irontla-012`](../../findings/irontla/irontla-012.md) |
| 16 | fail | pass (13), counterexample (3) | `CASE` without a true arm in an action | [`irontla-011`](../../findings/irontla/irontla-011.md) |
| 13 | pass (7), counterexample (6) | fail | `Nat` or `Int` as a value | [`irontla-008`](../../findings/irontla/irontla-008.md) |
| 9 | fail | counterexample (6), pass (3) | `{} \subseteq S` with an error in `S` | [`irontla-014`](../../findings/irontla/irontla-014.md) |
| 8 | fail | counterexample (5), pass (3) | A `CASE` without a true arm that IronTLA does not reach: under `ENABLED` (2), in `{} \subseteq S` (1), in `Init` (3), in an invariant or property (2) | Not examined further |
| 3 | pass | pass, fewer states | Constant subscript in an action | [`irontla-001`](../../findings/irontla/irontla-001.md) |
| 40 | mixed | mixed | Not attributed to one class | see below |

The classes were assigned in this order: IronTLA's message (parse error, unsupported temporal
node, unassigned variable, undefined identifier), the triager's label for the constant formulas,
TLC's message for the arithmetic errors, then a rerun of both tools without the `PROPERTY` line.
Where TLC then agreed with IronTLA, the property was the cause, and its form decided between
`irontla-002`, `irontla-012` and `irontla-013`. The 42 of `irontla-009` have IronTLA's error
position inside an argument of a user-defined operator. Of the 40 not attributed, 33 contain a
construct of the classes above: a constant subscript (10), `ENABLED`, a `CASE`, or a recursion
operator with a disjunction (12), such as `1897365b`, which `irontla-010` describes.

### 1.2. Hidden where TLC also failed

The aggregator matches any two failures, so IronTLA's own errors are hidden where TLC failed
too. Across the 50,000 entries, IronTLA reported a parse error on 7,958, every one a label with
parameters: 884 deviations, 6,938 where TLC also failed, 136 where TLC crashed. It reported
"Undefined identifier" on 408 (`irontla-008`), 383 of them where TLC also failed, mostly where TLC
cannot enumerate `Nat` or `Int`; and "State variable not assigned" on 352 (`irontla-003`), 187
where TLC also failed.

### 1.3. Recursion library

The `recursion` library adds `RecursionTLC.tla`, which every entry with a recursion operator
instantiates. IronTLA parses it and evaluates its operators: no deviation was traced to a
recursive definition by itself. IronTLA's errors point into `RecursionTLC.tla` in 20 rerun entries,
all an `ENABLED` or fairness condition over a Boolean recursion operator, such as
`ENABLED (IntIsEven(step))` (`irontla-003`). A recursion operator written as `base \/ step`, such
as `SetAllPositive`, fails when an action uses it (`irontla-010`). The 4 IronTLA timeouts use
`SetPowersetFun`. TLC timed out on 2 of them; on `bd31ab2a` and `e19ee999` it found the violation
of `P ~> FALSE` in 4 to 5 s, while IronTLA checks liveness after the search (`irontla-013`). On
`bd31ab2a` that search has 40,962 states and 201 million transitions, which TLC completes in
131 s without the property, and IronTLA does not complete in 300 s.

## 2. TLC

| Count | Cause | Document |
|---:|---|---|
| 471 | evaluation error while checking liveness, escaped as error 1000 | [`tlc-010`](../../findings/TLC/tlc-010.md) |
| 316 | evaluation error in a constant eventuality, escaped as error 1000 | [`tlc-009`](../../findings/TLC/tlc-009.md) |
| 127 | a standard-module error that exits 255 | [`tlc-002`](../../findings/TLC/tlc-002.md) |
| 67 | "must be of forms" (52) or "cannot handle" (15) | [tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md) |
| 3 | as triaged | [`tlc-003`](../../findings/TLC/tlc-003.md) |
| 2 | as triaged | [`tlc-012`](../../findings/TLC/tlc-012.md) |
| 2 | timeout, also in IronTLA | — |
| 1 | `OutOfMemoryError` | — |

The triager has no rule for the temporal-formula limits and leaves them `NEW`. Where TLC
crashed, the aggregator compares nothing; §1.2 covers IronTLA's errors there.

## Follow-ups

- **Upstream reports.** `irontla-001` to `irontla-015` are ready to report to miolini/irontla,
  `irontla-001` and `irontla-002` first: they hide violations.
- **Preset.** Once `irontla-015` is fixed, `generic/irontla.toml` can drop `apalache = false`.
  Until `irontla-004` is fixed, one entry in six is not checked; a campaign without labels, if
  the generator offers it, would check them.
- **AOT tier.** The campaign ran IronTLA's interpreter only. A preset without `--no-aot` would
  test its compiled tier, which needs LLVM at run time and a cache directory per slot.
- **Triager rules.** The triager has no rules for IronTLA's messages, or for the temporal-formula
  limits.

## Method

- **Triage.** `script/triager.py` classified every crash, failure and aggregator entry, and
  `fuzztla export-db` gave the outcome pairs, details and stage times.
- **Rendering.** The 5,388 entries were decoded and rendered in one JVM per shard with FuzzTLA
  `91a90292`, as `FuzzInput.tla` and `FuzzInput.cfg`, and for IronTLA without the `EXTENDS` of
  `Apalache` and `Variants`, as the generic stage writes them, beside `RecursionTLC.tla`.
- **Reruns.** Each rendered entry was rerun on the corpus's IronTLA binary with its arguments and
  a 120 s limit, and on TLC with the corpus's `tla2tools.jar` on OpenJDK 25.0.5.1 with a 300 s
  limit. The 550 deviations that the messages did not classify were rerun on both tools without
  the `PROPERTY` line.
- **Classes.** Parse errors were classified by the source at the position IronTLA reports. The
  findings were reduced by hand from corpus entries, and every row of their tables was run on
  TLC and IronTLA. miolini/irontla's issues were read on 2026-12-11.
