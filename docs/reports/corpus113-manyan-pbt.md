# corpus113-manyan: a pbt campaign of TLC against tla-rs 74717cf

This report records what corpus113-manyan found. Despite its name, the campaign ran
[tla-rs](https://github.com/fabracht/tla-rs), not Manyan: its `[generic]` table is
`generic/tla-rs.toml`, and `tools/` holds tla-rs `74717cf` and no Manyan executable. It repeats
[corpus112-tla-rs](corpus112-tla-rs-pbt.md) with other seeds and twice as many entries: a `pbt`
campaign of 1,000,000 `module` entries against TLC `7c00e6c` and tla-rs `74717cf`, run as the
generic checker ([ADR 0033](../decisions/0033-generic-checker.md)) with `errors = "nonzero"`.
Every tla-rs result in this report was also checked on tla-rs `ddadc76`, the head of `main` on
2026-12-18.

"Known" means recorded in [`findings/`](../../findings/) or
[`conformance/`](../../conformance/) at FuzzTLA `f70b4006`, or reported upstream in
fabracht/tla-rs issues by 2026-12-18.

## Summary

- **tla-rs still parses only part of the corpus.** `Any(S)` in `RecursionTLC.tla` stops tla-rs
  (fabracht/tla-rs#401, open) on 45,348 of the 55,113 deviations where TLC passed, 82%, and a
  `LET` operator with an operator parameter (#423, open) on 2,245 more.
- **tla-rs, new defects.** Three, all still in `ddadc76`:
  - [`tla-rs-011`](../../findings/tla-rs/tla-rs-011.md), 11 deviations: the consequent `Q` of
    `[]P ~> Q` and `[]P => <>Q` is evaluated where `P` never holds, which TLC never does; the
    defect of [`manyan-017`](../../findings/manyan/manyan-017.md).
  - [`tla-rs-012`](../../findings/tla-rs/tla-rs-012.md), 3 deviations: `<<A>>_c` with a
    constant `c` cannot be evaluated under `ENABLED` inside a negation or `[B]_v`.
  - [`tla-rs-013`](../../findings/tla-rs/tla-rs-013.md), 1 deviation: a function or set filter
    over `Int` or `Nat` that is only an element of a set is evaluated, also with
    `--symbolic-integers`, where TLC keeps it unevaluated.
- **tla-rs, known defects.** All ten of corpus104-tls-rs and corpus112-tla-rs recur and are
  still in `ddadc76`: `tla-rs-001` (774), `tla-rs-002` (276), `tla-rs-003` (158),
  `tla-rs-004` (39), `tla-rs-005` (103), `tla-rs-006` (13), `tla-rs-007` (44, one of which passes
  on `ddadc76`), `tla-rs-008` (8), `tla-rs-009` (1) and `tla-rs-010` (2).
- **tla-rs, known upstream.** #424, an `Init` without states (4,582), #296, eager `LET`
  definitions and arguments (876, fixed by #307), #429, `FALSE` as a subscript (459), #357 and
  #367, `UNCHANGED` of an expression (444, fixed by #547), #500, `..` against set operators (6),
  #438 and #439, constant properties that TLC rejects (23), and #189, `%` with a non-positive
  divisor (3, fixed by #283). 15 more deviations stop on an error that `cf09881` no longer
  reports, and then on #424, #429 or #423, or pass.
- **Preset.** The bounded `Int` and `Nat` of tla-rs explain 276 deviations where TLC failed or
  found a counterexample, 3 where TLC passed, 7 TLC crashes where tla-rs passed and 12 of the
  21 tla-rs crashes; `--symbolic-integers` follows TLC on all of them.
- **Resources.** The other 9 tla-rs crashes exhaust its memory, also with
  `--symbolic-integers`: 8 on state spaces of millions of states, on which TLC found a
  counterexample in 5, and 1 on an interval bounded by a literal outside TLC's range.
- **TLC.** No new TLC defect. [`tlc-003`](../../findings/TLC/tlc-003.md) gains a form, the
  function set `[Nat -> R]` inside a set of sets (6 crashes), and the triager a rule for it. The
  other crashes are the known `tlc-010` (17,981), `tlc-009` (6,595), `tlc-002` (3,229),
  `tlc-003` (119), `tlc-performance-001` (35) and `tlc-012` (7), the documented
  temporal-formula limits (1,073), and 65 timeouts and heap exhaustions.

## Setup

| Item | Value |
|---|---|
| Technique, kind | `pbt`, `module`; `ignore = ["unbound", "exotic"]`, and `fold` and `variant` by `apalache = false`; `always`, `eventually`, `leads_to` and `enum_set` weighted ×16, `name` ×8; the `recursion` library as custom operators, `link = "diff"` |
| Generator | `max_steps = 5`, `max_variables = 3`, `integer_literals = "boundary"`, `max_collection_size = 8`, seed `6213833653291668502`; generations of 1,000 with `feedback_ratio = 0.5` |
| Checkers | `tlc` (1 worker, 8,192 MB) and `generic` (16 concurrent invocations, 8,192 MB); timeouts 300 s for both |
| Known-defect quarantine | `signatures/known-defects.toml`; 124,421 candidates matched, 1,124 kept in `00-known-defects` |
| TLC | `tools/tla2tools.jar`, tlaplus/tlaplus `7c00e6c` (`7c00e6c4f31e587b17fdd8a9a619ddd150d2bd6e`, tla2tools 2026-12-16), `-fp 27` |
| tla-rs | `tools/tla-rs`, fabracht/tla-rs `74717cf` (`74717cf6fdcd69e668714b6643a955a58cc54eac`, 2026-12-11, version 0.24.13), an x86-64 build; arguments `--allow-deadlock --config {config} {module}`, `errors = "nonzero"`, `apalache = false` |
| Apalache | not run |
| FuzzTLA | the generator and libraries of `67286969`, unchanged through `f70b4006`; `67286969` rendered the entries |
| Run | 2026-12-17 08:52 to 2026-12-18 05:08 (CET) on an x86-64 Linux host, 1,000 generations, until `max_entries = 1000000`; TLC took 17,238 minutes of worker time, tla-rs 1,713 |

| Directory | Entries | Classified by the triager | `NEW` after triage |
|---|---:|---:|---:|
| `01parser-fail` | 242 | not read | — |
| `02tlc-crash` | 29,110 | 27,966 | 1,144 |
| `02tlc-fail` | 7 | 7 | 0 |
| `02gen-crash` | 21 | 0 | 21 |
| `02gen-fail` | 29,048 | 0 | 29,048 |
| `02gen-pass` | 53 | — | — |
| `03aggregator-fail` | 55,681 | 564 | 55,117 |

The triager has no rules for the generic checker. The 1,144 `NEW` TLC crashes include 41
timeouts. The 1,000,000 entries split by outcome pair; `spec_eval` and `parse` are FuzzTLA's
failure codes for TLC's exit 75 and 150 or 151.

| TLC | tla-rs | Aggregator | Entries |
|---|---|---|---:|
| fail (`spec_eval`) | fail | pass | 403,622 |
| counterexample | fail | pass | 326,028 |
| pass | pass | pass | 94,067 |
| fail (`parse`) | fail | pass | 91,238 |
| pass | fail | fail | 55,113 |
| crash | fail | — | 29,048 |
| fail (`spec_eval`) | pass | fail | 548 |
| parser failure | — | — | 242 |
| crash | pass | — | 53 |
| fail (`parse`) | pass | fail | 16 |
| crash | crash | — | 9 |
| fail | crash | — | 7 |
| counterexample | crash | — | 5 |
| counterexample | pass | fail | 4 |

## 1. tla-rs

60,880 entries were rendered and rerun on tla-rs `74717cf` and `ddadc76`: the 55,681 aggregator
deviations, the 21 tla-rs crashes, the 53 TLC crashes where tla-rs passed, the 1,144 TLC crashes
the triager left `NEW`, and 1,000 entries sampled from each of the four pairs that the
aggregator passed. Every rerun on `74717cf` gave the stored tla-rs verdict.

### 1.1. TLC passed, tla-rs failed

| Entries | Cause | Document or upstream |
|---:|---|---|
| 45,348 | `Any(S) == CHOOSE x \in S : TRUE` in `RecursionTLC.tla` does not parse | #401 |
| 4,582 | An `Init` that no state satisfies: tla-rs reports "no initial states found", TLC passes with 0 states | #424 |
| 2,245 | A `LET` operator with an operator parameter does not parse | #423 |
| 876 | A `LET` definition the body does not use, or an operator argument, evaluated and failing | #296, fixed by #307 |
| 774 | `EXCEPT` at an argument outside the domain | [`tla-rs-001`](../../findings/tla-rs/tla-rs-001.md) |
| 459 | `FALSE` as the subscript of `WF_`, `SF_` or `[A]_`: "undefined variable `FALSE`" | #429 |
| 444 | `UNCHANGED e` for an `e` that is not a variable | #357, #367, fixed by #547 |
| 276 | `ENABLED` on the right side of an initial assignment | [`tla-rs-002`](../../findings/tla-rs/tla-rs-002.md) |
| 44 | The fairness of the specification under a property without a liveness part | [`tla-rs-007`](../../findings/tla-rs/tla-rs-007.md) |
| 15 | An evaluation error that `cf09881` no longer reports; it then stops on #424 (6), #429 (4) or #423 (3), or passes (2) | — |
| 13 | A constant `FALSE`, or `<<FALSE>>[1]`, left of `~>` with a failing consequent | [`tla-rs-006`](../../findings/tla-rs/tla-rs-006.md) |
| 11 | The consequent of `[]P ~> Q` where `P` never holds | [`tla-rs-011`](../../findings/tla-rs/tla-rs-011.md) |
| 8 | The subscript of a `WF` condition whose action has no step | [`tla-rs-008`](../../findings/tla-rs/tla-rs-008.md) |
| 6 | `a .. b \ S` or `a .. b \intersect S` read as `a .. (b \ S)` | #500 |
| 3 | `<<A>>_FALSE` under `ENABLED`, inside `~` or `[B]_v` | [`tla-rs-012`](../../findings/tla-rs/tla-rs-012.md) |
| 3 | `IsFiniteSet(Int)` or `IsFiniteSet(Nat)` is `TRUE` with the bounded `Int` | §1.4 |
| 2 | The body of a function constructor in a primed record or tuple under `ENABLED`, `cf4e18e7` and `a7d7c992` | [`tla-rs-010`](../../findings/tla-rs/tla-rs-010.md) |
| 2 | A quantifier bound around a temporal formula that applies an operator of `RecursionTLC.tla`, `d04ab514` and `b20247f0`: "must range over a set that does not depend on the state" | #401 |
| 1 | A function over a filter of `Int` as the single element of an `\E` bound, `413557ea` | [`tla-rs-013`](../../findings/tla-rs/tla-rs-013.md) |
| 1 | `CHOOSE` picks another witness, whose domain is not `1..1`, `9cfc618b` | [choose-multiple-witnesses](../../conformance/choose-multiple-witnesses.md) |

Parse errors were classified by the position of the first definition that tla-rs fails to parse,
and evaluation errors by message and by the definition where they arise. The `tla-rs-001`,
`tla-rs-008` and #296 rows were attributed as in corpus112-tla-rs, by the patched builds of
`cf09881` and the build of `0872114`; 16 of the `UNCHANGED` entries stop on the line after
`UNCHANGED (<<`, where the position heuristic misses them. On `ddadc76`, 228 of the 444
`UNCHANGED` entries pass and 216 stop on a later known error, mostly #401. The 2 #401 entries of
the quantifier row reject the bound before the module is parsed; `ddadc76` reports #401 itself on
`b20247f0`. The 13 `tla-rs-007` entries with the message of corpus104-tls-rs add 31 with the
"`ENABLED <<A>>_v` leaves variables unassigned" message that corpus112-tla-rs counted there.

### 1.2. New findings

[`tla-rs-011`](../../findings/tla-rs/tla-rs-011.md) explains 11 deviations. Nine are
`[]var1 ~> Q`, such as `71234012`,
`[]var1 ~> (CHOOSE bound13 \in {(IsFiniteSet({ [field1 |-> TRUE], [field1 |-> FALSE] }))}: var1)`;
TLC passes all nine with `~var1` as an extra invariant, so `var1` never holds. The other two,
`628759bb` and `f364ab07`, have a constant antecedent under `[]`. tla-rs evaluates every state
predicate of a property in every state before it checks the property, the cause it shares with
`tla-rs-006`.

[`tla-rs-012`](../../findings/tla-rs/tla-rs-012.md) explains 3 deviations: `d1ea3b9a` and
`fb9c86d6`, `Inv == ENABLED (~(<<(FALSE \in { TRUE, FALSE })>>_FALSE))`, and `7db93447`,
`ENABLED ([(<<var0>>_FALSE)]_var0)`. tla-rs reports "cannot evaluate `$primed'`: no next-state
values are in scope". This is not #429: that parser defect names the subscript of `WF_` and `SF_`
as a variable.

[`tla-rs-013`](../../findings/tla-rs/tla-rs-013.md) explains `413557ea`, where an existential
parameter of `Next` ranges over
`{[arg6 \in {filtered7 \in Int: (CHOOSE bound8 \in UNION ({ {1}, {2}, {3} }): FALSE) >= 1} |-> arg6]}`.
TLC never evaluates the filter. tla-rs stops on the `CHOOSE`, and with `--symbolic-integers` on
the enumeration of `Int`.

### 1.3. TLC failed, tla-rs passed

| Entries | Cause | Document or upstream |
|---:|---|---|
| 276 | `Int` or `Nat` enumerated as `-100..100` or `0..100` | §1.4 |
| 143 | `Int` or `Nat` compared with a finite set or held in a state, also with `--symbolic-integers` | [`tla-rs-003`](../../findings/tla-rs/tla-rs-003.md) |
| 91 | "Evaluating action property Prop failed", with `[][A]_FALSE` (86) or `[][A]_var` (5) | [`tla-rs-005`](../../findings/tla-rs/tla-rs-005.md) |
| 32 | `0^0` (30) or an integer outside TLC's range (2) | [`tla-rs-004`](../../findings/tla-rs/tla-rs-004.md) |
| 23 | A constant `FALSE` invariant (15) or property (8), which TLC rejects | #438, #439 |
| 2 | `%` with a non-positive divisor | #189, fixed by #283 |
| 1 | A later bound of a set map whose first bound is empty, `96a0bd1a` | [`tla-rs-009`](../../findings/tla-rs/tla-rs-009.md) |

The 276 include the 4 entries where TLC found a counterexample and tla-rs passed: each applies
`IsFiniteSet` to `Int` under `<>` or `[]`, as `5b431862`, `Prop == <>([](<>IsFiniteSet(Int)))`,
and the bounded `Int` is finite. On `ddadc76` the 2 `%`
entries fail as in TLC. The triager labels these 568 entries with the
[`conformance/`](../../conformance/) document of TLC's message, such as
[quantification-over-infinite-set](../../conformance/quantification-over-infinite-set.md) (164)
for most of the `Int` row, and
[choose-without-witness](../../conformance/choose-without-witness.md) (46),
[case-without-matching-arm](../../conformance/case-without-matching-arm.md) (22),
[function-application-outside-domain](../../conformance/function-application-outside-domain.md)
(22) and `apalache-printer-008` (1) for the `tla-rs-005` row, by the error in `A`.

Of the 53 entries where TLC crashed and tla-rs passed, 15 compare `Int` or `Nat` with a finite
set (`tla-rs-003`), 12 are `tla-rs-005`, 10 are `[](SF_v(A))` properties that TLC rejects as
"must be of forms" ([tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md)),
7 are `0^0` or an overflow (`tla-rs-004`), 7 are the preset (§1.4), 1 is #189, and 1,
`3640c033`, is `SF_var0(var0)`, whose action TLC rejects because it does not prime `var0`.

### 1.4. Bounded `Int` and `Nat`, and resources

The preset still does not pass `--symbolic-integers`. Rerun with it on `ddadc76`, the 276
deviations of §1.3, the 7 TLC crashes and 12 of the 21 tla-rs crashes fail as in TLC, the latter
with "cannot enumerate the infinite set Int" where the default build exhausts its memory
enumerating `Int` or `Nat`. In the 3 deviations of §1.1 where TLC passed, `bbf1b6e6` and
`5e59d353` report an invariant over `IsFiniteSet(Int)` or `IsFiniteSet(Nat)` violated, and pass
with the flag; `19948873` takes the branch of `IF IsFiniteSet(Nat)` that TLC does not, and with
the flag stops on `tla-rs-001`.

The other 9 tla-rs crashes exhaust its memory with or without the flag. On 8, TLC explores 3 to
13 million states: it found a counterexample in 5 (`2777208b`, `fced9262`, `f55a5ca2`,
`88cb3fb4`, `e7386cd0`), exhausted its heap in `3bdef916` and timed out in `fa58f560` and
`387a3d35`. tla-rs holds the state graph in memory and does not reach the violation. In the
ninth, `d9e9585d`, tla-rs builds an interval bounded by `-242896586235` and asks for 5.8 TB;
TLC rejects the literal as outside its range, the `tla-rs-004` class.

### 1.5. Hidden by `errors = "nonzero"`

tla-rs `ddadc76` exits with TLC's statuses (#529), so the reruns show what the aggregator does
not compare. Of the 1,000 sampled entries where TLC found a counterexample, tla-rs reports a
violation on 356; the others stop on #401 (576), a parse error (52) or an evaluation error (16).
The 16 are known: in 13, TLC reports an invariant violation once `EXCEPT` at index 0 returns the
function, and tla-rs stops on the `EXCEPT` (`tla-rs-001`; a build that skips it reports TLC's
violation); 2 are `tla-rs-002` and 1 is #429. Of the 1,000 where TLC failed with `parse`, tla-rs
reports a violation on 384, a constant `FALSE` invariant or property that TLC rejects
(#438, #439; 10 checked on TLC). Of the 1,000 where TLC failed with `spec_eval`, tla-rs reports
a violation on 3: two `0^0` (`tla-rs-004`) and one `var0 \in Int` in `Init`, which the bounded
`Int` enumerates (§1.4). On the 1,000
sampled entries where both passed, both revisions pass.

## 2. TLC

| Count | Cause | Document |
|---:|---|---|
| 17,981 | evaluation error while checking liveness, escaped as error 1000 | [`tlc-010`](../../findings/TLC/tlc-010.md) |
| 6,595 | evaluation error in a constant eventuality, escaped as error 1000 | [`tlc-009`](../../findings/TLC/tlc-009.md) |
| 3,229 | a standard-module error that exits 255 | [`tlc-002`](../../findings/TLC/tlc-002.md) |
| 1,073 | "must be of forms" (827) or "cannot handle" (246) | [tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md) |
| 125 | as triaged (119), and `[Nat -> R]` inside a set of sets (6) | [`tlc-003`](../../findings/TLC/tlc-003.md) |
| 35 | as triaged | [`tlc-performance-001`](../../findings/tlc-performance/tlc-performance-001.md) |
| 7 | as triaged | [`tlc-012`](../../findings/TLC/tlc-012.md) |
| 41 | 300 s timeout | not examined |
| 24 | heap exhausted | not examined |

The 6 new `tlc-003` crashes, such as `5942f665`, assign a set whose first element is
`[Nat -> { 1, 2, 3 }]` in `Init`. TLC raises "Attempted to enumerate a set of the form
[D -> R],but the domain D: Nat cannot be enumerated" while it normalizes the set, as for binary
union in `tlc-003`, and reports error 1000 and exit 255; `x = [Nat -> {1}]` alone gives exit 75.
The finding now records this form, and the triager matches it. tla-rs, with the bounded `Nat`,
exhausts its memory on all six (§1.4).

The timeouts and heap exhaustions were not reduced: tla-rs stops on #401 in 49 of the 65, so
they compare nothing; it refuses a `SUBSET` of a large set in 10, 3 are the state spaces of
§1.4, and in 3 tla-rs stops on another known error first. The 7 `02tlc-fail` entries are those where tla-rs crashed, and the triager matched them to
conformance documents of infinite sets and of integers outside TLC's range (§1.4).

## Follow-ups

- **Recursion library.** #401 is still open, and stops 82% of the deviations. Renaming `Any` in
  [`libraries/recursion/RecursionTLC.tla`](../../libraries/recursion/RecursionTLC.tla), or a
  campaign without the recursion library, would let tla-rs check the rest.
- **Preset.** `generic/tla-rs.toml` should pass `--symbolic-integers`, and could use
  `errors = "exact"` now that the submodule exits with TLC's statuses.
- **Campaign naming.** `fuzztla init --generic generic/manyan.toml` is needed for a Manyan
  campaign; this corpus took its name from the intended tool.
- **Upstream reports.** `tla-rs-011` to `tla-rs-013` join `tla-rs-001` to `tla-rs-010`, ready
  to report to fabracht/tla-rs.
- **Triager rules.** The triager still has no rules for the generic checker or for the
  temporal-formula limits.

## Method

- **Triage.** `script/triager.py` classified every crash, failure and aggregator entry. A scan of
  all envelopes gave the outcome pairs and stage times.
- **Rendering.** The 60,880 entries were decoded and rendered in one JVM per shard with FuzzTLA
  `67286969`, as `FuzzInput.tla` and `FuzzInput.cfg`, and for tla-rs without the `EXTENDS` of
  `Apalache` and `Variants`, beside `RecursionTLC.tla`. Two pairs of entries share an 8-digit
  hash prefix; the four were rendered apart and all stop on #401.
- **Reruns.** Each rendered entry was rerun on tla-rs `74717cf` and `ddadc76`
  (`ddadc76ad31db8bb522819be0ab6a232f83c281a`), and the deviations outside #401, #424 and parse
  errors on `cf09881` (`cf09881e79ba2df871f4263b78f3b4c713acb858`), on `0872114`, and on the
  patched builds of `cf09881` of corpus112-tla-rs, all built with cargo 1.99.1 on aarch64 Linux
  (`make tla-rs-build`). The reruns used the corpus's arguments, a 120 s limit, 2 GiB of address
  space per process and at most 3 processes in one systemd scope of 6 GB: the 9 tla-rs crashes of
  §1.4 exhaust any memory they are given, and running them unconfined ends the host's other
  processes. Entries whose cause needed TLC's message were rerun on TLC with the corpus's
  `tla2tools.jar`, `-fp 27` and its seed on OpenJDK 25.0.5.1, two at a time in the same kind of
  scope.
- **Classes.** As in corpus112-tla-rs. The 64 deviations left unattributed by message were
  classified by hand: by the definition where the error arises, by the shape of `Prop`, and by
  reruns with `--symbolic-integers`. The findings were reduced by hand, and every row of their
  tables was run on TLC and on the three tla-rs revisions. The fabracht/tla-rs issues and pull
  requests were searched on 2026-12-18 for each class.
