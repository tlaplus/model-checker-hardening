# corpus104-tls-rs: a pbt campaign of TLC against tla-rs 3d9db21

This report records what corpus104-tls-rs found. It is the first campaign of TLC against
[tla-rs](https://github.com/fabracht/tla-rs), run as the generic checker
([ADR 0033](../decisions/0033-generic-checker.md)) with `generic/tla-rs.toml`. tla-rs exits 0 or 1,
so the preset sets `errors = "nonzero"`: the aggregator compares only whether tla-rs exits 0, and
any tla-rs error matches a TLC counterexample or failure. It is a `pbt` campaign of 200,000
`module` entries against TLC `308bdb6` and tla-rs `3d9db21`. Every tla-rs result in this report
was also checked on tla-rs `8713e0b`, the head of `main` on 2026-12-11.

"Known" means recorded in [`findings/`](../../findings/) or
[`conformance/`](../../conformance/) at FuzzTLA `84debf75`, or reported upstream in
fabracht/tla-rs issues by 2026-12-11.

## Summary

- **tla-rs parsed about one entry in three.** `RecursionTLC.tla`, the TLC side of the recursion
  library, defines `Any(S)`, and tla-rs reads `Any` as a keyword in every module
  (fabracht/tla-rs#401). So tla-rs rejects every entry that uses a recursion operator: 8,259 of
  the 10,238 aggregator deviations, and an estimated 116,000 of the 200,000 entries, most of them
  hidden where TLC failed or found a counterexample. A `LET` operator with an operator parameter
  (#423) rejects about 17,000 more.
- **tla-rs, new defects.** Seven, all still in `8713e0b`:
  - [`tla-rs-001`](../../findings/tla-rs/tla-rs-001.md), 113 deviations: `EXCEPT` at an argument
    outside the domain is an error, where TLC leaves the function unchanged.
  - [`tla-rs-002`](../../findings/tla-rs/tla-rs-002.md), 61 deviations: `ENABLED` on the right
    side of an initial assignment gives "undefined variable".
  - [`tla-rs-003`](../../findings/tla-rs/tla-rs-003.md), 36 deviations and 4 TLC crashes: `Int`
    and `Nat` are compared with finite sets and kept in states, also with `--symbolic-integers`.
  - [`tla-rs-004`](../../findings/tla-rs/tla-rs-004.md), 14 deviations and 3 TLC crashes: `0^0`
    is 1 and integers are 64-bit, where TLC stops.
  - [`tla-rs-005`](../../findings/tla-rs/tla-rs-005.md), 5 deviations: `A` of a property
    `[][A]_v` is evaluated only on steps that change `v`.
  - [`tla-rs-006`](../../findings/tla-rs/tla-rs-006.md), 3 deviations: `Q` of `FALSE ~> Q` is
    evaluated, as in [`tlx-006`](../../findings/tlx/tlx-006.md).
  - [`tla-rs-007`](../../findings/tla-rs/tla-rs-007.md), 5 deviations: the fairness of the
    specification is evaluated for a property without a liveness part.
- **tla-rs, known upstream.** 9,974 deviations: #401 (8,259), #424, an `Init` without states
  (995), #423 (425), #429, `FALSE` as a subscript (107), #357 and #367, `UNCHANGED` of an
  expression (92), #296, eager `LET` definitions and arguments (87), #188 (5), and #438 and #439,
  constant properties TLC rejects (4).
- **Preset.** By default tla-rs reads `Nat` as `0..100` and `Int` as `-100..100`, as it
  documents. This explains 20 deviations, one of them a missed violation of `<>IsFiniteSet(Int)`,
  and the 3 tla-rs crashes, which ran out of memory on `[Nat -> S]`. `--symbolic-integers`
  follows TLC on all of them.
- **Hidden by `errors = "nonzero"`.** Of 1,000 sampled entries where TLC found a counterexample
  and tla-rs exited 1, tla-rs reported a violation on 315 only. Of 1,000 where TLC failed with
  exit 150 or 151, tla-rs reported a violation on 337, all constant `FALSE` invariants or
  properties that TLC rejects (#438, #439).
- **Agreement.** On 1,000 sampled entries where both passed, tla-rs found as many states as TLC.
- **TLC.** No new TLC defect. The crashes are the known `tlc-010` (2,303), `tlc-009` (1,133),
  `tlc-002` (570), `tlc-003` (16), and the documented temporal-formula limits (196).

## Setup

| Item | Value |
|---|---|
| Technique, kind | `pbt`, `module`; `ignore = ["unbound", "exotic"]`, and `fold` and `variant` by `apalache = false`; `always`, `eventually`, `leads_to` and `enum_set` weighted ×16, `name` ×8; the `recursion` library as custom operators, `link = "diff"` |
| Generator | `max_steps = 5`, `max_variables = 3`, `integer_literals = "boundary"`, `max_collection_size = 8`, seed `798727015111163544`; generations of 1,000 with `feedback_ratio = 0.5` |
| Checkers | `tlc` (1 worker, 4,096 MB) and `generic` (16 concurrent invocations, 4,096 MB); timeouts 300 s for both |
| Known-defect quarantine | `signatures/known-defects.toml`; 1,041 candidates kept in `00-known-defects` |
| TLC | `tools/tla2tools.jar`, tlaplus/tlaplus `308bdb6` (`308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11), `-fp 61` |
| tla-rs | `tools/tla-rs-3d9db21cd3fb`, fabracht/tla-rs `3d9db21cd3fb171e175f7ca89f7e4cacd15c782b` (`main`, 2026-12-10, version 0.24.13), an x86-64 build; arguments `--allow-deadlock --config {config} {module}`, `errors = "nonzero"`, `apalache = false` |
| Apalache | not run |
| FuzzTLA | `84debf75`, the head of `main` when the campaign started, used to triage, render and rerun the entries |
| Run | 2026-12-11 10:24 to 12:33 (CET), 199 generations, until `max_entries = 200000`; TLC took 3,286 minutes of worker time, tla-rs 313 |

| Directory | Entries | Classified by the triager | `NEW` after triage |
|---|---:|---:|---:|
| `01parser-fail` | 37 | not read | — |
| `02tlc-crash` | 4,219 | 4,022 | 197 |
| `02tlc-fail` | 3 | 3 | 0 |
| `02gen-crash` | 3 | 0 | 3 |
| `02gen-fail` | 4,208 | 0 | 4,208 |
| `02gen-pass` | 11 | — | — |
| `03aggregator-fail` | 10,238 | 78 | 10,160 |

The triager has no rules for the generic checker, so it leaves every tla-rs crash and failure
`NEW`. The 200,000 entries split by outcome pair; `spec_eval` and `parse` are FuzzTLA's failure
codes for TLC's exit 75 and 150 or 151.

| TLC | tla-rs | Aggregator | Entries |
|---|---|---|---:|
| fail (`spec_eval`) | fail | pass | 81,932 |
| counterexample | fail | pass | 68,910 |
| fail (`parse`) | fail | pass | 17,356 |
| pass | pass | pass | 17,305 |
| pass | fail | fail | 10,159 |
| crash | fail | — | 4,208 |
| fail (`spec_eval`) | pass | fail | 75 |
| parser failure | — | — | 37 |
| crash | pass | — | 11 |
| fail (`parse`) | pass | fail | 3 |
| fail | crash | — | 3 |
| counterexample | pass | fail | 1 |

## 1. tla-rs

14,446 entries were rendered and rerun on tla-rs `3d9db21` and `8713e0b`: the 10,238 aggregator
deviations, the 3 tla-rs crashes, the 11 TLC crashes where tla-rs passed, the 197 TLC crashes the
triager left `NEW`, and 1,000 entries sampled from each of the four pairs that the aggregator
passed. Every rerun gave the stored tla-rs verdict. `8713e0b` gives the same result as `3d9db21`
on all of them but one sampled entry. 1,439 of them were also rerun on TLC, which gave the stored
verdict on all.

### 1.1. Parse errors

tla-rs reports a parse error on 8,776 of the 10,159 entries where TLC passed. The position it
reports gives the cause:

| Entries | Construct | Upstream |
|---:|---|---|
| 8,259 | `Any(S) == CHOOSE x \in S : TRUE` in `RecursionTLC.tla`, which every entry that uses a recursion operator instantiates | #401 |
| 425 | A `LET` operator with an operator parameter, `LocalOp11(parameter10(_)) == ...` | #423 |
| 92 | `UNCHANGED e` for an `e` that is not a variable, such as `UNCHANGED FALSE`, `UNCHANGED (step % 1)` or `UNCHANGED (LET ... IN ...)` | #357, #367 |

tla-rs reads the operators of the standard modules, such as `Any`, `Len` or `Cardinality`, as
keywords in every module, whether it extends the module or not; `src/lexer.rs` lists them. The
pairs that the aggregator passed hide most of these errors:

| Pair | Entries | Sampled | `Any` | `LET` parameter | `UNCHANGED` |
|---|---:|---:|---:|---:|---:|
| TLC counterexample, tla-rs fails | 68,910 | 1,000 | 611 | 51 | 2 |
| TLC fails (`spec_eval`), tla-rs fails | 81,932 | 1,000 | 690 | 147 | 11 |
| TLC fails (`parse`), tla-rs fails | 17,356 | 1,000 | 541 | 41 | 1 |

Scaled to the pairs, `Any` stops tla-rs on about 116,000 of the 200,000 entries and the `LET`
parameter on about 17,000. tla-rs checked the rest, about one entry in three.

### 1.2. New findings

[`tla-rs-001`](../../findings/tla-rs/tla-rs-001.md) explains 113 deviations, such as `013285a5`:
an `EXCEPT` whose path leaves the domain of a sequence, a function or a record. They were
attributed by a build of `8713e0b` that skips such an update, on which 105 of them pass and 3
stop on a later known error; the other 5 update a function over strings and fail with "field ...
not found".

[`tla-rs-002`](../../findings/tla-rs/tla-rs-002.md) explains 61 deviations, such as `006cf857`,
`Init == var0 = (ENABLED FALSE) /\ step = 0`. All 73 rerun entries that stop with "undefined
variable" while evaluating `Init` have `ENABLED` in `Init`.

[`tla-rs-003`](../../findings/tla-rs/tla-rs-003.md) and
[`tla-rs-004`](../../findings/tla-rs/tla-rs-004.md) explain 50 of the 79 deviations where TLC
failed and tla-rs passed, and 7 of the 11 TLC crashes where tla-rs passed: 22 hold `Int` or
`Nat` in a state, such as `1dd0dd19`, `Init == var0 = {Int} /\ step = 0`, 18 compare them with a
finite set, 15 reach `0^0`, and 2 an integer outside TLC's range.

[`tla-rs-005`](../../findings/tla-rs/tla-rs-005.md) explains the 5 deviations where TLC reports
"Evaluating action property Prop failed", four with the subscript `FALSE`.
[`tla-rs-006`](../../findings/tla-rs/tla-rs-006.md) and
[`tla-rs-007`](../../findings/tla-rs/tla-rs-007.md) explain 8 of the evaluation errors where TLC
passed: in the consequent of `FALSE ~>`, such as `76b4aee9`, and in the fairness of the
specification under the property `TRUE`, `var0` or `[]var0`, such as `58071682`.

### 1.3. Known upstream

| Entries | Cause | Upstream |
|---:|---|---|
| 995 | An `Init` that no state satisfies: tla-rs reports "no initial states found", TLC passes with 0 states | #424 |
| 107 | `FALSE` as the subscript of `WF_`, `SF_` or `[A]_`: "undefined variable `FALSE`" | #429 |
| 87 | A `LET` definition the body does not use, or an operator argument, evaluated and failing | #296 |
| 5 | `<<A>>_v` inside a larger action, such as `ENABLED (lbl :: <<A>>_v)` | #188 |
| 4 | A constant `FALSE` invariant (3) or a tautology (1), which TLC rejects and tla-rs checks | #438, #439 |

The `LET` row was attributed by a build of `8713e0b` that defers a failing zero-parameter `LET`
definition to its uses: 83 of the 101 evaluation errors left after `tla-rs-001` then pass, and 3
stop on a later known error; one more, `3f6a6ab9`, is an eager operator argument. The other 7
evaluation errors are in `ENABLED` or a subscript inside a fairness condition or a
property, three of them an `ENABLED <<A>>_v` whose action leaves the variables of `v`
unassigned, as in #436; they were not examined further.

### 1.4. Bounded `Int` and `Nat`

Without `--symbolic-integers`, tla-rs reads `Nat` as `0..100` and `Int` as `-100..100`, as its
`TLA_SUPPORT.md` documents; #226 asks for a warning. The preset does not pass the flag. 19
deviations enumerate `Int` or `Nat`, where TLC reports a non-enumerable set (#430). On `fe7ad7fe`,
TLC finds `Prop == <>IsFiniteSet(Int)` violated and tla-rs passes, because `-100..100` is finite.
The 3 tla-rs crashes, such as `1460bd89`, `Init == var0 \in [Nat -> <<{ 1, 2, 3 }>>[1]] /\ ...`,
exhaust the 4,096 MB building `[0..100 -> S]`, where TLC reports that `Nat` cannot be enumerated.
Rerun with `--symbolic-integers` on `8713e0b`, all 22 fail as in TLC, and `fe7ad7fe` reports the
violation. The flag changes 4 other deviations, which then exit 1: the 3 constant `FALSE`
invariants of §1.3 and one comparison of `tla-rs-003`. Of the sampled entries where both passed,
it changes one, `005f3dd5`, which then fails to enumerate `Nat`.

### 1.5. Hidden by `errors = "nonzero"`

tla-rs prints whether it found a violation or an error, but the aggregator does not read it. Of
the 1,000 sampled entries where TLC found a counterexample, tla-rs reported a violation on 315 and
an error on the others: the parse errors of §1.1, and 21 evaluation errors, 20 of them of
`tla-rs-001`, `tla-rs-002`, #296 and #429, such as `07fd2891`. Of the 1,000 sampled where TLC
failed with `parse`, tla-rs reported a violation on 337, all where TLC rejected a constant `FALSE`
invariant or property with exit 151 (#438, #439). Where TLC failed with `spec_eval`, tla-rs
reported an evaluation error on each of the 152 sampled entries it parsed, mostly the one TLC
reports.

## 2. TLC

| Count | Cause | Document |
|---:|---|---|
| 2,303 | evaluation error while checking liveness, escaped as error 1000 | [`tlc-010`](../../findings/TLC/tlc-010.md) |
| 1,133 | evaluation error in a constant eventuality, escaped as error 1000 | [`tlc-009`](../../findings/TLC/tlc-009.md) |
| 570 | a standard-module error that exits 255 | [`tlc-002`](../../findings/TLC/tlc-002.md) |
| 196 | "must be of forms" (154) or "cannot handle" (42) | [tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md) |
| 16 | as triaged | [`tlc-003`](../../findings/TLC/tlc-003.md) |
| 1 | "In computing ENABLED, TLC expected a boolean expression" on a primed `ENABLED` | as in [`tlx-008`](../../findings/tlx/tlx-008.md) |

The triager has no rule for the temporal-formula limits and leaves them `NEW`. On them, tla-rs
rejected the property, failed on another construct, or passed (3, such as `3b3ab9e0`). No TLC
worker timed out. The aggregator compares nothing where TLC crashed; of the 4,219 TLC crashes,
tla-rs failed on 4,208 and passed 11, which §1.2 covers.

## Follow-ups

- **Recursion library.** Until #401 is fixed, renaming `Any` in
  [`libraries/recursion/RecursionTLC.tla`](../../libraries/recursion/RecursionTLC.tla) would let
  tla-rs check most entries of a tla-rs campaign. Without it, a campaign that drops the recursion
  library is the alternative.
- **Preset.** `generic/tla-rs.toml` should pass `--symbolic-integers`, the mode that follows TLC
  on `Int` and `Nat`.
- **Aggregator.** With `errors = "nonzero"`, a tla-rs error matches a TLC counterexample.
  Classifying tla-rs's "violated" output as a counterexample would expose §1.5 to the aggregator.
- **Upstream reports.** `tla-rs-001` to `tla-rs-007` are ready to report to fabracht/tla-rs.
- **Triager rules.** The triager still has no rules for the generic checker or for the
  temporal-formula limits.

## Method

- **Triage.** `script/triager.py` classified every crash, failure and aggregator entry. A scan of
  all envelopes gave the outcome pairs and stage times.
- **Rendering.** The 14,446 entries were decoded and rendered in one JVM per shard with FuzzTLA
  `84debf75`, as `FuzzInput.tla` and `FuzzInput.cfg`, and for tla-rs without the `EXTENDS` of
  `Apalache` and `Variants`, as the generic stage writes them, beside `RecursionTLC.tla`.
- **Reruns.** Each rendered entry was rerun on tla-rs `3d9db21` and `8713e0b`
  (`8713e0bb4c279739202bd38192a4367ed904118c`), built with cargo 1.99.1 on aarch64 Linux
  (`make tla-rs-build`), with the corpus's arguments, a 120 s limit and 4 GiB of address space,
  and on `8713e0b` with `--symbolic-integers`. 1,439 entries, those where tla-rs passed or the
  cause needed TLC's message, were rerun on TLC with the corpus's `tla2tools.jar`, `-fp 61` and its
  seed on OpenJDK 25.0.5.1.
- **Classes.** Parse errors were classified by the source at the position tla-rs reports.
  `tla-rs-001` and #296 were attributed by rerunning with builds of `8713e0b` patched to skip an
  `EXCEPT` update outside the domain and to defer a failing `LET` definition. The findings were
  reduced by hand, and every row of their tables was run on TLC and both tla-rs revisions. The
  fabracht/tla-rs issues and pull requests were searched on 2026-12-11 for each class.
