# corpus112-tla-rs: a pbt campaign of TLC against tla-rs 74717cf

This report records what corpus112-tla-rs found. It is the second campaign of TLC against
[tla-rs](https://github.com/fabracht/tla-rs), after
[corpus104-tls-rs](corpus104-tls-rs-pbt.md), run as the generic checker
([ADR 0033](../decisions/0033-generic-checker.md)) with `generic/tla-rs.toml` and
`errors = "nonzero"`: the aggregator compares only whether tla-rs exits 0. It is a `pbt` campaign
of 500,000 `module` entries against TLC `7c00e6c` and tla-rs `74717cf`, four commits after the
`3d9db21` of corpus104-tls-rs. Every tla-rs result in this report was also checked on tla-rs
`cf09881`, the head of `main` on 2026-12-17.

"Known" means recorded in [`findings/`](../../findings/) or
[`conformance/`](../../conformance/) at FuzzTLA `67286969`, or reported upstream in
fabracht/tla-rs issues by 2026-12-17.

## Summary

- **tla-rs still parses only part of the corpus.** `Any(S)` in `RecursionTLC.tla` still stops
  tla-rs (fabracht/tla-rs#401, open), on 19,140 of the 24,059 deviations where TLC passed and on
  53% to 68% of the sampled entries of the pairs that the aggregator passed. A `LET` operator with an operator
  parameter (#423, open) stops 1,370 more.
- **tla-rs, new defects.** Three, all still in `cf09881`:
  - [`tla-rs-008`](../../findings/tla-rs/tla-rs-008.md), 8 deviations: the subscript `v` of
    `WF_v(A)` and `ENABLED <<A>>_v` is evaluated in every state, where TLC evaluates it only on
    steps of `A`.
  - [`tla-rs-009`](../../findings/tla-rs/tla-rs-009.md), 3 deviations: a later bound of a
    quantifier or set map is not evaluated when an earlier bound is empty.
  - [`tla-rs-010`](../../findings/tla-rs/tla-rs-010.md), 1 deviation: the body of a function
    constructor is evaluated where TLC defers it, and deferred where TLC evaluates it.

  [`tla-rs-006`](../../findings/tla-rs/tla-rs-006.md) now also covers the branch that a constant
  condition drops from an `IF` over temporal formulas, 1 deviation.
- **tla-rs, known defects of corpus104-tls-rs.** All seven are still in `cf09881`:
  `tla-rs-001` (420), `tla-rs-002` (94), `tla-rs-003` (50), `tla-rs-004` (25),
  `tla-rs-005` (15), `tla-rs-006` (19) and `tla-rs-007` (19).
- **tla-rs, known upstream.** #424, an `Init` without states (2,249), #296, eager `LET`
  definitions and arguments (332, fixed by #307 after `74717cf`), #429, `FALSE` as a subscript
  (215), #357 and #367, `UNCHANGED` of an expression (187, fixed by #547), #500, `..` against set
  operators (3), and #438 and #439, constant properties that TLC rejects (9).
- **Preset.** The bounded `Int` and `Nat` of tla-rs explain 70 deviations where TLC failed, one
  spurious violation, 2 TLC crashes where tla-rs passed and 20 of the 21 tla-rs crashes;
  `--symbolic-integers` follows TLC on all of them.
- **Exit statuses.** tla-rs `cf09881` exits with TLC's statuses (#529): of 1,000 sampled entries
  where TLC found a counterexample, it reports a violation, 12 or 13, on 272.
- **TLC.** No new TLC defect. The crashes are the known `tlc-010` (9,610), `tlc-009` (3,125),
  `tlc-002` (1,917), `tlc-003` (31), `tlc-performance-003` (13), `tlc-performance-001` (4),
  `tlc-012` (4), `tlc-011` (1), the documented temporal-formula limits (564), and 4 resource
  exhaustions that were not examined.

## Setup

| Item | Value |
|---|---|
| Technique, kind | `pbt`, `module`; `ignore = ["unbound", "exotic"]`, and `fold` and `variant` by `apalache = false`; `always`, `eventually`, `leads_to` and `enum_set` weighted ×16, `name` ×8; the `recursion` library as custom operators, `link = "diff"` |
| Generator | `max_steps = 5`, `max_variables = 3`, `integer_literals = "boundary"`, `max_collection_size = 8`, seed `8031370754347715125`; generations of 1,000 with `feedback_ratio = 0.5` |
| Checkers | `tlc` (1 worker, 8,192 MB) and `generic` (16 concurrent invocations, 8,192 MB); timeouts 300 s for both |
| Known-defect quarantine | `signatures/known-defects.toml`; 61,173 candidates matched, 1,062 kept in `00-known-defects` |
| TLC | `tools/tla2tools.jar`, tlaplus/tlaplus `7c00e6c` (`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16), `-fp 36` |
| tla-rs | `tools/tla-rs`, fabracht/tla-rs `74717cf` (`74717cf6fdcd69e668714b6643a955a58cc54eac`, 2026-12-11, version 0.24.13), an x86-64 build; arguments `--allow-deadlock --config {config} {module}`, `errors = "nonzero"`, `apalache = false` |
| Apalache | not run |
| FuzzTLA | `67286969`, the head of `main` when the campaign started, used to triage, render and rerun the entries |
| Run | 2026-12-16 19:31 to 2026-12-17 03:17 (CET), 500 generations, until `max_entries = 500000`; TLC took 8,644 minutes of worker time, tla-rs 836 |

| Directory | Entries | Classified by the triager | `NEW` after triage |
|---|---:|---:|---:|
| `01parser-fail` | 121 | not read | — |
| `02tlc-crash` | 15,278 | 14,704 | 574 |
| `02tlc-fail` | 20 | 20 | 0 |
| `02gen-crash` | 21 | 0 | 21 |
| `02gen-fail` | 15,262 | 0 | 15,262 |
| `02gen-pass` | 15 | — | — |
| `03aggregator-fail` | 24,226 | 167 | 24,059 |

The triager has no rules for the generic checker, so it leaves every tla-rs crash and failure
`NEW`. The 574 `NEW` TLC crashes include 2 timeouts. The 500,000 entries split by outcome pair;
`spec_eval` and `parse` are FuzzTLA's failure codes for TLC's exit 75 and 150 or 151.

| TLC | tla-rs | Aggregator | Entries |
|---|---|---|---:|
| fail (`spec_eval`) | fail | pass | 209,086 |
| counterexample | fail | pass | 173,330 |
| pass | pass | pass | 39,729 |
| fail (`parse`) | fail | pass | 38,210 |
| pass | fail | fail | 24,059 |
| crash | fail | — | 15,262 |
| fail (`spec_eval`) | pass | fail | 163 |
| parser failure | — | — | 121 |
| fail | crash | — | 20 |
| crash | pass | — | 15 |
| fail (`parse`) | pass | fail | 4 |
| crash | crash | — | 1 |

## 1. tla-rs

28,828 entries were rendered and rerun on tla-rs `74717cf` and `cf09881`: the 24,226 aggregator
deviations, the 21 tla-rs crashes, the 15 TLC crashes where tla-rs passed, the 574 TLC crashes the
triager left `NEW`, and 1,000 entries sampled from each of the four pairs that the aggregator
passed. Every rerun on `74717cf` gave the stored tla-rs verdict.

### 1.1. TLC passed, tla-rs failed

| Entries | Cause | Document or upstream |
|---:|---|---|
| 19,140 | `Any(S) == CHOOSE x \in S : TRUE` in `RecursionTLC.tla` does not parse | #401 |
| 2,249 | An `Init` that no state satisfies: tla-rs reports "no initial states found", TLC passes with 0 states | #424 |
| 1,370 | A `LET` operator with an operator parameter does not parse | #423 |
| 420 | `EXCEPT` at an argument outside the domain | [`tla-rs-001`](../../findings/tla-rs/tla-rs-001.md) |
| 332 | A `LET` definition the body does not use, or an operator argument, evaluated and failing | #296, fixed by #307 |
| 215 | `FALSE` as the subscript of `WF_`, `SF_` or `[A]_`: "undefined variable `FALSE`" | #429 |
| 187 | `UNCHANGED e` for an `e` that is not a variable | #357, #367, fixed by #547 |
| 94 | `ENABLED` on the right side of an initial assignment | [`tla-rs-002`](../../findings/tla-rs/tla-rs-002.md) |
| 19 | A `FALSE ~>` property, or a constant `IF`, with a failing operand | [`tla-rs-006`](../../findings/tla-rs/tla-rs-006.md) |
| 19 | The fairness of the specification under a property without a liveness part | [`tla-rs-007`](../../findings/tla-rs/tla-rs-007.md) |
| 8 | The subscript of a `WF` condition whose action has no step | [`tla-rs-008`](../../findings/tla-rs/tla-rs-008.md) |
| 3 | `a .. b \ S` or `a .. b \intersect S` read as `a .. (b \ S)` | #500 |
| 1 | A function constructor in a fairness subscript, `70d6a12a` | [`tla-rs-010`](../../findings/tla-rs/tla-rs-010.md) |
| 1 | `IsFiniteSet(Int)` is `TRUE` with the bounded `Int`, `647bd0fe` | §1.4 |
| 1 | An undefined primed bound variable in `Next`, `efecde8b`, which passes on `cf09881` | — |

Parse errors were classified by the position of the first definition that tla-rs fails to parse.
The `tla-rs-001` row was attributed by a build of `cf09881` that skips an `EXCEPT` update outside
the domain: 410 of the entries then pass and 10 stop on a later known error, #424 or #429. The
#296 row was attributed by a build of `0872114`, the commit of #307: 326 entries pass on it and 6
stop on a later known error. On `cf09881` all 420 `tla-rs-001` entries still stop on the
`EXCEPT`, 7 of them now that the #296 error that stopped them first is fixed, and all 19
`tla-rs-007` entries give the same error.

### 1.2. New findings

[`tla-rs-008`](../../findings/tla-rs/tla-rs-008.md) explains 8 deviations, such as `52da4ad7`,
`Prop == WF_(CHOOSE bound16 \in {{ (-var0), var1 }} \intersect { {1}, {2}, {3} }: FALSE)(FALSE)`.
TLC never evaluates the subscript, because `ENABLED <<A>>_v` evaluates `A` first and the action
has no step. All 8 pass on a build of `cf09881` that evaluates the subscript only where an `A`
step needs it. Six have the condition as the property and two in the fairness of the
specification.

[`tla-rs-009`](../../findings/tla-rs/tla-rs-009.md) explains 3 of the 167 deviations where TLC
failed and tla-rs passed, such as `95762ab7`: an existential parameter of `Next` ranges over
`{ e : mapped5 \in {}, mapped6 \in (CASE FALSE -> { TRUE, FALSE }), ... }`. TLC evaluates the
`CASE` and stops; tla-rs never reaches it. The triager labels them
[`case-without-matching-arm`](../../conformance/case-without-matching-arm.md).

[`tla-rs-010`](../../findings/tla-rs/tla-rs-010.md) explains `70d6a12a`, where tla-rs reports
that the action of `WF_v(A)` leaves a variable of `v` unassigned. The variable occurs only in the
body of a function constructor in a tuple, which TLC never evaluates. The reproduction shows the
same difference outside fairness, in both directions.

[`tla-rs-006`](../../findings/tla-rs/tla-rs-006.md) gains the constant `IF` of `4e51c8dc`,
`[]((IF FALSE THEN Head(<<<<TRUE>>, <<FALSE>>>>[step]) ~> FALSE ELSE FALSE) ~> FALSE)`: tla-rs
translates `IF c THEN A ELSE B` into `(c /\ A) \/ (~c /\ B)` and evaluates the state predicates
of `A`, where TLC drops the branch.

### 1.3. TLC failed, tla-rs passed

| Entries | Cause | Document or upstream |
|---:|---|---|
| 70 | `Int` or `Nat` enumerated as `-100..100` or `0..100` | §1.4 |
| 49 | `Int` or `Nat` compared with a finite set or held in a state, also with `--symbolic-integers` | [`tla-rs-003`](../../findings/tla-rs/tla-rs-003.md) |
| 21 | `0^0` (17) or an integer outside TLC's range (4) | [`tla-rs-004`](../../findings/tla-rs/tla-rs-004.md) |
| 14 | "Evaluating action property Prop failed", with `[][A]_FALSE` or `[][A]_var1` | [`tla-rs-005`](../../findings/tla-rs/tla-rs-005.md) |
| 9 | A constant `FALSE` invariant (4) or a tautology (5), which TLC rejects | #438, #439 |
| 3 | A later bound of a set map whose first bound is empty | [`tla-rs-009`](../../findings/tla-rs/tla-rs-009.md) |
| 1 | `ENABLED ((var0 \in { TRUE, FALSE })')`, which TLC cannot evaluate: no conjunct assigns `var0'` | TLC restriction |

The last row, `133458a7`, is TLC's restriction that an action assigns each primed variable by
`x' = e` or `x' \in S`; tla-rs gives the value that TLA+ defines. The triager labels it
`apalache-printer-008`, whose TLC message it shares.

Of the 15 entries where TLC crashed and tla-rs passed, 8 are `[](SF_v(A))` properties that TLC
rejects as "must be of forms" ([tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md)),
3 are `0^0` (`tla-rs-004`), 3 are `Int` (§1.4 and `tla-rs-003`), and 1 is `tla-rs-005`.

### 1.4. Bounded `Int` and `Nat`

The preset still does not pass `--symbolic-integers`. Rerun with it on `cf09881`, the 70
deviations of §1.3 fail as in TLC, and `647bd0fe`, where tla-rs reports
`Inv == IsFiniteSet(Int) \in {...[FALSE]}` violated, passes as in TLC. 20 of the 21 tla-rs
crashes, such as `c084d7a6`, exhaust the memory limit enumerating `Int` as `-100..100`, mostly
as the domain of a function set, where TLC reports a non-enumerable set or rejects a constant
`FALSE` invariant first; with the flag they fail with "cannot enumerate the infinite set". The other crash, `6a50c865`, builds the interval
`-2147483648 .. 1` and runs out of memory with or without the flag; TLC rejects the literal
`2147483648` as outside its range, the `tla-rs-004` class.

### 1.5. Hidden by `errors = "nonzero"`

tla-rs `cf09881` exits with TLC's statuses (#529), so the reruns show what the aggregator does not
compare. Of the 1,000 sampled entries where TLC found a counterexample, tla-rs reports a
violation on 272; the others stop on `Any` (532), a parse error (183) or an evaluation error of
the classes above (13). Of the 1,000 where TLC failed with `parse`, tla-rs reports a violation on
318, all a constant `FALSE` invariant (265), property (48) or specification conjunct (5) that TLC
rejects (#438, #439). Of the 1,000 where TLC failed with `spec_eval`, tla-rs reports a violation
on 2, both on a comparison with `Int` or a state that holds it (`tla-rs-003`). On the 1,000 sampled entries where both
passed, both revisions pass.

## 2. TLC

| Count | Cause | Document |
|---:|---|---|
| 9,610 | evaluation error while checking liveness, escaped as error 1000 | [`tlc-010`](../../findings/TLC/tlc-010.md) |
| 3,125 | evaluation error in a constant eventuality, escaped as error 1000 | [`tlc-009`](../../findings/TLC/tlc-009.md) |
| 1,917 | a standard-module error that exits 255 | [`tlc-002`](../../findings/TLC/tlc-002.md) |
| 564 | "must be of forms" (439), "cannot handle" (60), a quantifier bound that depends on the state (56) or is not enumerable (9) | [tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md) |
| 31 | as triaged | [`tlc-003`](../../findings/TLC/tlc-003.md) |
| 13 | as triaged | [`tlc-performance-003`](../../findings/tlc-performance/tlc-performance-003.md) |
| 5 | "In computing ENABLED, TLC expected a boolean expression" on a primed variable used as an action | TLC restriction |
| 4 | as triaged | [`tlc-performance-001`](../../findings/tlc-performance/tlc-performance-001.md), [`tlc-012`](../../findings/TLC/tlc-012.md) (4 each) |
| 4 | heap exhausted (2) or 300 s timeout (2), on recursion-library operators | not examined |
| 1 | a constant bound of `\A` around a temporal formula fails, `373cbff9` | [`tlc-011`](../../findings/TLC/tlc-011.md) |

The triager has no rule for the temporal-formula limits and leaves them `NEW`. The 4 resource
exhaustions were not reduced: tla-rs stops on `Any` in all four, so they compare nothing. One
timeout, `a5715211`, is in `TLCStateMut.toString` called from `ModelChecker.modelCheckImpl`,
the other, `6aa86f62`, in `SetEnumValue.cup`.

## Follow-ups

- **Recursion library.** #401 is still open. Renaming `Any` in
  [`libraries/recursion/RecursionTLC.tla`](../../libraries/recursion/RecursionTLC.tla) would let
  tla-rs check about twice as many entries; without it, a tla-rs campaign spends most of its
  entries on one known parse error.
- **Preset.** `generic/tla-rs.toml` should pass `--symbolic-integers`. Once the submodule reaches
  a revision with #529, `errors = "exact"` would compare violations and errors; tla-rs then exits
  255 for an evaluation error while checking liveness, where TLC exits 75 or, by `tlc-010`, 255
  (#567).
- **Upstream reports.** `tla-rs-001` to `tla-rs-010` are ready to report to fabracht/tla-rs.
- **Triager rules.** The triager still has no rules for the generic checker or for the
  temporal-formula limits, and its `apalache-printer-008` rule also matches TLC's restriction on
  primed `ENABLED`.
- **TLC.** The two TLC timeouts could be reduced to check for a performance defect.

## Method

- **Triage.** `script/triager.py` classified every crash, failure and aggregator entry. A scan of
  all envelopes gave the outcome pairs and stage times.
- **Rendering.** The 28,828 entries were decoded and rendered in one JVM per shard with FuzzTLA
  `67286969`, as `FuzzInput.tla` and `FuzzInput.cfg`, and for tla-rs without the `EXTENDS` of
  `Apalache` and `Variants`, as the generic stage writes them, beside `RecursionTLC.tla`.
- **Reruns.** Each rendered entry was rerun on tla-rs `74717cf` and `cf09881`
  (`cf09881e79ba2df871f4263b78f3b4c713acb858`), built with cargo 1.99.1 on aarch64 Linux
  (`make tla-rs-build`), with the corpus's arguments, a 120 s limit and 4 GiB of address space,
  and, where TLC failed or crashed, on `cf09881` with `--symbolic-integers`. Entries whose cause
  needed TLC's message were rerun on TLC with the corpus's `tla2tools.jar`, `-fp 36` and its seed
  on OpenJDK 25.0.5.1.
- **Classes.** Parse errors were classified by the source at the position tla-rs reports.
  `tla-rs-001`, `tla-rs-008` and #296 were attributed by rerunning with builds of `cf09881`
  patched to skip an `EXCEPT` update outside the domain and to defer the subscript of a fairness
  condition or step, and with a build of `0872114`. The findings were reduced by hand, and every
  row of their tables was run on TLC and on both tla-rs revisions. The fabracht/tla-rs issues and
  pull requests were searched on 2026-12-17 for each class.
