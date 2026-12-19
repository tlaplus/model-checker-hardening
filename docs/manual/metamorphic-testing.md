# Metamorphic testing

Temporal properties are rewritten and checked by TLC in a mode of their own (section 7,
[ADR 0027](../decisions/0027-temporal-metamorphic-testing.md)).

A metamorphic campaign checks one model checker against itself. Each input pairs a
generated module M1 with a rewrite M2 that is equivalent in TLA<sup>+</sup>, for example
`x` rewritten as `x + y - y`. The checker explores one of the two and checks that its
initial states and transitions satisfy the other. A violation means one of two things:
- the checker evaluates the two sides differently;
- a rewrite rule is unsound.

Unlike a [recursion campaign](recursive-operators.md), no second checker is needed. The
relation can be checked by TLC alone, including on recursive definitions that Apalache
rejects.

## 1. Setting up a corpus

Adopting elite entries of a previous `pbt` or `gbt` run gives the richest inputs.
`init --base-corpus` sets this up in one command:

```sh
./bin/fuzztla init --how=mt --base-corpus corpus71 --corpus corpus-mt
./bin/fuzztla run --corpus corpus-mt
```

`init --how=mt --base-corpus DIR` ([ADR 0025](../decisions/0025-self-contained-corpora.md) §5):
- refuses an `mt` base;
- starts from the base's whole `config.toml`, so `[generator]`, `[graph]`, the
  checkers, timeouts, workers and known-defect databases match;
- copies the base's `tla/` and `tools/`, so adopted parents decode with the same
  libraries and tools;
- sets `technique = "mt"`, `base_corpus`, the shipped rules and, with Apalache among
  the checkers, `metamorphic-defects.toml` and the `weights` that turn off
  `AssignViaCtor` and `ExceptGetLazy`, whose functions over `Int` Apalache rejects.

Review the inherited settings before the first run: a 100,000-entry base gives a
100,000-entry `max_entries`, and its `workers` suit the machine it ran on. Without
`--base-corpus`, `init --how=mt` starts from the defaults and generates its own bases.
The `[metamorphic]` table then reads:

```toml
[metamorphic]
rules = { module = "Rewrites", classpath = ["tla/rewrites"] }  # written by init
weights = { AddSub = 3 }      # overrides the rule's @weight, else 1; 0 disables a rule
base_corpus = "../corpus71"   # written by init --base-corpus
adopt_ratio = 0.5
max_rewrites = 16
max_rewrite_depth = 4
max_rewrite_growth = 2
max_rewrite_temporal_operators = 16
```

- **The technique is fixed.** `init --how=mt` writes `technique = "mt"` under
  `[workflow]`. Every `run` follows it, and `print`, `export-db` and `shrink` read it.
  `init` also sets the shipped rules and, with Apalache among the checkers,
  `metamorphic-defects.toml` and `weights = { AssignViaCtor = 0, ExceptGetLazy = 0 }`.
  When you remove `apalache` from `checkers` later, remove both too; `run` warns about
  each.
- **Adopted parents.** A generation takes `adopt_ratio` of its entries from adopted
  parents: the `04quality-pass` entries of `base_corpus`, each combined with random
  rewrite bytes. `[mutator] feedback_ratio` still sets the share of byte mutants, and
  PBT fills the rest.
- **The base corpus is read-only.** It must be a `pbt` or `gbt` corpus. It is never written
  to, and an entry keeps its parent's bytes, so `base_corpus` is not needed to replay
  it.
- **The base corpus decodes alike.** An adopted payload decodes under the metamorphic
  corpus's settings, and decodes to the parent's module only if they agree. `run`
  therefore refuses a base corpus whose `[generator]` or `[graph]` settings differ, or
  whose custom library or edge guards decode otherwise. It compares the library and
  the guards by the sources and the Apalache JAR each corpus holds, not by their
  paths. `init --base-corpus` copies all of them; keep them as they are.
- **Graph entries are rewritten as modules.** With `kind = "graph"` and a `gbt` base,
  the rewriter rewrites the module a graph entry decodes to, and the relation is the
  `module` relation of section 2. The graph's prediction (`expected:` in
  [Graph-based testing](graph-based-testing.md#2-what-the-checker-sees)) does not
  apply: the relation does not check the target. `pc` is not projected out, so the
  quality gate ranks graph entries by the length of their walks. With `[graph] rules`,
  graph bases decode with the same guards as in the base corpus.
- **Adopted entries record their parent.** `gen.parent` is the parent's digest in the
  base corpus, and `gen.operators` is `["adopt"]`.
- **Keep the checker set.** Once the corpus holds entries, keep `checkers` as it is;
  FuzzTLA does not detect a change.
- **Rule weights.** A rule's weight is the number of selection slots it takes among
  the rules that match a node. The rule module sets a default in the comment before a
  rule, `\* @weight: 8;`, and `weights` overrides it. The shipped `Rewrites.tla`
  weighs padding such as `x + 0` 1, reordering 2, value rebuilding 4, and rules that
  replace an operator 8.
- **The rules travel with the corpus.** `init` copies the rule module into
  `tla/rewrites`, so a rule edit in the repository does not reach the corpus. Edit
  the copy or a weight only before the first run; FuzzTLA does not detect a later
  edit.

## 2. What the checker sees

`fuzztla print --spec` shows the relation module. An orientation bit in the entry
chooses the explored side E and the checked side C:

| Orientation | E (explored) | C (checked) |
| --- | --- | --- |
| even | M1 | M2 |
| odd | M2 | M1 |

Each side's parts are definitions of their own, named by the side X ∈ {E, C}:

| Definition | Meaning |
| --- | --- |
| `InitX` | initial predicate |
| `ActionX` | next-state action without its stuttering disjunct |
| `InvX` | state invariant |
| `PropX` | temporal property |
| `FairnessX` | fairness conditions |
| `exprX` | the expression of an `expr` entry |

The relation module combines them:

| Entry point | `expr` | `module` |
| --- | --- | --- |
| `Init` | `v = exprE` | `InitE` |
| `Next` | `UNCHANGED v` | `ActionE \/ UNCHANGED vars` |
| `Inv` | `v = exprC` | `(step = 0 => InitC) /\ (InvE <=> InvC)` |
| `Step` | none | `[ActionC]_vars`, an action invariant |
| `Prop` | none | `TRUE`; with temporal rules, `PropE` (section 7) |

- **One copy of the variables.** M2 shares M1's variables. Only its operators are
  renamed.
- **The action invariant.** TLC checks it as `PROPERTY StepProperty`, where
  `StepProperty == [][Step]_vars`, and reports "Action property StepProperty is
  violated". Apalache checks it with `--inv=Inv,Step`.
- **Deadlock detection stays off,** as in a conformance corpus.
- **Only the relation is checked.** Whether the base invariant or property holds does
  not matter.
- **The explored module is unchanged.** The relation reaches exactly the states of E,
  so the exploration metrics and the quality gate rank E.

## 3. Verdicts

The aggregator applies the metamorphic oracle:

| Verdicts | Directory |
| --- | --- |
| every checker `pass`, or every checker `fail` | `03aggregator-pass` |
| any `counterexample`, or checkers disagree | `03aggregator-fail` |

A `fail` is not a metamorphic violation. A checker's evaluation error on a partial
term, such as `CHOOSE` without a witness, fails both sides alike. The quality gate,
known-defect signatures and the mutator work as in a conformance corpus.

Apalache evaluates `CHOOSE` non-deterministically, so the two copies of one `CHOOSE`
with several witnesses may differ, and Apalache reports a counterexample without any
rewrite ([conformance note](../../conformance/choose-multiple-witnesses.md)). A corpus
that checks with Apalache should list
[`signatures/metamorphic-defects.toml`](../../signatures/metamorphic-defects.toml) next
to `all-defects.toml`; it quarantines every `CHOOSE`. A TLC-only corpus does not need
it.

## 4. Triage

A counterexample has two possible causes:

- **An unsound rule.** The rule is not an equivalence in TLA<sup>+</sup>, or it breaks
  the rule contract (section 5).
- **A checker defect in evaluating one side.**

To tell them apart:

1. **List the rules and the orientation.** `fuzztla print` replays them. A violation of
   `Inv` at `step = 0` is an initial state of E that `InitC` rejects. A violation of
   `Step` is a transition of E that `ActionC` rejects.
2. **Reduce the stack of rewrites.** `fuzztla shrink --corpus corpus-mt ENTRY.cbor`
   first checks the base related to itself, with no rule applied. If a configured
   checker reports a counterexample to that, it evaluates two copies of one module
   differently, so no rule is at fault; `shrink` says so and writes nothing.
   Otherwise it clears the rewrite markers one at a time and keeps each change after
   which a configured checker still reports a counterexample. It writes the reduced
   input to `ENTRY-shrunk.cbor`, which `fuzztla print --corpus corpus-mt` shows. The
   rules left are the culprits. An entry needs at least one rule, so `shrink` always
   leaves one; the check of the base is what rules out every rule.
3. **Evaluate both sides of that rule on the counterexample's last state or
   transition** under TLC and, where possible, Apalache.
   - If a checker disagrees with the expected value, reduce the input to an MWE and
     file a finding.
   - If the rule is at fault, fix the rule. Rule changes reinterpret stored entries,
     so initialize a new corpus.

Findings cite the FuzzTLA commit, which versions the rules, besides the TLC and
Apalache commits.

## 5. Writing rules

A rule is an operator of the rule module. Its body relates a pattern A to its
replacement B. The shipped `libraries/rewrites/Rewrites.tla` has several rules per
type, and a section of beta and iota redexes, such as `x = LET F(v) == v IN F(x)` and
`x = [field0 |-> x].field0`. This module shows the format:

```tla
------------------------------ MODULE Rewrites ------------------------------
EXTENDS Integers, FiniteSets

PlusZero(x) == x = x + 0
AddSub(x, y) == x = x + (y - y)
DoubleNeg(P) == P = ~~P
UnionSelf(S) == S = S \union S
UnchangedPrime(x) == (UNCHANGED x) = (x' = x)
ForallNotExists(S, P(_)) == (\A e \in S : P(e)) = ~(\E e \in S : ~P(e))
=============================================================================
```

- **Every top-level definition is a rule.** Put helpers in a module that the rule
  module `EXTENDS`. B may apply them, A may not. The relation module does not link
  helpers yet, so the shipped rules define what they need in a `LET` inside B.
- **Rewriting goes from A to B only.** Add a second rule for the other direction.
- **A rule module can also guard graph edges.** `[graph] rules` conjoins whole
  instances `A = B` of its rules to the edges of graph inputs, all parameters drawn
  ([Graph-based testing](graph-based-testing.md#4-tautological-guards)). Only rules
  without an action-level operator, a higher-order parameter or a helper serve as
  guards.
- **Keep temporal rules out.** The loader rejects them here; section 7 proposes a
  module of their own.
- **Annotate when Snowcat asks.** Snowcat cannot tell a tuple from a sequence, or a
  record from a function, by their use alone. Add `\* @type: (<<a, b>>) => Bool;` above
  such a rule.
- **Records and variants use the generator's names.** A pattern names a field or a tag
  literally, so the shipped record and variant rules use `field0` and `Tag0`, the first
  names that the generator draws.
- **Apply higher-order parameters in B.** B may apply `P` to any term, and the
  rewriter beta-reduces the application. To pass `P` to an operator, write
  `LAMBDA x : P(x)`; the loader rejects a bare `P`.
- **Fresh operands under binders.** A fresh parameter that B places under a binder
  of its own, as `y` in `[e \in {k} |-> y]`, is drawn without labels, since a label
  there would have to declare `e`.
- **Bind names, not tuples, in B.** Apalache's `PrettyWriter` prints a tuple binder
  of `\A`, `\E` or `CHOOSE` as one identifier, which SANY rejects. Bind a pair `t` and
  use `t[1]` and `t[2]`.
- **Parenthesize.** A pattern matches what SANY parses. `x + y - y` is
  `x + (y - y)`, because binary `-` binds tighter than `+`, and `UNCHANGED x = e` is a
  precedence error.

Each parameter is one of three kinds:

| Kind | Where it occurs | At rewrite time | Example |
| --- | --- | --- | --- |
| matched | in A | bound to a subterm of the node | `x` in `PlusZero` |
| fresh | only in B | drawn by the generator at its type, in the node's scope | `y` in `AddSub` |
| higher-order | in A, applied to variables that A binds | bound to `LAMBDA e : body` | `P(_)` in `ForallNotExists` |

Snowcat infers each rule's signature, and a rule applies only at a node of a matching
type. `UnionSelf` applies to sets of any element type.

The loader rejects a rule that:
- applies a prime, `UNCHANGED`, `ENABLED` or another action-level operator in B when A
  applies none, or any temporal operator;
- names anything other than its parameters, bound variables, built-in operators and
  helpers.

The matcher skips a rule where it would move a primed equation out of an assignment
position, or reorder primed conjuncts. For example, `DoubleNeg` does not apply to
`x' = 1`: under `~~`, TLC no longer treats the equation as an assignment. It also skips
a rule that would add a branch of `\/` or `IF` assigning other variables than the
branches of A. `OrFalse` does not apply to `x' = 1`: Apalache rejects
`x' = 1 \/ FALSE` with "Missing assignments", because the `FALSE` branch assigns
nothing ([ADR 0017](../decisions/0017-rewrite-rule-library.md) §5.3). It also skips
operators, such as a lambda passed to a fold, and a match that would move a label under
a binder of B or into an `EXCEPT` replacement, where SANY rejects it.

**Validity is the author's job.** Prove each new rule in
`libraries/rewrites/RewritesProofs.tla`, under the hypotheses that its signature gives
(the module header lists them), and run `make proofs`:

```tla
THEOREM AddSubValid == ASSUME NEW x \in Int, NEW y \in Int PROVE AddSub(x, y)
  BY DEF AddSub
```

`mvn verify` fails when a rule has no such theorem, and CI runs `make proofs`. Before
you write the proof, a quick TLC check over small domains can catch a wrong rule early:
`ASSUME \A x, y \in -3..3 : AddSub(x, y)` in a module that `EXTENDS` the rule module.

## 6. Limitations

- **One direction per entry.** An entry checks only that E's initial states and
  transitions satisfy C. A rewrite that only adds initial states or successors is
  detected only by entries that explore M2. In ADR 0016's probe, one direction
  detected 108 of 301 perturbations, and both directions together detected 111.
- **Temporal rewriting is opt-in.** Without `--temporal`, the relation leaves
  the module's property and fairness out. [Temporal mode](#7-temporal-properties)
  rewrites them and checks each side's property in a separate run.
- **TLC-only corpora.** A corpus with `checkers = ["tlc"]` compares no checkers, so
  its entries are not conformance tests.
- **Corpora without TLC.** A corpus may check every relation with one other checker,
  such as `checkers = ["generic"]`, which spends no time on TLC. Its quality gate has
  no TLC metrics to rank on and keeps nothing, so it needs `[mutator] enabled =
  false`, and its parents come from `base_corpus`, whose gate ran with TLC. Raise
  `adopt_ratio` to 1.0 to make every entry a rewrite of such a parent. Such a corpus
  cannot serve as a `base_corpus` itself: its `04quality-pass` is empty.

## 7. Temporal properties

This mode tests TLC and Apalache on rewritten properties and fairness
([ADR 0027](../decisions/0027-temporal-metamorphic-testing.md),
[ADR 0029](../decisions/0029-apalache-temporal-metamorphic-testing.md)). Corpora without
it are unaffected.

**Enabling.** `fuzztla init --how=mt --temporal` adds a second rule module and keeps the
checkers:

```sh
./bin/fuzztla init --how=mt --temporal --base-corpus corpus71 --corpus corpus-mtt
```

With Apalache among the checkers, it writes:

```toml
[metamorphic]
temporal_rules = { module = "TemporalRewrites", classpath = ["tla/rewrites"] }
temporal_weights = { WFDef = 0, SFDef = 0 }   # rules that introduce ENABLED

[workflow.inputs]
known_defects = ["../signatures/all-defects.toml",
                 "../signatures/metamorphic-defects.toml",
                 "../signatures/temporal-apalache-defects.toml"]
```

- **With Apalache,** `temporal-apalache-defects.toml` quarantines every module with
  `ENABLED`, `WF` or `SF`, which Apalache does not support. TLC then checks no fairness
  in this corpus either; for that, run a corpus with `checkers = ["tlc", "tlcn"]`.
- **Without Apalache,** `metamorphic-defects.toml`, which quarantines `CHOOSE` for
  Apalache, is left out, and every temporal rule keeps its weight.
- **Editing `checkers` after `init`** does not update these settings. When you remove
  `apalache`, also remove both Apalache databases from `known_defects`, the
  `WFDef` and `SFDef` entries from `temporal_weights`, and the `AssignViaCtor` and
  `ExceptGetLazy` entries from `weights`. Otherwise every module with
  `CHOOSE`, fairness or `ENABLED` is quarantined although TLC checks it; `run` warns
  about each such setting.
- **The base must generate modules with properties:** a `module` base, or a `graph` base
  with `[graph] properties = true`
  ([Graph-based testing](graph-based-testing.md#1-setting-up-a-corpus)). `init` refuses
  any other base, and warns if the base ignores `temporal`
  ([Temporal properties](temporal-properties.md)). `run` refuses `temporal_rules` with a
  base `init` would refuse.
- **Apalache finds little yet.** Apalache gives wrong verdicts on a conjunction with an
  `<>` operand under a temporal operator
  ([`apalache-temporal-006`](../../findings/apalache-temporal/apalache-temporal-006.md)),
  which `AlwaysOrBreak` and `EventuallyWeaken` create. `all-defects.toml` quarantines
  it, together with TLC's temporal shapes; in ADR 0029's probe, no entry with a
  temporal rewrite was left for the checkers.
- **TLC crashes on some properties.** An evaluation error inside `<>` or `~>` makes TLC
  exit with error 1000, an open TLC defect. `all-defects.toml` quarantines it as
  `tlc-partial-operator-under-eventuality`; with `known-defects.toml`, expect such
  crashes in the property runs ([Known-defect signatures](known-defect-signatures.md)).

**What is rewritten.** Besides the bodies of section 2, the rewriter walks each fairness
condition and then the property, before the other bodies, since a rewrite payload is
short. There it applies the base rules and the temporal rules, such as `[]F` to `[][]F`,
`F ~> G` to `[](F => <>G)`, and `WF_v(A)` to its definition in terms of `ENABLED`.
Rules such as `EventuallyWeaken` (`F` to `F /\ <>F`) copy their operand, and stacked
copies make TLC's tableau construction time out before it explores a state. A rule that
adds operators of temporal level (`[]`, `<>`, `~>`, `WF`, `SF`) therefore applies only
while the body keeps at most `max_rewrite_temporal_operators` of them, 16 by default
([ADR 0030](../decisions/0030-temporal-operator-budget.md)).

**What TLC checks.** An entry whose base has a property is checked in up to three TLC
runs of one relation module. `SpecX == InitX /\ [][NextX]_vars /\ FairnessX` is side
X's specification.

| Run | TLC configuration | Checks |
| --- | --- | --- |
| relation | `SPECIFICATION Spec`, `INVARIANT Inv`, `PROPERTY StepProperty` | the relation of section 2 |
| `Spec \|= Prop` | `SPECIFICATION Spec`, `PROPERTY Prop` | `SpecE ⊨ PropE` |
| `SpecC \|= PropC` | `SPECIFICATION SpecC`, `PROPERTY PropC` | `SpecC ⊨ PropC` |

The two property runs must reach the same verdict: both pass, or both report a
counterexample. Whether the base property holds does not matter. The TLC stage reports
one outcome:
- a counterexample if the relation run reports one; the property runs do not start;
- a counterexample whose diagnostic starts with "property verdicts differ" if both
  property runs decide and disagree, followed by each run's output;
- otherwise the outcome of the relation run if it did not pass, then that of the first
  property run that did not decide, under the heading "in the property run …";
- otherwise pass.

`SpecC |= PropC` starts only once `Spec |= Prop` decided. `fuzztla print` lists the three
configurations under `tlc runs:`, after the applied rules. The exploration metrics and the
quality gate use the relation run.

**What Apalache checks.** Apalache runs the same three checks in its worker, one after
another, and folds them in the same way. It checks each side's property from that side's
`Init` and `Next`, without fairness, one transition past the step bound `n`:

| Run | Apalache options |
| --- | --- |
| relation | `--init=Init --next=Next --inv=Inv,Step --length=n` |
| `Spec \|= Prop` | `--init=Init --next=Next --temporal=Prop --length=n+1` |
| `SpecC \|= PropC` | `--init=InitC --next=NextC --temporal=PropC --length=n+1` |

One input may take three times the stage's `timeout_sec`. `fuzztla print` lists the
options under `apalache runs:`.

**Triage.** For "property verdicts differ", check each property under its own
specification in the checker that reported it, as in section 4. If the checker agrees
with itself after both are simplified, a rule is unsound; otherwise reduce the module to
a finding. `shrink` clears
rewrite markers as for any entry.

**Cost.** An entry with a property costs up to three TLC runs instead of one.

**Writing temporal rules.** Temporal rules live in `TemporalRewrites.tla`, next to
`Rewrites.tla`.
- **Shape.** Write `A <=> B`.
- **Parameter levels.** A parameter in the action position of `[A]_v`, `<<A>>_v`,
  `WF_v(A)`, `SF_v(A)` or `ENABLED A` matches an action. Any other Boolean parameter
  matches only a state predicate or a temporal formula.
- **Raising the level.** A rule may introduce a temporal operator that A lacks, as
  `F <=> (F /\ <>F)` does. Such a rule applies only where the property admits a
  temporal formula.
- **Operators of formulas.** B may pass a formula parameter to a `LET` definition
  that holds its parameter in formula positions only, as
  `LET Op(P) == <>P IN Op(F)` does. In a property or a fairness condition, the
  rewriter leaves the body of a definition with a Boolean parameter as it is, and no
  fresh operand applies a definition whose body is temporal.
- **Proofs.** Prove each rule in `TemporalRewritesProofs.tla` by `PTL`, under
  `ASSUME TEMPORAL F`, `ACTION A` or `STATE v`.

## Background

[ADR 0016](../decisions/0016-metamorphic-testing.md) records the design and the
probes behind it, [ADR 0017](../decisions/0017-rewrite-rule-library.md) the rule
format, [ADR 0027](../decisions/0027-temporal-metamorphic-testing.md) the temporal mode,
and [ADR 0029](../decisions/0029-apalache-temporal-metamorphic-testing.md) its Apalache
runs. [ADR 0035](../decisions/0035-tlc-internal-defect-classes.md) adds rules aimed at
TLC's evaluation of function applications in actions and of temporal operators. The
rule catalog will be specified in a later ADR.
