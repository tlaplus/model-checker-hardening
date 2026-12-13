# corpus107-everystate: a pbt campaign of TLC against everystate v0.4.7

This report records what corpus107-everystate found. It is the fourth campaign of TLC against
[everystate](https://github.com/mattzcarey/everystate), run as the generic checker
([ADR 0033](../decisions/0033-generic-checker.md)) with `errors = "exact"`. It is a `pbt` campaign
of 500,000 `module` entries against TLC `308bdb6` and everystate `v0.4.7`, the revision of
[corpus103-everystate](corpus103-everystate-pbt.md), with a newer TLC and FuzzTLA and other seeds.
Every everystate result in this report was also checked on everystate `v0.4.11` (`7c0442b`), the
head of `main` on 2026-12-13.

"Known" means recorded in [`findings/`](../../findings/) or
[`conformance/`](../../conformance/) at FuzzTLA `683c7b3f`, or in an earlier triage report.

## Summary

- **everystate, new defect.**
  [`everystate-009`](../../findings/everystate/everystate-009.md), 1 entry, still in `v0.4.11`:
  `UNION S` of a set that mixes `Int` or `Nat` with finite sets is built by one tool and deferred
  by the other. `<<1, UNION {Int, {1}}>>[1] = 1` fails in everystate and passes in TLC;
  `<<1, UNION {{Int, {1}}}>>[1] = 1` the other way round.
- **everystate, known.** 1,328 deviations remain on `v0.4.11`:
  [`everystate-005`](../../findings/everystate/everystate-005.md) (1,108),
  [`everystate-007`](../../findings/everystate/everystate-007.md) (178),
  [`everystate-008`](../../findings/everystate/everystate-008.md) (29, 13 of them in a sample of
  entries where both tools found a counterexample), TLC's [`tlc-015`](../../findings/TLC/tlc-015.md)
  (12) and `everystate-009` (1). [`everystate-006`](../../findings/everystate/everystate-006.md) has
  no entry here, and its reproduction still fails on `v0.4.11`.
- **everystate, partly fixed upstream.** `v0.4.11` (`95e5922`, #213) evaluates a property's
  predicates on the initial states and stops at an error there, so `everystate-005` no longer
  reports an invariant violated in a successor in the reduced cases. It still exits 255 where TLC
  exits 75, which accounts for 1,071 of the 1,108 entries.
- **everystate, fixed upstream.** 456 rerun entries differ on `v0.4.7` and not on `v0.4.11`, all
  in the classes of [corpus103-everystate](corpus103-everystate-pbt.md#13-fixed-after-v047):
  constant-level invariants and properties (`3e5ba2b`, #169), comparisons with and filters of
  infinite sets (`2376fbf`, #170), and errors in function values (`0d28521`, #171).
- **TLC.** No new TLC defect. The crashes are the known `tlc-010` (5,472), `tlc-009` (3,589),
  `tlc-002` (1,506), the documented temporal-formula limits (427) and small groups; `tlc-015`
  explains 12 aggregator deviations.

## Setup

| Item | Value |
|---|---|
| Technique, kind | `pbt`, `module`; `ignore = ["unbound", "exotic"]`; `always`, `eventually`, `leads_to` and `enum_set` weighted ×16, `name` ×8; the `recursion` library as custom operators, `link = "diff"` |
| Generator | `max_steps = 5`, `max_variables = 3`, `integer_literals = "boundary"`, `max_collection_size = 8`, seed `7834237745762903827`; generations of 1,000 with `feedback_ratio = 0.5` |
| Checkers | `tlc` (1 worker, 4,096 MB) and `generic` (16 concurrent invocations, 4,096 MB enforced by a cgroup scope); timeouts 300 s for both |
| Known-defect quarantine | `signatures/known-defects.toml`; 46,531 candidates matched, 1,048 kept in `00-known-defects` |
| TLC | `tools/tla2tools.jar`, tlaplus/tlaplus `308bdb6` (`308bdb6df1b3f4e3cea97d274c9624d41c70d884`, tla2tools 2026-12-11), `-fp 64` |
| everystate | `tools/everystate-bebe03c3ca59`, mattzcarey/everystate `bebe03c3ca59a197176f4d373771cf75bcd0307e` (`v0.4.7`, 2026-12-09), an x86-64 build; arguments `-workers 1 -deadlock -config {config} {module}`, `errors = "exact"` |
| Apalache | not run; the corpus holds the Apalache `0.63.0` (`67b8ec69`) JAR only because `init` copies it |
| FuzzTLA | `b8386c43`, which ran the campaign and was used to render the entries; triaged at `683c7b3f` |
| Run | 2026-12-13 10:17 to 19:39 (CET), until `max_entries = 500000`; TLC took 9,013 minutes of worker time, everystate 1,034 |

| Directory | Entries | Classified by the triager | `NEW` after triage |
|---|---:|---:|---:|
| `01parser-fail` | 73 | not read | — |
| `02tlc-crash` | 11,063 | 10,633 | 429, and 1 timeout |
| `02tlc-fail` | 1,128 | 1,123 | 5 |
| `02gen-crash` | 6,254 | 0 | 6,254 |
| `02gen-fail` | 3,328 | 0 | 3,328 |
| `02gen-counterexample` | 2,444 | — | — |
| `02gen-pass` | 171 | — | — |
| `03aggregator-fail` | 41,621 | 41,547 | 74 |

The triager has no rules for the generic checker, so it leaves every everystate crash and
failure `NEW`. Of the aggregator deviations it classifies, 41,280 are the constant-level classes
and the rest carry the label of TLC's error, not of the everystate cause; section 1 attributes them.
The 500,000 entries split by outcome pair; `spec_eval` and `parse` are FuzzTLA's failure codes for
TLC's exit 75 and 150 or 151.

| TLC | everystate | Aggregator | Entries |
|---|---|---|---:|
| fail (`spec_eval`) | fail (`spec_eval`) | pass | 190,880 |
| pass | pass | pass | 124,391 |
| counterexample | counterexample | pass | 118,197 |
| fail (`parse`) | counterexample | fail | 39,623 |
| fail (`parse`) | fail (`spec_eval`) | pass | 12,641 |
| crash | crash | — | 5,120 |
| crash | fail (`spec_eval`) | — | 3,328 |
| crash | counterexample | — | 2,444 |
| fail (`parse`) | pass | fail | 1,672 |
| fail (`spec_eval`) | crash | — | 1,044 |
| fail (`spec_eval`) | counterexample | fail | 232 |
| crash | pass | — | 171 |
| fail (`parse`) | crash | — | 84 |
| parser failure | — | — | 73 |
| fail (`spec_eval`) | pass | fail | 39 |
| pass | fail (`spec_eval`) | fail | 33 |
| counterexample | fail (`spec_eval`) | fail | 22 |
| counterexample | crash | — | 4 |
| pass | crash | — | 2 |

## 1. everystate

2,605 entries were rendered and rerun on TLC, everystate `v0.4.7` and everystate `v0.4.11`: the
341 aggregator deviations outside the constant-level classes, the 1,134 everystate crashes where
TLC did not crash, the 430 TLC crashes and timeouts the triager left `NEW`, 300 sampled
constant-level deviations and 400 sampled entries where both tools found a counterexample. Every
`v0.4.7` rerun gave the corpus's everystate verdict, and every TLC rerun but one gave the corpus's
TLC verdict. Outside the 430 TLC crashes, 1,328 differ on both everystate revisions, 456 differ
on `v0.4.7` only, 387 agree on both, and on 4 everystate runs out of memory (section 1.5).

| Rerun entries | `v0.4.7` | `v0.4.11` | Cause |
|---:|---|---|---|
| 1,108 | differs | differs | [`everystate-005`](../../findings/everystate/everystate-005.md), an error in a property |
| 178 | differs | differs | [`everystate-007`](../../findings/everystate/everystate-007.md), deferred function constructors and variants |
| 29 | differs | differs | [`everystate-008`](../../findings/everystate/everystate-008.md), `<>FALSE` simplified |
| 12 | differs | differs | TLC's [`tlc-015`](../../findings/TLC/tlc-015.md) |
| 1 | differs | differs | [`everystate-009`](../../findings/everystate/everystate-009.md), new |
| 456 | differs | agrees | fixed upstream (section 1.4) |
| 387 | agrees | agrees | sampled counterexamples with equal exit status |
| 4 | out of memory | out of memory | resources (section 1.5) |

### 1.1. New finding

[`everystate-009`](../../findings/everystate/everystate-009.md) explains `4c8713b9`, where TLC
fails and everystate passes. A record in the bound of an `\E` in the next-state action has a field
`UNION {{Int, ...}}` that the action never reads. TLC builds that union, compares `Int` with a
finite set and exits 75 while it computes the successors of the initial state. everystate keeps the
union unevaluated and explores 6 distinct states. Reduced variants show the difference in both
directions, on `v0.4.7` and `v0.4.11`.

### 1.2. everystate-005 on v0.4.11

Each deviation that involves a property was rerun without its `PROPERTY`, and 1,108 then agree.
TLC exits 75 while it computes the initial states, and `v0.4.11` exits 255 on the same error
(1,071, such as `000391b1`). Alternatively, `v0.4.11` reports an invariant violated in an initial
state (8) or in a successor (19, such as `061106df`, not reduced). Ten more have error 2280 from
`ENABLED` in the property, where TLC exits 151. In the reduced cases `v0.4.11` stops at the error
before it explores successors, as TLC does. With a single initial state it exits 255, as TLC
does, but with two or more TLC exits 75 and `v0.4.11` still exits 255. The finding now has a table
of both revisions.

Twelve deviations with error 2280 have no `ENABLED`. They multiply a state variable inside an
operator passed to `ApaFoldSet`, which is TLC's `tlc-015`: SANY takes the product for
constant-level, and TLC evaluates it without a state. With the product made state-level by adding
`(v - v)`, TLC reports a violation on 11 of them, as everystate does; on 5 TLC exits 13 and
everystate 12, which is `everystate-008`.

### 1.3. everystate-007 and everystate-008

`everystate-007` was attributed by where each tool's error lies, inside a `Variant` or a function
constructor, by the rerun without the property, and by hand for errors that everystate prints
without a position. TLC reports the error and everystate does not on 119, and the other way round
on 55; on 4 both fail on different errors or statuses.

`everystate-008` explains 16 deviations and 13 of the 400 sampled counterexamples (3.3%, 1.9% to
5.5% at 95% confidence): TLC exits 13 and everystate 12 on 12, each with `P ~> FALSE`; the
statuses are swapped on 1, a constant formula under `[]~<><>`. corpus107 adds a nested leads-to:
in `((P) ~> FALSE) ~> y` with `y` true, TLC never evaluates `P` and passes, and everystate fails on
an error in `P` (2, such as `d5bb7a18`; 4 more where TLC finds a liveness violation instead).

### 1.4. Fixed after v0.4.7

Each entry was rerun on `3e5ba2b`, `2376fbf`, `e25c2a6` and `fa1dad3`.

| Rerun entries | Cause | `v0.4.7` | `v0.4.11` | Fixed by |
|---:|---|---|---|---|
| 300 | Sampled constant-level invariant or property, TLC 151 | 0, 12 or 13 | 151 | `3e5ba2b` (#169) |
| 81 | Constant `FALSE` invariant, TLC 151 | 255, or out of memory (`0c97a5b1`) | 151 | `3e5ba2b` (#169) |
| 23 | Tautological property, TLC 77 | 255 | 77 | `3e5ba2b` (#169) |
| 44 | Comparison, filter or difference with `Int` or `Nat` | 0, 12, 13 or 255 | 75 | `2376fbf` (#170) |
| 8 | An error in a function value | 255 | 75 | `0d28521` (#171), between `2376fbf` and `e25c2a6` |

### 1.5. Crashes and resources

On the 427 TLC crashes on [temporal formulas it cannot check](../../conformance/tlc-temporal-formula-limits.md)
(364 "must be of forms", 63 "cannot handle"), `v0.4.11` also exits 255 on 383, most with TLC's
message inside "TLC threw an unexpected exception". It checks the other 44 and reports an
evaluation error (30), an invariant or property violation (9) or passes (5).

everystate exceeded its 4,096 MB on 8 entries, 3 of them where TLC crashed too. On 2, such as
`d2907d30`, TLC stops at its limit of 1,000,000 set elements, which everystate documents that it
does not enforce. On `c5811d76` TLC reports an error in the invariant on the initial state after
1 s, while everystate runs out of memory before it computes the initial states; the next-state
action quantifies over a powerset of an interval whose bound is a power of two, which everystate
builds first. everystate's CONFORMANCE.md documents that it may run out of memory where TLC fails
on such a set. `2c3b8301` behaves alike, with an error after 4 s in TLC, and was not reduced. On
`0c97a5b1`, a constant `FALSE` invariant, `v0.4.11` gives TLC's 151.

The aggregator compares nothing where TLC crashed. Of all 11,063 TLC crashes, everystate crashed
on 5,120, failed on 3,328, found a counterexample on 2,444 and passed 171. Beyond the classes
above, these were not examined.

## 2. TLC

| Count | Cause | Document |
|---:|---|---|
| 5,472 | evaluation error while checking liveness, escaped as error 1000 | [`tlc-010`](../../findings/TLC/tlc-010.md) |
| 3,589 | evaluation error in a constant eventuality, escaped as error 1000 | [`tlc-009`](../../findings/TLC/tlc-009.md) |
| 1,506 | a standard-module error that exits 255 | [`tlc-002`](../../findings/TLC/tlc-002.md) |
| 427 | "must be of forms" (364) or "cannot handle" (63) | [tlc-temporal-formula-limits](../../conformance/tlc-temporal-formula-limits.md) |
| 38, 12, 10, 6 | as triaged | [`tlc-performance-001`](../../findings/tlc-performance/tlc-performance-001.md), [`tlc-019`](../../findings/TLC/tlc-019.md), [`tlc-012`](../../findings/TLC/tlc-012.md), [`tlc-003`](../../findings/TLC/tlc-003.md) |
| 12 | error 2280 in a liveness property (aggregator deviations) | [`tlc-015`](../../findings/TLC/tlc-015.md) |

Three TLC crashes are not classified. `a8f0aac7` overflowed the Java stack while TLC checked
temporal properties; on the rerun TLC reports the violation and exits 13, as everystate does.
`6e913521` runs out of Java heap, also with 3 GB, where everystate reports an evaluation error.
`0d44c68a` times out in nested evaluation of the recursion library, also after 120 s on the rerun,
where everystate reports a `CHOOSE` without a witness at once. The 5 `NEW` TLC failures are error
2280 under `ENABLED` (3, section 1.2) and the 1,000,000-element limit (2, section 1.5).

## Follow-ups

- **Upstream reports.** `everystate-009` is new. `everystate-005` needs an update for `v0.4.11`:
  the order is fixed, the exit status for two or more initial states is not.
  `everystate-006` to `everystate-008` still reproduce on `v0.4.11`.
- **Pin.** `v0.4.11` fixes the 456 entries of section 1.4 and part of `everystate-005`. A campaign
  pinned to it would see only the open findings.
- **Triager rules.** The triager still has no rules for the generic checker, for `tlc-015` or for
  the temporal-formula limits.

## Method

- **Triage.** `script/triager.py` at `683c7b3f` classified every crash, failure and aggregator
  entry. A scan of all envelopes gave the outcome pairs and stage times.
- **Rendering.** The 2,605 entries were decoded and rendered in one JVM per shard with FuzzTLA
  `b8386c43`, the commit that ran the campaign, as `FuzzInput.tla` and `FuzzInput.cfg` with
  `Apalache.tla`, `Variants.tla` and `RecursionTLC.tla`.
- **Reruns.** Each rendered entry was rerun on TLC with the corpus's `tla2tools.jar`, `-fp 64`
  and its seed on OpenJDK 25.0.5.1, and on everystate `v0.4.7` (`bebe03c3`) and `v0.4.11`
  (`7c0442bc8422ff7484bd244442d81718d417c407`), built with cargo 1.99.1 on aarch64 Linux
  (`make everystate-build`), with the corpus's command line, a 120 s limit and a 6 GB address-space
  limit. Each persisting deviation with a property was rerun on TLC and `v0.4.11` without it.
- **Classes.** The fixed classes were bisected on `3e5ba2b`, `2376fbf`, `e25c2a6` and `fa1dad3`.
  `everystate-007` was attributed by the place of each tool's error, as in section 1.3. The
  reproductions of `everystate-005` to `everystate-009` were run on TLC and both everystate
  revisions, and `everystate-009` was reduced by hand from `4c8713b9`.
