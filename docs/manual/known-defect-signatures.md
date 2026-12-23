# Known-defect signatures

A known-defect signature describes a shape of generated TLA+ IR that a tool is
already known to reject. Examples are a literal-zero divisor, which Apalache
reports as `Mod by zero`, and the set `STRING`, which Apalache does not support.
When a signature database is configured, the input stage checks every candidate
against it. Matching candidates go to a quarantine directory instead of the
parser, so SANY, TLC and Apalache spend no time rediscovering filed defects.
A corpus created by `fuzztla init` consults the [shipped database](#7-shipped-database).
Without a database, every candidate is admitted as before.

## 1. Enabling signatures

Two keys in the corpus's `config.toml` control the feature:

```toml
[workflow.inputs]
# Known-defect signature databases, relative to this config file.
known_defects = ["../signatures/known-defects.toml"]
# Quarantined entries kept per signature in 00-known-defects.
known_defect_samples = 100
```

- `known_defects` lists database files. Relative paths resolve against the
  directory that contains `config.toml`. Several databases are concatenated in
  the listed order. The empty list turns the feature off.

  `fuzztla init` lists the repository's `signatures/known-defects.toml`. For a
  corpus inside the repository the path is relative; the example above is what
  it writes for a corpus in the repository root. For a corpus elsewhere the
  path is absolute. If `init` cannot find the database, it writes the empty
  list and says so on standard error.
- `known_defect_samples` caps how many matching candidates are stored per
  signature. Further matches are counted but not stored.

Both keys are required, like every other configuration key. A corpus created
before the feature existed needs them added to its `config.toml`.

`fuzztla run` reads the databases once, at startup. An invalid database stops
the run before the corpus is locked. Changing a database between runs affects
only later admissions; stored entries are not re-checked.

## 2. Database file

A database is a TOML file with one `[[signature]]` table per signature:

```toml
[[signature]]
id = "modulo-by-literal-zero"
references = ["../conformance/modulo-by-zero-apalache-fails.md"]
description = "Apalache preprocessing reports Mod by zero for any literal-zero modulus."
status = "open"
match = ['(MOD _ 0)']

[[signature]]
id = "zero-power-zero"
references = ["../conformance/zero-power-zero-apalache-fails.md"]
description = "Apalache preprocessing reports 0 ^ 0 as undefined."
status = "open"
match = ['(POW 0 0)']
```

| Key | Meaning |
| --- | --- |
| `id` | Lowercase letters, digits and hyphens. Unique across all configured databases. Recorded in quarantined entries and in statistics, so keep it stable. |
| `references` | Non-empty list of the finding or conformance documents that record the defect, relative to the database file. |
| `description` | One sentence: what the tool does with inputs of this shape. |
| `status` | `open` or `closed`. Only an open signature quarantines; see [what happens on a match](#5-what-happens-on-a-match). |
| `match` | Non-empty list of patterns. The signature matches when any of them matches. |

All five keys are required, and unknown keys are errors. Write patterns as TOML
literal strings (single quotes), so that `"` and `\` inside them need no
escaping.

## 3. Pattern language

### 3.1. Vocabulary

Patterns use the names of Apalache's typed IR, exactly as `fuzztla print
--apalache-ir` prints them. That output is the reference for writing a pattern.
This IR node:

```json
{"type": "Int", "kind": "OperEx", "oper": "MOD", "args": [
  {"type": "Int", "kind": "NameEx", "name": "step"},
  {"type": "Int", "kind": "ValEx", "value": {"kind": "TlaInt", "value": 0}}]}
```

is matched by `(MOD step 0)`, and by the more general `(MOD _ 0)`.

Operator names are case-sensitive. Standard-module operators carry their module
prefix, as in `Sequences!Seq`, `Sequences!Head`, `FiniteSets!Cardinality` and
`Apalache!ApaFoldSet`. Other operators are named by their IR name, not by their
TLA+ notation. Examples: `SET_ENUM` for `{a, b}`, `TUPLE` for `<<a, b>>`, which
includes the empty sequence `<<>>`, `FUN_APP` for `f[x]`, `SET_FILTER` for
`{x \in S : p}`, `CHOOSE3` for bounded `CHOOSE`. An application of a
user-defined operator is `OPER_APP`, with the operator's name as its first
argument.

### 3.2. Syntax

| Pattern | Matches | Example |
| --- | --- | --- |
| `_` | Any expression. | `(MOD _ 0)` |
| `?x` | Any expression. All occurrences of the same metavariable in one alternative must match equal expressions. | `(EQ ?x ?x)` |
| integer | An integer literal with this value. | `0`, `-3` |
| `"text"` | A string literal with this value. | `(EQ _ "a")` |
| `TRUE`, `FALSE` | A Boolean literal. | `(AND FALSE ...)` |
| `STRING`, `Int`, `Nat`, `BOOLEAN` | The predefined set; the IR prints `TlaStrSet`, `TlaIntSet`, `TlaNatSet`, `TlaBoolSet`. | `STRING` |
| identifier | A name with exactly this spelling. | `(MOD step 0)` |
| `(OPER p1 … pn)` | An application of `OPER` to exactly `n` arguments that match `p1 … pn` in order. | `(Sequences!Seq _)` |
| `(OPER p1 … pk ...)` | An application of `OPER` to at least `k` arguments, the first `k` matching `p1 … pk`. | `(SET_ENUM 0 ...)` |
| `(: p "T")` | An expression that matches `p` and whose type matches `T`. | `(: _ "Set(Str)")` |
| `(.. p)` | An expression that matches `p`, or that has a subexpression matching `p` at any depth. | `(EQUIV (.. (GLOBALLY _)) _)` |
| `(& p1 … pn)` | An expression that matches every `p1 … pn`. | `(& (CASE ...) (.. (GLOBALLY _)))` |
| `(~ p)` | An expression that does not match `p`. | `(STUTTER (~ (OPER_APP Next)) _)` |
| `(>= n)`, `(<= n)` | An integer literal whose value is at least, or at most, the integer `n`. | `(INT_RANGE _ (>= 1000000))` |

An identifier consists of letters, digits, `_`, `!` and `$`, and does not
start with a digit. In head position it names an operator, which must exist;
anywhere else it names a variable, parameter or definition. The words `_`,
`TRUE`, `FALSE`, `STRING`, `Int`, `Nat` and `BOOLEAN` are reserved, and `..`,
`&`, `~`, `>=` and `<=` are reserved as heads.

`(.. p)` searches operator arguments and the declarations and body of a `LET`,
skipping labels. It does not follow a name to the definition it refers to: a
temporal operator inside a referenced definition is matched where that
definition is walked, not through the reference. Combine `&` with `..` to
constrain an operator whose relevant argument position varies, such as a `CASE`
arm.

### 3.3. Types

The type in `(: p "T")` uses Apalache's type syntax, the same syntax as the
`type` fields printed by `print --apalache-ir`. Examples: `Int`, `Str`,
`Set(Seq(Int))`, `(Int -> Bool)`, `<<Int, Str>>`, `{ f: Int }`,
`Tag(Int) | Other(Str)`.

Lowercase type variables such as `a` and `b` act as wildcards:
- `"Set(a)"` matches any set type.
- `"(a -> a)"` matches functions whose domain and range have equal element
  types.
- A variable binds consistently within one alternative.
- A row ending in a type variable, as in `{ f: Int, a }` or `Tag(Int) | a`,
  matches records or variants that have the listed fields and any others.

Example: `(FiniteSets!Cardinality (: _ "Set(Seq(a))"))` matches the
cardinality of any set of sequences.

### 3.4. Matching rules

- **Evaluated code.** A pattern is tried at every subexpression of the code the
  tools evaluate:
  - `Init`, `Next`, `Inv`, `Spec`, `Prop` and `Liveness`;
  - every top-level definition they reference, such as generated operators and
    linked custom-library definitions;
  - every `LET` definition and lambda inside that code, referenced or not.

  A top-level definition that nothing references is skipped. A pattern is never
  anchored to the root.
- **Scaffolding.** Every input has the same `Spec == Init /\ [][Next]_vars /\
  Fairness` and `Liveness == Fairness => Prop`, and every `module` input of a
  [metamorphic](metamorphic-testing.md) corpus has
  `StepProperty == [][Step]_vars`; with temporal rules, also
  `SpecC == InitC /\ [][NextC]_vars /\ FairnessC`. A pattern that matches them, such as
  `(GLOBALLY (STUTTER ...))`, matches every input; exclude them with `(~ p)`.
  `KnownDefectScaffoldingTest` fails on such a signature.
- **Alternatives.** The alternatives in `match` are independent. Bindings do
  not carry from one alternative to another.
- **Metavariables.** Two occurrences of `?x` must match structurally equal
  expressions. Type annotations are not compared; use a type constraint for that.
  Inside `(.. p)`, the first subexpression in pre-order that matches `p`
  determines the bindings; the parts of `(& p1 … pn)` bind from left to right.
  `(~ p)` reads the bindings made to its left but binds nothing.
- **Arity.** An application matches only its exact argument count unless the
  pattern ends in `...`.
- **Labels.** Labels are skipped, just as `print --apalache-ir` omits them. A
  pattern cannot target a label.
- **Determinism.** Whether an entry matches depends only on its bytes, the
  corpus configuration and the database.

## 4. Writing a signature

1. **Start from a known defect.** Use a row of a triage report produced by
   [`script/triager.py`](../../script/triager.py), a document in `findings/`, or
   one in `conformance/`. Note the diagnostic the tool reports.
2. **Look at the IR.** Print a representative entry and find the construct the
   diagnostic names:

   ```sh
   bin/fuzztla print --corpus corpus12 --apalache-ir corpus12/03aggregator-fail/<sha256>.cbor
   ```

3. **Write the narrowest pattern** that captures a shape the tool rejects
   wherever it occurs. Keep the operands the defect depends on, and use `_` only
   for the rest. For example, write `(MOD _ 0)`, not `(MOD _ _)`.
4. **Check it** on entries that show the diagnostic, which must match, and on
   entries that do not, which should not:

   ```sh
   bin/fuzztla print --corpus corpus12 --known-defects signatures/known-defects.toml <entry>
   ```

   The report lists each matching signature, its references, and the
   subexpression it matched, rendered as TLA+.
5. **Document it.** Point `references` at the finding or conformance document,
   write a one-sentence `description`, and set `status = "open"`.

Measure a signature before relying on it. It quarantines every input whose
evaluated code contains its shape. But whether a tool actually reaches the shape
can depend on the tool's evaluation order, so some quarantined inputs would have
passed. On a corpus sample, check two things:
- most entries it matches carry the referenced diagnostic;
- it catches most entries that carry that diagnostic.

A shape that rarely fails is not a signature. An example is `Head` of a sequence
that is empty only at run time.

When the referenced defects are fixed, set the signature's `status` to `closed`.
A signature is closed exactly when every document it references is a finding
whose front matter says `state: closed`. A conformance document records a
lasting difference between the tools, so a signature that references one stays
open. The tests of the shipped databases check this rule.

## 5. What happens on a match

Each check runs after a candidate has passed the richness threshold and the
request-frame limit. Only open signatures take part. A candidate that matches
only closed signatures is admitted, so the tools check the shapes of fixed
defects again and a regression shows up as an ordinary failure.
`print --known-defects` reports open and closed matches alike, with their status.

A candidate that matches an open signature is not admitted to `00-inputs`:

- **Primary signature.** The first matching open signature, in database order,
  is the candidate's primary signature.
- **Storage.** While fewer than `known_defect_samples` entries of that primary
  signature are stored, the candidate is written to
  `00-known-defects/<sha256>.cbor`. Otherwise it is only counted.
- **Recorded signatures.** A quarantined entry records every matching open
  signature, primary first:

  ```cbor
  {
      "kind": "module",
      "input": h'0123af',
      "gen": {
        "cohort": 3,
        "richness": 4.0,
        "knownDefects": ["modulo-by-literal-zero", "string-set"]
      }
  }
  ```

- **No stage processing.** No stage processes `00-known-defects`, and its
  entries do not count towards `max_entries`. Generating a quarantined input
  again counts as a duplicate.
- **Inspection.** Inspect a quarantined entry like any other:
  `fuzztla print --corpus DIR --spec 00-known-defects/<sha256>.cbor`.
- **Cleanup.** You may delete the directory between runs. The per-signature
  caps then start again from zero.
- **Counts.** The run table reports the total number of known-defect
  rejections. `.workflow-stats.cbor` accumulates the counts across runs, keyed
  by primary signature:

  ```cbor
  "generator": {
    "attempts": 1500,
    "knownDefects": {"modulo-by-literal-zero": 120, "string-set": 45},
    ...
  }
  ```

## 6. Troubleshooting

- **The run stops with a database error.** The message names the file, the
  signature id, and the column within the pattern. Typical causes:
  - an unknown operator name (check the spelling against `print --apalache-ir`);
  - a type string Apalache cannot parse;
  - an id used twice across databases;
  - an empty `match` list;
  - an unknown key.
- **A signature never matches.** Common causes:
  - the argument count differs, which a trailing `...` fixes;
  - the pattern follows TLA+ notation rather than the printed IR, for example a
    lambda appears as a `LET` definition;
  - the pattern wraps a label, and labels are skipped.

  Use `print --known-defects` on an entry that should match.
- **"could not generate corpus entry … within 10000 attempts".** A signature is
  too broad and rejects nearly every candidate. The message reports how many of
  the target's attempts were known-defect rejections.

## 7. Shipped database

`signatures/known-defects.toml` holds signatures for the Apalache limitations
that dominated corpus12's checking time. They were measured on the 98,676
corpus12 entries that have an Apalache result:
- **Recall** is the share of entries failing with the referenced diagnostic
  that the signature matches.
- **Precision** is the share of its matches that Apalache failed on.

Together, the signatures match 41.5% of the entries, which took 67.9% of
corpus12's Apalache time.

| Id | Match | Defect | Recall | Precision |
| --- | --- | --- | ---: | ---: |
| `modulo-by-literal-zero` | `(MOD _ 0)` | [Apalache reaches modulo by zero](../../conformance/modulo-by-zero-apalache-fails.md) | 91.2% | 79.5% |
| `division-by-literal-zero` | `(DIV _ 0)` | [Apalache reaches division by zero](../../conformance/division-by-zero-apalache-fails.md) | 90.8% | 79.4% |
| `sequence-set` | `(Sequences!Seq _)` | [Apalache does not support `Seq(S)`](../../conformance/sequence-set-unsupported.md) | 100% | 82.5% |
| `string-set` | `STRING` | [Apalache does not support `STRING`](../../conformance/string-set-unsupported.md) | 100% | 82.0% |
| `zero-power-zero` | `(POW 0 0)` | [Apalache reaches `0 ^ 0`](../../conformance/zero-power-zero-apalache-fails.md) | 79.9% | 78.9% |
| `integer-literal-outside-tlc-range` | `2147483648`, `-2147483649`, `9223372036854775807` | [TLC rejects integers outside 32 bits](../../conformance/integer-outside-tlc-range.md) | not measured | not measured |

`integer-literal-outside-tlc-range` matches the out-of-range values of the
boundary literal table ([integer literals](integer-literals.md)). It was added
without a precision measurement: a quarantined entry is not checked, and TLC
rejects such a literal whenever it evaluates it. It matched 27 of 1,165
candidates in the ADR 0012 boundary corpus.

The database also holds signatures for temporal formulas that TLC cannot check
([TLC temporal formula limits](../../conformance/tlc-temporal-formula-limits.md)).
Here `T` stands for any temporal operator: `GLOBALLY`, `EVENTUALLY`, `LEADS_TO`,
`WEAK_FAIRNESS`, `STRONG_FAIRNESS`, and the exotic `GUARANTEES`, `TEMPORAL_EXISTS`
and `TEMPORAL_FORALL`; each such signature lists one alternative per operator.
They were measured on a 1600-module smoke corpus generated with every category
but `exotic` enabled. Recall is the share of TLC crashes with the diagnostic
that the temporal signatures together match; precision is the share of a
signature's matches on which TLC crashed with it.

| Id | Match | TLC diagnostic | Recall | Precision |
| --- | --- | --- | ---: | ---: |
| `tlc-temporal-equivalence` | `(& (EQUIV ...) (.. (T ...)))` | cannot handle | 13 of 13, together | 6 of 6 |
| `tlc-temporal-case` | `(& (CASE ...) (.. (T ...)))`, and `CASE_OTHER` | cannot handle | | 1 of 1 |
| `tlc-temporal-unbounded-quantifier` | `(& (FORALL2 ...) (.. (T ...)))`, and `EXISTS2` | cannot handle | | 7 of 7 |
| `tlc-eventually-action` | `(EVENTUALLY (NO_STUTTER ...))` | must be of forms | 16 of 16, together | 16 of 17 |
| `tlc-always-action-under-temporal` | `[][A]_v` under `EVENTUALLY`, `LEADS_TO` or `GLOBALLY` | must be of forms | | 2 of 2 |
| `tlc-always-action-under-connective` | `[][A]_v` under `NOT`, `IMPLIES` or `OR` | must be of forms | 3 of 3 in corpus20, together | 3 of 4 |
| `tlc-fairness-under-eventuality` | `WEAK_FAIRNESS` or `STRONG_FAIRNESS` under `EVENTUALLY` or `LEADS_TO` | must be of forms | 3 of 3 in corpus20, together | 3 of 4 |

`tlc-eventually-action` also matches `[]<><<A>>_v`, which TLC checks; its
seventeenth match failed an evaluation before TLC reached the property.
`tlc-always-action-under-connective` also matches `<>[][A]_v` under a connective,
which TLC checks. The last two signatures were measured on corpus20, where the
earlier ones already quarantined their shapes, and on the smoke corpus; their
fourth matches failed an evaluation before TLC reached the property.

### 7.1. Recall-first database

`signatures/all-defects.toml` is for building a corpus fast. It quarantines every
candidate whose code matches a defect recorded in `findings/` or `conformance/`,
so that checking time goes only to candidates that can show new behavior.

It is a superset of `known-defects.toml`. Its first 13 signatures are the shipped
ones, in the same order, with the same ids, descriptions and patterns, so
primary signatures do not change. Three of its signatures are closed, because
their findings are fixed: `tlc-double-negation-under-temporal`
([`tlc-014`](../../findings/TLC/tlc-014.md)), `community-is-injective`
([`tlc-016`](../../findings/TLC/tlc-016.md)) and `community-anti-function`
([`tlc-017`](../../findings/TLC/tlc-017.md)).
`tlc-partial-operator-under-eventuality` stays open: `tlc-008` is fixed, but
`tlc-009`, `tlc-010` and `tlc-025` are not. Use it *instead of* `known-defects.toml`;
listing both defines every shipped id twice, which is an error:

```toml
[workflow.inputs]
known_defects = ["../signatures/all-defects.toml"]
```

The added signatures follow one rule:
- **Uncommon operators.** When a defect depends on run-time values and the
  operator is uncommon in generated code, the signature matches every use of
  the operator. Examples are `Int`, `Nat`, `SUBSET`, `^`, `\div`,
  `ENABLED`, `WF` and `SF`.
- **Frequent operators.** When the operator is frequent, the signature matches
  only the literal shapes that fail whenever they are evaluated. Examples are
  `f[x]`, `CHOOSE`, `CASE`, `Head`, `Tail`, `SubSeq` and `%`.
- **Function sets.** `[S -> T]` stays admitted except in its failing special
  cases. A function set here is `[S -> T]` itself, or one `IF` branch, `\union`,
  `\intersect` or `\` operand of it. The special cases are:
  - `function-set-equality`: a function set compared with `=` or `#`;
  - `function-set-expansion`: a function set that is folded, mapped, filtered,
    counted, unioned by `UNION`, or the set of an applied `CHOOSE`.

The remaining signatures match fixed shapes:
- the TLC findings about temporal formulas;
- the SANY `%` level-error crash;
- the Apalache temporal and assignment findings;
- the open `PrettyWriter` findings.
- the Community Modules operators whose defects depend on argument values:
  `IsInjective`, `AntiFunction`, `IndexFirstSubSeq`, `LongestCommonPrefix`,
  `ExistsSurjection`, `SumBag` and `ProductBag`. A generated module applies a library operator
  through an alias named `Custom<hex(module)>N<hex(operator)>`, so a pattern
  names that alias as the first argument of `OPER_APP`, as in
  `(OPER_APP Custom42616773457874N53756d426167 _)` for `SumBag`.
- `variant-filter`: every `VariantFilter`, whose Apalache encoding fails on
  run-time payload values
  ([`apalache-bmc-022`](../../findings/apalache-bmc/apalache-bmc-022.md)).
- `integer-range`: an interval in a position where Apalache expands it -- an
  equality or comparison operand that is not itself a membership, a binary
  set operator, a set enumeration, a unary `UNION`, a set map, a function set
  or constructor, a record set or a product, a filter domain, a bounded
  `CHOOSE` bound, a set fold's set, or a quantifier bound or membership set
  that wraps the interval in `IF`, `CASE`, `LET` or another operator -- plus
  an interval whose bounds hold an integer literal of magnitude at least
  1,000,000, which TLC materializes past its enumeration limit
  ([`tlc-005`](../../findings/TLC/tlc-005.md),
  [`tlc-006`](../../findings/TLC/tlc-006.md)). A syntactic interval as a
  quantifier bound or membership set stays symbolic in Apalache and is
  admitted, although Apalache expands it under a quantifier it does not
  skolemize. The
  signature matched every `(INT_RANGE _ _)` until
  [`apalache-bmc-023`](../../findings/apalache-bmc/apalache-bmc-023.md) showed
  that the blanket match quarantined exactly the positions where a
  state-dependent range prunes executions silently; the finding's position
  table records which rows are admitted.
- `set-map-duplicate-product`: a set map with at least two bound variables in a
  fold combinator, or in the first or second bound set of another such map.
  Apalache counts a mapped set by its tuples rather than its distinct values,
  so these shapes can exceed its product guard of 1,000,000
  ([set-map-product-guard](../../conformance/set-map-product-guard.md)).
- `recursion-insertion-sort`: every application of the recursion library's
  `SeqInsertionSort` or `SetToSortedSeq`, whose Apalache definitions nest
  `ApaFoldSeqLeft` and can exhaust the heap from about nine elements
  ([`apalache-performance-002`](../../findings/apalache-performance/apalache-performance-002.md)).
- `apalache-always-action-bound`: every `[][A]_v` other than `Spec`'s
  `[][Next]_vars`, a metamorphic relation's `[][Step]_vars`, and a temporal
  relation's `[][NextC]_vars` in `SpecC`. The workflow checks `Prop` under `Fairness => Prop`, where
  Apalache needs one more step than the lasso to report a violation of `[][A]_v`
  ([`apalache-temporal-005`](../../findings/apalache-temporal/apalache-temporal-005.md)).
- `apalache-eventually-in-conjunction`: a conjunction with an `<>` operand under
  `[]`, `<>` or `~>`. Apalache reports counterexamples to valid properties of this
  shape, and misses violations at the lasso length
  ([`apalache-temporal-006`](../../findings/apalache-temporal/apalache-temporal-006.md)).
- `fold-concatenation`: every application of the recursion library's
  `SeqReverse` or `SeqFlatten`, and every `ApaFoldSet` or `ApaFoldSeqLeft` whose
  combinator contains `\o`. Apalache can exhaust a 1 GB heap on such a fold over
  a few hundred elements
  ([`apalache-performance-003`](../../findings/apalache-performance/apalache-performance-003.md)).
  On the 787 corpus53 entries with an Apalache result, it matches all 58 heap
  exhaustions, 178 of the 223 timeouts, and 228 of the 443 entries that
  Apalache completed.

The database header and `AllDefectsTest` list the documents that no pattern can
express:
- A constant `FALSE` invariant or property: a pattern cannot be anchored to a
  definition.
- Labels in `EXCEPT` (`sany-002`): labels are skipped.
- The order sensitivity of a fold combinator, and TLC heap exhaustion in an
  applied `CHOOSE`: these depend on operand values.
- Fixed findings.

The test fails when a new finding or conformance document is neither
referenced by a signature nor listed as uncovered.

Measurements, taken on 2026-09-18. Apalache 0.62.3 later fixed the defects behind
`function-set-empty-component`, `apalache-fold-singleton-membership`,
`printer-fold-in-left-operand` and `printer-set-map-connective-body`, and those
signatures were removed, so the
database now matches fewer entries than measured here:
- **corpus29 sample.** The database matched 73.3% of a sample of 600 corpus29
  entries. corpus29 was generated with `known-defects.toml`, so every entry in
  the sample had already passed the shipped signatures. The top matches by
  share:
  - `choose-literal-without-witness`, 57%: the generator often writes
    `CHOOSE x \in S : FALSE`;
  - `printer-fold-in-left-operand`, 48%;
  - `enabled`, 37%;
  - `power`, 33%;
  - `division`, 32%.
- **Function sets.** Of the 34 sampled entries that contain `[S -> T]`, 10 match a
  function-set signature. Every one of the 34 also matches another signature,
  so the total stays at 73.3%.
- **Fresh corpus with all categories enabled.** 313 of 373 candidates above the
  richness threshold were quarantined, and generation completed.
- **Remaining disagreements.** The admitted entries still produced 29
  aggregator disagreements:
  - 16 constant `FALSE` invariants or properties;
  - 13 function applications, `CASE`s and `CHOOSE`s that failed on run-time
    values.

### 7.2. Metamorphic database

`signatures/metamorphic-defects.toml` is for a
[metamorphic](metamorphic-testing.md) corpus that checks with Apalache. List it
next to `all-defects.toml`:

```toml
known_defects = ["../signatures/all-defects.toml", "../signatures/metamorphic-defects.toml"]
```

A relation module holds two copies of the base, so a construct that Apalache
evaluates non-deterministically can take different values in the two copies. Its
one signature, `metamorphic-choose`, matches every bounded and unbounded `CHOOSE`
([`choose-multiple-witnesses`](../../conformance/choose-multiple-witnesses.md)). In a
conformance corpus it would quarantine valid inputs, so `all-defects.toml` does not
contain it. `MetamorphicDefectsTest` checks that both databases load together.

### 7.3. Manyan database

`signatures/manyan-defects.toml` is for a corpus that runs
[Manyan](generic-checker.md) as its generic checker. List it next to
`all-defects.toml`:

```toml
known_defects = ["../signatures/all-defects.toml", "../signatures/manyan-defects.toml"]
```

Its signature matches inputs that SANY and TLC accept and Manyan rejects. A corpus
without Manyan must keep them, so `all-defects.toml` does not contain it.

| Id | Match | Defect | Recall | Precision |
| --- | --- | --- | ---: | ---: |
| `manyan-literal-subscript` | `[A]_e`, `<<A>>_e`, `WF_e(A)` or `SF_e(A)` with `e` one of `FALSE`, `TRUE`, `STRING`, `BOOLEAN` | [`manyan-001`](../../findings/manyan/manyan-001.md) | 62 of 64 | 62 of 62 |

It was measured on 430 corpus87 pbt entries with Manyan `v0.17.0`. The two entries it
misses have the subscript in a definition that nothing references. The signature skips
such definitions, but Manyan's parser rejects them. Manyan also rejects a label in a
later bound's set ([`manyan-002`](../../findings/manyan/manyan-002.md), 18 of the 430
entries), which no signature can express, because labels are skipped.
`ManyanDefectsTest` checks the database.

[`manyan-003`](../../findings/manyan/manyan-003.md) to
[`manyan-009`](../../findings/manyan/manyan-009.md) and
[`manyan-012`](../../findings/manyan/manyan-012.md) have no signature either. Whether
Manyan fails depends on run-time values, so the closest shapes match mostly inputs that
Manyan checks correctly. For example, a `~>` whose left side is constant matched 932 of
10,000 pbt entries, and only 65 of them had the tautology error of `manyan-003`.
[`script/triager.py`](../../script/triager.py) classifies the crashes of `manyan-005` to
`manyan-008` instead.

[`manyan-010`](../../findings/manyan/manyan-010.md), a `LET` with a temporal body under a
temporal operator, and [`manyan-011`](../../findings/manyan/manyan-011.md), an operator
argument applied to a primed expression, are shapes, but no signature has been measured
for them. [`manyan-013`](../../findings/manyan/manyan-013.md) and
[`manyan-014`](../../findings/manyan/manyan-014.md) are performance defects.

Manyan `v0.18.0` fixes `manyan-001` to `manyan-014`, so `manyan-literal-subscript` is
closed: it no longer quarantines, and its inputs are checked again for regressions.

[`manyan-015`](../../findings/manyan/manyan-015.md) to
[`manyan-019`](../../findings/manyan/manyan-019.md), found with Manyan `v0.19.1`, have no
signature. `manyan-015`, a constant operator applied to a state-level operator argument on the
left of `~>`, and `manyan-018`, a primed tuple or record selection of a function, are shapes
that no signature has been measured for yet. `manyan-016`, `manyan-017` and `manyan-019`
depend on run-time values: an evaluation error in a property or in a function value of the
next state.
Manyan `v0.20.3` fixes all five.

[`manyan-020`](../../findings/manyan/manyan-020.md) and
[`manyan-021`](../../findings/manyan/manyan-021.md), found with Manyan `v0.19.1` in
corpus95-manyan, have no signature either. The function set of `manyan-020` has an infinite
domain and a range that is empty only at run time, such as `S \ S`; a signature for
`[STRING -> T]` would also match the inputs that TLC rejects. `manyan-021` depends on the
run-time value of a subscript of `[A]_v` under `<>[]`.
Manyan `v0.21.0` fixes both.

[`manyan-022`](../../findings/manyan/manyan-022.md) and
[`manyan-023`](../../findings/manyan/manyan-023.md), found with Manyan `v0.27.0` in
corpus114-manyan and still in `5d72daf`, have no signature. `manyan-022` needs a function
constructor, such as a variant, whose body fails at run time in the domain of an applied `LET`
function definition, as `tlx-014`; `manyan-023` needs an evaluation error in a later disjunct of
a guard of `Next` that a following guard disables at run time, as `ttla-004`. Both depend on
run-time values. Manyan `v0.30.1` fixes both.
[`manyan-024`](../../findings/manyan/manyan-024.md) to
[`manyan-026`](../../findings/manyan/manyan-026.md), found in the same campaign, were fixed
before they were recorded, in Manyan `v0.29.3`, `v0.29.2` and `v0.29.0`, and have no signature
either: a product with an applied function constructor of a variable, a labelled constant
`FALSE` property part (labels are skipped), and a primed function constructor under `ENABLED`
whose variable no conjunct binds.
[`manyan-027`](../../findings/manyan/manyan-027.md) to
[`manyan-029`](../../findings/manyan/manyan-029.md), the shapes of `tla-rs-009`, `ttla-014` and
[`ttla-017`](../../findings/ttla/ttla-017.md), still in `5d72daf`, have none: a bound that is
empty at run time before a bound that fails, an evaluation error in a successor of a state that
violates `[][]P`, and `SUBSET` of more than 24 elements in an `\E` bound of `Next`, all at run
time. Manyan `v0.30.1` fixes `manyan-028` and `manyan-029`, and keeps `manyan-027` by design.
[`manyan-030`](../../findings/manyan/manyan-030.md) to
[`manyan-032`](../../findings/manyan/manyan-032.md), found in the finished campaign and still in
`29cd986` (after `v0.30.1`), have none either: a property that an initial state violates through
TLC's tableau and that fails in a later state, a function set with a one-element range over a
domain TLC cannot enumerate as a state value, and an evaluation error in a property subformula
that Manyan evaluates without a state. Each depends on run-time values.
[`manyan-033`](../../findings/manyan/manyan-033.md), found in corpus115-manyan and still in
`7f00845` (0.32.3), a function applied to `Nat` or `Int` as its argument, is a reference of the
`infinite-integer-set` signature, and [`manyan-035`](../../findings/manyan/manyan-035.md), a
stack overflow when an action conjunct fails after an `\A` over a large set, which generated
code reaches through `SUBSET`, one of the `powerset` signature.
[`manyan-034`](../../findings/manyan/manyan-034.md), found in the same campaign and fixed in
`v0.31.0` with `manyan-032`, has none: an evaluation error at run time in an `\E` bound of `Next`.
Neither has [`manyan-036`](../../findings/manyan/manyan-036.md), Manyan's memory blowup on a
strong-fairness subscript that applies an instantiated recursive operator twice: it needs the
configured `PROPERTY`, and a pattern on `SF` with library calls in its subscript would quarantine
most fairness conditions of a corpus with a library.
[`manyan-037`](../../findings/manyan/manyan-037.md) to
[`manyan-041`](../../findings/manyan/manyan-041.md), found in corpus116-irontla, which ran Manyan
`v0.30.1`, have none. `manyan-037`, `manyan-040` and `manyan-041` are exit statuses of evaluation
errors at run time, `manyan-038` a property conjunct that an operator defines as a constant `FALSE`,
which cannot be anchored to `Prop`, and `manyan-039` an error at run time inside a nested set.
`v0.32.0` fixes `manyan-041`; the others reproduce on `8f16d2d` (0.33.0). The TLC findings of the
same campaign have none either: [`tlc-029`](../../findings/TLC/tlc-029.md), the exit status when
`Next` and then the liveness check fail on one state, and
[`tlc-030`](../../findings/TLC/tlc-030.md), a standard-module error in the domain of a property
`\A q \in S : P`. Both depend on run-time values and on the configured `PROPERTY`.

### 7.4. everystate

[`everystate-001`](../../findings/everystate/everystate-001.md) to
[`everystate-004`](../../findings/everystate/everystate-004.md), found with everystate
`v0.4.6` in corpus96-everystate, have no signature, and no everystate database exists yet.
`everystate-001`, `UNCHANGED` of an expression with a `LET`, is a shape that no signature has
been measured for. `everystate-002` and `everystate-003` depend on run-time values: an
evaluation error in the consequent of `[]P ~> Q` or in `A` of `<<A>>_v`. `everystate-004` is the
exit status of every evaluation error. everystate `v0.4.7` fixes all four.
[`everystate-005`](../../findings/everystate/everystate-005.md), found with `v0.4.7` in
corpus102-everystate, has no signature either: it depends on an evaluation error in a property
on two or more initial states.
[`everystate-006`](../../findings/everystate/everystate-006.md) to
[`everystate-008`](../../findings/everystate/everystate-008.md), found with `v0.4.7` in
corpus103-everystate and still in `fa1dad3`, have none: `everystate-006`, a fingerprint shared by
two sets of integers, depends on the values of a state; `everystate-007` needs a function
constructor whose body fails at run time; `everystate-008` is the exit status of a violated
property with `<>FALSE`, a shape that no signature has been measured for.
[`everystate-009`](../../findings/everystate/everystate-009.md), found with `v0.4.7` in
corpus107-everystate and still in `v0.4.11`, has none either: whether `UNION S` fails depends on
which elements of `S` TLC can enumerate, and the campaign has one entry of it.

### 7.5. WarpSpec

[`warpspec-001`](../../findings/warpspec/warpspec-001.md) and
[`warpspec-002`](../../findings/warpspec/warpspec-002.md), found with WarpSpec `6ba9097` in
corpus98-warpspec, have no signature, and no WarpSpec database exists yet. `warpspec-001`
needs `Tail` or `SubSeq` of a constant sequence outside its domain, which generated code reaches
only through values that are known at evaluation time. `warpspec-002` depends on the run-time
shape of a variable's values: a tuple or record whose domain `Next` changes.

Of the findings from corpus99-warpspec-gpu, [`warpspec-004`](../../findings/warpspec/warpspec-004.md),
a comparison of `Nat`, `Int` or `Seq(S)` with a finite set, is a reference of the
`infinite-integer-set` signature. [`warpspec-003`](../../findings/warpspec/warpspec-003.md) and
[`warpspec-005`](../../findings/warpspec/warpspec-005.md) have none: the first needs a function
constructor whose body fails at run time, and the second is an order between a violation and an
evaluation error within one search level.
[`warpspec-006`](../../findings/warpspec/warpspec-006.md), `SubSeq` outside the domain of a
sequence known only at run time, has none either: any `SubSeq` of a variable can reach it.
WarpSpec `e9becb8b` fixes `warpspec-001` to `warpspec-006`.

[`warpspec-007`](../../findings/warpspec/warpspec-007.md) and
[`warpspec-008`](../../findings/warpspec/warpspec-008.md), found by rerunning corpus98-warpspec
with `e9becb8b`, have no signature. `warpspec-007`, the phase in which a labeled `[]P` or
`[]~<>P` property is checked, changes the outcome only when the search meets another failure.
`warpspec-008` needs an `IF` whose branches fold to the same constant temporal formula and
whose condition fails at run time.

[`warpspec-009`](../../findings/warpspec/warpspec-009.md) to
[`warpspec-012`](../../findings/warpspec/warpspec-012.md), found with WarpSpec v0.4.0
(`67b6b00`) in corpus106-warpspec-gpu, have none. `warpspec-009` needs an unsatisfiable `Init`
and a constant invariant that fails, `warpspec-010` a constant `FALSE` invariant over a set of
functions, which no structural pattern tells from a `TRUE` one, `warpspec-011` a function
constructor whose body fails under `DOMAIN` in a tuple, and `warpspec-012` an evaluation error in
a later disjunct of a recursive operator in an action.

### 7.6. tlx

[`tlx-001`](../../findings/tlx/tlx-001.md) to [`tlx-006`](../../findings/tlx/tlx-006.md), found
with tlx 0.2.1 (build `1140ecb59284`) in corpus100-tlx, have no signature, and no tlx database
exists yet. `tlx-001`, `TRUE` or `FALSE` as the subscript of `WF_`, `SF_` or `[A]_`, is a shape
that no signature has been measured for; it is the largest class of the campaign. `tlx-002`,
`ENABLED` in the initial predicate, and `tlx-005`, a constant `FALSE` conjunct of a property,
cannot be anchored to `Init` or `Prop`. `tlx-003` and `tlx-004` depend on where a fold occurs and
on whether its innermost operator fails at run time, and `tlx-006` on a consequent of `FALSE ~>`
that fails at run time. The TLC finding of the same campaign,
[`tlc-026`](../../findings/TLC/tlc-026.md), is an exit status that depends on TLC's diagnostic
replay, which no structural signature expresses. tlx `ca9b3ae` fixes `tlx-001`, `tlx-002`,
`tlx-003`, `tlx-005` and `tlx-006`, and `tlx-004` for folds outside function constructors.

[`tlx-007`](../../findings/tlx/tlx-007.md) to [`tlx-010`](../../findings/tlx/tlx-010.md), found
in corpus101-tlx, have no signature either. `tlx-007` needs a function constructor applied
outside its domain under `ENABLED`, which depends on run-time values; `tlx-008`, a primed
`ENABLED` formula, occurred once and is fixed in tlx `ca9b3ae`; `tlx-009` depends on whether
tlx's interpreter evaluates the `IsFiniteSet`; `tlx-010` is a memory limit reached by values that
grow at run time. tlx 0.3.0 (`e5efd88`) fixes `tlx-004` in function constructors too, and
`tlx-007`, `tlx-009` and `tlx-010`, so every tlx finding is closed.

[`tlx-011`](../../findings/tlx/tlx-011.md) to [`tlx-017`](../../findings/tlx/tlx-017.md), found
with tlx 0.3.0 in corpus108-tlx and still in 0.3.1 (`6a309fe`), have no signature. `tlx-011`, a
property that TLC reduces to a constant `FALSE` through an operator or a quantifier, cannot be
anchored to `Prop`. `tlx-012`, `tlx-013`, `tlx-014` and `tlx-017` need a value that fails or an
invariant that fails at run time. `tlx-015` and `tlx-016` depend on the nesting of recursive
definitions under `ApaFoldSet` and on the cost of constants in `Next`, which no pattern measures.
tlx `97da948` fixes all of them but `tlx-014`, which it fixes in part and `a435a84` completely.
The TLC findings of the same campaign have no signature either:
[`tlc-027`](../../findings/TLC/tlc-027.md) needs a definition of an instantiated module named like
a state variable, and [`tlc-028`](../../findings/TLC/tlc-028.md) a label, which signatures skip.

Of the findings of corpus118-tlx, found with tlx 0.3.1 and `97da948`,
[`tlx-030`](../../findings/tlx/tlx-030.md) is a reference of `integer-literal-outside-tlc-range`.
[`tlx-028`](../../findings/tlx/tlx-028.md), [`tlx-029`](../../findings/tlx/tlx-029.md) and
[`tlx-031`](../../findings/tlx/tlx-031.md) have no signature: the first two depend on the configured
`PROPERTY` and on an evaluation error in a part of it, and `tlx-031` on the number of values of a
constant bound.

### 7.7. tla-rs

Of the findings from corpus104-tls-rs, found with tla-rs `3d9db21` and still in `8713e0b`,
[`tla-rs-003`](../../findings/tla-rs/tla-rs-003.md), a comparison of `Int` or `Nat` with a
finite set or either held in a state, is a reference of the `infinite-integer-set` signature.
[`tla-rs-001`](../../findings/tla-rs/tla-rs-001.md),
[`tla-rs-002`](../../findings/tla-rs/tla-rs-002.md),
[`tla-rs-004`](../../findings/tla-rs/tla-rs-004.md) to
[`tla-rs-007`](../../findings/tla-rs/tla-rs-007.md) have no signature, and no tla-rs database
exists yet. `tla-rs-001` needs an `EXCEPT` path outside the function's domain, and `tla-rs-004`
`0^0` or a result outside TLC's range, both at run time; `tla-rs-002`, `ENABLED` in an initial
assignment, cannot be anchored to `Init`, as `tlx-002`. `tla-rs-005`, `tla-rs-006` and
`tla-rs-007` need an evaluation error that TLC never meets: in `A` of a property `[][A]_v` on a
step that leaves `v` unchanged, in the consequent of `FALSE ~>`, as `tlx-006`, and in a fairness
condition under a property without a liveness part.

[`tla-rs-008`](../../findings/tla-rs/tla-rs-008.md) to
[`tla-rs-010`](../../findings/tla-rs/tla-rs-010.md), found with tla-rs `74717cf` in
corpus112-tla-rs and still in `cf09881`, have no signature either. Each needs an evaluation
error at run time that TLC never meets or that only TLC meets: in the subscript `v` of
`WF_v(A)` or `ENABLED <<A>>_v` where `A` has no step, in a later bound of a quantifier or set map
whose earlier bound is empty, and in the body of a function constructor, as
`lazy-function-constructor`.

[`tla-rs-011`](../../findings/tla-rs/tla-rs-011.md) to
[`tla-rs-013`](../../findings/tla-rs/tla-rs-013.md), found with tla-rs `74717cf` in
corpus113-manyan and still in `ddadc76`, have no signature. `tla-rs-011` and `tla-rs-013` need an
evaluation error at run time that TLC never meets: in the consequent of `[]P ~> Q` where `P`
never holds, as `manyan-017`, and in a function or set filter over `Int` or `Nat` that is never
needed. `tla-rs-012` needs `<<A>>_c` with a constant `c` under `ENABLED`, which a pattern
cannot tell from a variable subscript.

### 7.8. IronTLA

Of the findings from corpus105-irontla, found with IronTLA `5b91dac`,
[`irontla-008`](../../findings/irontla/irontla-008.md), `Nat` or `Int` used as a value, is a
reference of the `infinite-integer-set` signature. The other fourteen,
[`irontla-001`](../../findings/irontla/irontla-001.md) to
[`irontla-007`](../../findings/irontla/irontla-007.md) and
[`irontla-009`](../../findings/irontla/irontla-009.md) to
[`irontla-015`](../../findings/irontla/irontla-015.md), have no signature, and no IronTLA
database exists yet. Three depend on the configured property, which signatures do not see:
its state-level part (`irontla-002`), `A` of `[][A]_v` (`irontla-012`) and the order of
liveness checking (`irontla-013`). `irontla-001` needs a constant subscript, which a pattern
cannot tell from a variable. `irontla-003` and `irontla-005` depend on a whole action under
`ENABLED` and on a whole temporal formula. `irontla-004` is a label with parameters, and labels
are skipped. `irontla-006` is the constant formulas of `constant-false-invariant` and
`constant-property-tlc-rejects`. `irontla-007` and `irontla-009` to `irontla-011` and
`irontla-014` need an evaluation error at run time, and `irontla-015` a definition of `:=`,
which generated modules do not contain.

Of the eleven findings from corpus117-irontla, found with IronTLA `v1.0.1` and `v1.0.11`,
[`irontla-032`](../../findings/irontla/irontla-032.md), a function or set filter over `Int` or
`Nat` used as a value, and [`irontla-035`](../../findings/irontla/irontla-035.md), `x \in Nat` in
`Init` or `Next`, are references of `infinite-integer-set`. The others,
[`irontla-025`](../../findings/irontla/irontla-025.md) to
[`irontla-031`](../../findings/irontla/irontla-031.md),
[`irontla-033`](../../findings/irontla/irontla-033.md) and
[`irontla-034`](../../findings/irontla/irontla-034.md), have no signature: `irontla-025` to
`irontla-028` and `irontla-033` depend on the configured property, and `irontla-029` to
`irontla-031` and `irontla-034` need an evaluation error at run time.

Running `v1.0.11` on the entries where `v1.0.1` agrees with TLC led to 4 more.
[`irontla-036`](../../findings/irontla/irontla-036.md), a product, record set or function set with
an infinite part, is a reference of `infinite-integer-set`.
[`irontla-037`](../../findings/irontla/irontla-037.md) needs an evaluation error at run time,
[`irontla-038`](../../findings/irontla/irontla-038.md) depends on the variables that an action
assigns, and [`irontla-039`](../../findings/irontla/irontla-039.md) is a label, and labels are
skipped; they have no signature.

### 7.9. ttla

Of the findings from corpus105-ttla, found with ttla `a4fd43b`,
[`ttla-007`](../../findings/ttla/ttla-007.md), `IsFiniteSet` of `Nat` or `Int`, is a reference
of the `infinite-integer-set` signature. The other nine,
[`ttla-001`](../../findings/ttla/ttla-001.md) to [`ttla-006`](../../findings/ttla/ttla-006.md)
and [`ttla-008`](../../findings/ttla/ttla-008.md) to
[`ttla-010`](../../findings/ttla/ttla-010.md), have no signature, and no ttla database exists
yet. Four depend on the configured property, which signatures do not see: a liveness property
beside a failing invariant (`ttla-001`), a property's value or level (`ttla-002`, `ttla-008`) and
the order in which its predicates are evaluated (`ttla-005`). `ttla-003` and `ttla-006` depend on
values: a fold whose operator filters a set taken from the accumulator, and a variant whose value
fails. `ttla-004`, `ttla-009` and `ttla-010` need an evaluation error at run time in a later
disjunct of a recursive operator, in the bound of an `\E` with a false body, or in a later
successor. ttla `v0.11.0` (`26669a8`) fixes `ttla-001`, `ttla-007` and `ttla-009`, and the
state-level property cases of `ttla-002`; ttla `v0.12.1` (`21b9ac6`) fixes the rest of
`ttla-002`, `ttla-003` to `ttla-006`, `ttla-008` and `ttla-010`, so every ttla finding is closed.

[`ttla-011`](../../findings/ttla/ttla-011.md) to [`ttla-016`](../../findings/ttla/ttla-016.md),
found with ttla 0.12.1 (`21b9ac6`) in corpus109-ttla, have no signature. `ttla-011`, closed by
ttla 0.12.2 (`a8d4568`), and `ttla-013`, `ttla-014` and `ttla-016` depend on the configured
property: the state predicates of its tableau, `A` of `[][A]_v`, a nested box, and a disjunct
that evaluates to `TRUE` or a label. `ttla-012` needs a constant `\E` bound that fails at run time
on a value built from `Int` or `Nat` by a recursive definition, and `ttla-015` a function
constructor in a primed record or tuple whose primed variables have no value yet; both depend on
run-time values. [`ttla-017`](../../findings/ttla/ttla-017.md), found in the same campaign and
still in ttla 0.14.0, has none either: it needs `SUBSET` of more than 26 elements at run time in
an `\E` bound of `Next`.

### 7.10. Cross-check findings

The [cross-check of the generic checkers](../reports/cross-check-generic-checkers.md) ran every
checker's finding reproductions on every other checker and filed 31 findings, none of them from a
campaign: [`tlx-018`](../../findings/tlx/tlx-018.md) to [`tlx-024`](../../findings/tlx/tlx-024.md),
[`ttla-018`](../../findings/ttla/ttla-018.md) and [`ttla-019`](../../findings/ttla/ttla-019.md),
[`warpspec-013`](../../findings/warpspec/warpspec-013.md) to
[`warpspec-017`](../../findings/warpspec/warpspec-017.md),
[`everystate-010`](../../findings/everystate/everystate-010.md) to
[`everystate-013`](../../findings/everystate/everystate-013.md),
[`irontla-016`](../../findings/irontla/irontla-016.md) to
[`irontla-022`](../../findings/irontla/irontla-022.md) and
[`tla-rs-014`](../../findings/tla-rs/tla-rs-014.md) to
[`tla-rs-019`](../../findings/tla-rs/tla-rs-019.md). They have no signature. Each repeats the
shape of an existing finding of another checker, which has none either for the same reason: the
difference depends on run-time values (an undefined value that one tool evaluates, an empty bound,
the size of a set), on the configured `PROPERTY` and its classification (a label, a nested box, a
fairness condition), or on the order in which a checker evaluates a state's successors and its
properties.

The second pass, over the regression tests of `manyan-030` to `manyan-036`, filed 8 more.
[`ttla-021`](../../findings/ttla/ttla-021.md), [`ttla-022`](../../findings/ttla/ttla-022.md),
[`irontla-024`](../../findings/irontla/irontla-024.md) and
[`everystate-014`](../../findings/everystate/everystate-014.md) need `Int` or `Nat` and are
references of the `infinite-integer-set` signature. [`ttla-020`](../../findings/ttla/ttla-020.md)
depends on the configured `PROPERTY`, and [`irontla-023`](../../findings/irontla/irontla-023.md),
[`tla-rs-020`](../../findings/tla-rs/tla-rs-020.md) and [`tlx-025`](../../findings/tlx/tlx-025.md)
on values of different kinds that meet at run time; they have no signature.

The third pass, over the regression tests of `irontla-025` to `irontla-035`, filed 7 more:
[`everystate-015`](../../findings/everystate/everystate-015.md),
[`everystate-016`](../../findings/everystate/everystate-016.md),
[`warpspec-018`](../../findings/warpspec/warpspec-018.md),
[`tla-rs-021`](../../findings/tla-rs/tla-rs-021.md),
[`tla-rs-022`](../../findings/tla-rs/tla-rs-022.md),
[`ttla-023`](../../findings/ttla/ttla-023.md) and
[`ttla-024`](../../findings/ttla/ttla-024.md). They depend on the configured `PROPERTY`
and what it folds to, or on an evaluation error in a part of it; they have no signature.

The tests added for the partly fixed IronTLA findings led to 4 more.
[`ttla-025`](../../findings/ttla/ttla-025.md), [`ttla-026`](../../findings/ttla/ttla-026.md) and
[`tlx-026`](../../findings/tlx/tlx-026.md), infinite sets as quantifier bounds, are references of
`infinite-integer-set`. [`ttla-027`](../../findings/ttla/ttla-027.md) depends on the configured
`PROPERTY` and on an evaluation error; it has no signature.

The tests of `irontla-036` to `irontla-039` led to 4 more:
[`ttla-028`](../../findings/ttla/ttla-028.md), [`tlx-027`](../../findings/tlx/tlx-027.md) and
[`tla-rs-023`](../../findings/tla-rs/tla-rs-023.md) need an evaluation error in a part of a set,
and [`tla-rs-024`](../../findings/tla-rs/tla-rs-024.md) is a label; they have no signature.

The tests of `tlx-028` led to [`irontla-040`](../../findings/irontla/irontla-040.md), which depends on the
configured `PROPERTY` and on an evaluation error in a part of it; it has no signature.

The fifth cross-check pass, on the versions pinned on 2026-12-23, led to 20 more:
[`everystate-017`](../../findings/everystate/everystate-017.md) to `everystate-019`,
[`irontla-041`](../../findings/irontla/irontla-041.md) to `irontla-046`,
[`manyan-042`](../../findings/manyan/manyan-042.md) to `manyan-044`,
[`tla-rs-025`](../../findings/tla-rs/tla-rs-025.md), [`tlx-032`](../../findings/tlx/tlx-032.md),
[`tlx-033`](../../findings/tlx/tlx-033.md) and [`ttla-029`](../../findings/ttla/ttla-029.md) to `ttla-033`.
None has a signature. Three need an `ASSUME` that SANY rejects, so no corpus holds it. The others depend on
an evaluation error, on what an action or a primed definition assigns, or on the configured `PROPERTY`;
`EXCEPT` on a function constructor (`irontla-045`) and a comparison of a tuple with a record (`ttla-031`) are
shapes that have not been measured. The database header gives the reason for each.

The sixth pass, on the upstream heads later on 2026-12-23, led to
[`ttla-034`](../../findings/ttla/ttla-034.md) to `ttla-036`. None has a signature: the first depends
on the configured `PROPERTY` and on an evaluation error in a pruned predicate, the second on the
run-time kinds of union operands, and the third on the cost of a recursive constant bound. The pass
also widened `ttla-025` to later bounds whose evaluation fails; its `infinite-integer-set` reference
continues to cover the non-enumerable-bound cases. Recording the suite after moving ttla to `v0.17.0`
closed `ttla-020` to `ttla-024`, `ttla-026`, `ttla-027`, `ttla-028` and `ttla-033`. The remaining
status-only rows of `ttla-020`, `ttla-024` and `ttla-027` are TLC's 255 versus ttla's 75 for the same
error, not separately filed defects.

## Background

[ADR 0006](../decisions/0006-known-defect-signatures.md) records the design and its
rationale.
