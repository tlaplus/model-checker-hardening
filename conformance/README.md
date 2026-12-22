# Apalache and TLC conformance deviations

This directory records checker differences confirmed by an analyzed PBT
session. Among aggregator deviations, 87.82% are TLC-fail/Apalache-pass and
12.18% are TLC-pass/Apalache-fail. Additional groups with stable semantic or
capability diagnostics together account for 1.42% of Apalache crash outcomes.

The examples are reduced TLA+ modules, not CBOR corpus inputs. A failure does
not necessarily identify a checker defect: several rows exercise undefined
expressions, infinite sets, intentional resource guards, or documented semantic
differences. Confirmed defects link to `findings/`.

The workflow gives TLC `PrettyWriter` source and gives Apalache normalized typed
IR JSON. For evaluation-order rows, the MWE isolates the TLA+ operation reached
by the failing checker; feeding that isolated module through the other input
path need not reproduce the observed pass.

Unless an origin names a corpus, `Share` uses all aggregator deviations in the
original analyzed session as the denominator for aggregator rows and all
Apalache crash outcomes for crash-derived rows. Rows marked
`Aggregator (corpus4)` use corpus4's 4,282 aggregator deviations. The
`Aggregator (corpus6)` row uses corpus6's 8,644 aggregator deviations. Rows
marked `Aggregator (corpus3)` use corpus3's 435,265 aggregator deviations. The
`Apalache crash (corpus6)` row uses its 61 Apalache crash-classified results.
Rows marked `Aggregator (corpus9)` use corpus9's 250,189 aggregator deviations.
Rows marked `Aggregator (corpus10)` use corpus10's 257,852 aggregator
deviations. Rows marked `Aggregator (corpus12)` use corpus12's 50,545
aggregator deviations. Rows marked `Aggregator (corpus14)` use corpus14's 62,487
aggregator deviations. Rows marked `Aggregator (corpus29)` use corpus29's 41,688
aggregator deviations. Rows marked `Aggregator (corpus43)` use corpus43's
41,895 aggregator deviations. The `Apalache crash (corpus47)` row uses corpus47's 126
Apalache crash outcomes. Percentages are rounded to two decimal places, so table rows may not sum exactly
to 100%.

| Origin | Share | TLC | Apalache | Short title | Representative example | Assessment |
|---|---:|---|---|---|---|---|
| Aggregator | 28.17% | 🔴 Fail | 🟢 Pass | Function application outside domain | [MWE](function-application-outside-domain.md#representative-mwe) | Undefined expression |
| Aggregator | 24.48% | 🔴 Fail | 🟢 Pass | `CHOOSE` without a witness | [MWE](choose-without-witness.md#representative-mwe) | Known semantic difference |
| Aggregator | 17.40% | 🔴 Fail | 🟢 Pass | `Head` of an empty sequence | [MWE](head-of-empty-sequence.md#representative-mwe) | Undefined expression |
| Aggregator | 11.36% | 🔴 Fail | 🟢 Pass | Unmatched `CASE` | [MWE](case-without-matching-arm.md#representative-mwe) | Undefined expression |
| Aggregator | 2.15% | 🔴 Fail | 🟢 Pass | Invalid `SubSeq` bounds | [MWE](subseq-outside-domain.md#representative-mwe) | Undefined expression |
| Aggregator | 2.06% | 🔴 Fail | 🟢 Pass | `Tail` of an empty sequence | [MWE](tail-of-empty-sequence.md#representative-mwe) | Undefined expression |
| Aggregator | 0.86% | 🔴 Fail | 🟢 Pass | TLC reaches `0^0` | [MWE](zero-power-zero-tlc-fails.md#representative-mwe) | Evaluation order |
| Aggregator | 0.41% | 🔴 Fail | 🟢 Pass | Integer outside TLC range | [MWE](integer-outside-tlc-range.md#representative-mwe) | TLC capability limit |
| Aggregator | 0.29% | 🔴 Fail | 🟢 Pass | Nonpositive modulo divisor | [MWE](modulo-nonpositive-divisor.md#representative-mwe) | Operator-domain difference |
| Aggregator (corpus43) | 0.50% | 🔴 Fail | 🟢 Pass | Bag with a non-positive multiplicity | [MWE](bag-nonpositive-multiplicity.md#representative-mwe) | Undefined expression |
| Aggregator | 0.18% | 🔴 Fail | 🟢 Pass | TLC reaches division by zero | [MWE](division-by-zero-tlc-fails.md#representative-mwe) | Evaluation order |
| Aggregator | 0.15% | 🔴 Fail | 🟢 Pass | `CHOOSE` over `Int` or `Nat` | [MWE](choose-over-infinite-set.md#representative-mwe) | TLC enumeration limit |
| Aggregator | 0.09% | 🔴 Fail | 🟢 Pass | Infinite-domain quantification | [MWE](quantification-over-infinite-set.md#representative-mwe) | TLC enumeration limit |
| Aggregator (corpus3) | 0.02% | 🔴 Fail | 🟢 Pass | Subset test over an infinite set | [MWE](subset-test-over-infinite-set.md#representative-mwe) | TLC enumeration limit |
| Aggregator (corpus3) | 0.01% | 🔴 Fail | 🟢 Pass | Cardinality of an infinite set | [MWE](cardinality-of-infinite-set.md#representative-mwe) | Undefined expression |
| Aggregator (corpus3) | 0.01% | 🔴 Fail | 🟢 Pass | Difference with an infinite set | [MWE](difference-with-infinite-set.md#representative-mwe) | TLC enumeration limit |
| Aggregator | 0.06% | 🔴 Fail | 🟢 Pass | Infinite set as state value | [MWE](infinite-set-as-state-value.md#representative-mwe) | TLC representation limit |
| Aggregator | 0.03% | 🔴 Fail | 🟢 Pass | Union containing an infinite set | [MWE](union-containing-infinite-set.md#representative-mwe) | TLC enumeration limit |
| Aggregator | 0.03% | 🔴 Fail | 🟢 Pass | Filtering `Nat` | [MWE](filter-over-infinite-set.md#representative-mwe) | TLC enumeration limit |
| Aggregator (corpus4) | 0.02% | 🔴 Fail | 🟢 Pass | Function over an infinite domain | [MWE](function-over-infinite-domain.md#representative-mwe) | TLC representation limit |
| Aggregator (corpus4) | 0.02% | 🔴 Fail | 🟢 Pass | Finite set containing `Nat` | [MWE](finite-set-containing-infinite-set.md#representative-mwe) | TLC representation limit |
| Aggregator (corpus9) | <0.01% | 🔴 Fail | 🟢 Pass | TLC cannot enumerate `STRING` | [MWE](string-set-tlc-fails.md#representative-mwe) | TLC representation limit |
| Aggregator (corpus9) | <0.01% | 🔴 Fail | 🟢 Pass | Membership against a filter over `Nat` | [MWE](filter-over-infinite-set.md#membership-against-the-filter) | TLC enumeration limit |
| Aggregator (corpus3) | <0.01% | 🔴 Fail | 🟢 Pass | Intersection of infinite sets | [MWE](intersection-of-infinite-sets.md#representative-mwe) | TLC enumeration limit |
| Aggregator (corpus3) | <0.01% | 🔴 Fail | 🟢 Pass | Cartesian product with an infinite set | [MWE](cartesian-product-with-infinite-set.md#representative-mwe) | TLC enumeration limit |
| Aggregator (corpus3) | <0.01% | 🔴 Fail | 🟢 Pass | Function set with an infinite component | [MWE](function-set-over-infinite-set.md#representative-mwe) | TLC representation limit |
| Aggregator (corpus3) | <0.01% | 🔴 Fail | 🟢 Pass | TLC reaches a negative exponent | [MWE](negative-exponent-tlc-fails.md#representative-mwe) | Undefined expression |
| Aggregator (corpus2) | <0.01% | 🔴 Fail | 🟢 Pass | Label inside an `EXCEPT` replacement | [MWE](label-inside-except.md#representative-mwe) | TLC/SANY language restriction |
| Aggregator (corpus1) | 2.91% | 🔴 Fail | 🟢 Pass | Constant-level `FALSE` invariant | [MWE](constant-false-invariant.md#representative-mwe) | TLC restriction |
| Aggregator (corpus1) | 0.15% | 🔴 Fail | 🟢 Pass | `IsFiniteSet` of `Int` or `Nat` | [MWE](../findings/apalache-bmc/apalache-bmc-007.md#reproduction) | [Soundness defect](../findings/apalache-bmc/apalache-bmc-007.md) |
| Aggregator (corpus1) | 0.31% | 🔴 Fail | 🟢 Pass | Non-enumerable initial assignment | [MWE](non-enumerable-initial-assignment.md#representative-mwe) | TLC enumeration limit |
| Aggregator | 0.09% | 🔴 Fail | 🟢 Pass | `LET` operand grouping | [MWE](let-operand-grouping.md#representative-mwe) | [Printer defect](../findings/apalache-printer/apalache-printer-007.md) |
| Aggregator (corpus3) | 0.08% | 🔴 Fail | 🟢 Pass | Synthesized `LET` changes operand types | [Finding](../findings/apalache-printer/apalache-printer-008.md) | [Printer defect](../findings/apalache-printer/apalache-printer-008.md) |
| Aggregator | 4.04% | 🟢 Pass | 🔴 Fail | Apalache reaches modulo by zero | [MWE](modulo-by-zero-apalache-fails.md#representative-mwe) | Evaluation order |
| Aggregator | 4.01% | 🟢 Pass | 🔴 Fail | Apalache reaches division by zero | [MWE](division-by-zero-apalache-fails.md#representative-mwe) | Evaluation order |
| Aggregator | 1.92% | 🟢 Pass | 🔴 Fail | Unsupported `Seq(S)` | [MWE](sequence-set-unsupported.md#representative-mwe) | Known Apalache limitation |
| Aggregator | 1.15% | 🟢 Pass | 🔴 Fail | Apalache reaches `0^0` | [MWE](zero-power-zero-apalache-fails.md#representative-mwe) | Evaluation order |
| Aggregator | 1.00% | 🟢 Pass | 🔴 Fail | Unsupported `STRING` | [MWE](string-set-unsupported.md#representative-mwe) | Apalache capability limit |
| Smoke corpus ([ADR 0007](../docs/decisions/0007-levels-and-temporal-properties.md)) | 4.17% | 🔴 Fail | 🟢 Pass | Constant `FALSE` or tautological property | [MWE](constant-property-tlc-rejects.md#representative-mwe) | TLC restriction |
| Smoke corpus ([ADR 0007](../docs/decisions/0007-levels-and-temporal-properties.md)) | quarantined | 💥 Crash | 🟢 Pass | Temporal formulas TLC cannot check | [MWE](tlc-temporal-formula-limits.md#representative-mwe) | TLC capability limit |
| Design ([ADR 0007](../docs/decisions/0007-levels-and-temporal-properties.md)) | not measured | 🟢 Pass | 🔴 Fail | Unsupported `ENABLED` | [MWE](enabled-apalache-unsupported.md#representative-mwe) | Known Apalache limitation |
| Design ([ADR 0007](../docs/decisions/0007-levels-and-temporal-properties.md)) | not measured | 🟢 Pass | 🔴 Fail | Unsupported fairness | [MWE](fairness-apalache-unsupported.md#representative-mwe) | Known Apalache limitation |
| Aggregator (corpus6) | 0.01% | Counterexample | 🟢 Pass | Division with a negative divisor | [MWE](division-negative-divisor.md#representative-mwe) | [Soundness defect](../findings/apalache-bmc/apalache-bmc-008.md) |
| Aggregator | 0.06% | 🟢 Pass | Counterexample | Empty-domain function set | [MWE](empty-function-set.md#representative-mwe) | [Soundness defect](../findings/apalache-bmc/apalache-bmc-002.md) |
| Aggregator (corpus9) | <0.01% | 🟢 Pass | Counterexample | `CHOOSE` with several witnesses | [MWE](choose-multiple-witnesses.md#representative-mwe) | Known semantic difference |
| Aggregator (corpus29) | 0.05% | 🟢 Pass | Counterexample | Order-sensitive fold over a set | [MWE](order-sensitive-set-fold.md#representative-mwe) | Known semantic difference |
| Aggregator (corpus9) | <0.01% | Counterexample | 🟢 Pass | `DOMAIN` of an infinite-domain function | [Finding](../findings/apalache-bmc/apalache-bmc-015.md#reproduction) | [Soundness defect](../findings/apalache-bmc/apalache-bmc-015.md) |
| Aggregator (corpus10) | <0.01% | Counterexample | 🟢 Pass | Union with `Int` or `Nat` | [Finding](../findings/apalache-bmc/apalache-bmc-016.md#reproduction) | [Soundness defect](../findings/apalache-bmc/apalache-bmc-016.md) |
| Aggregator (corpus29) | <0.01% | Counterexample | 🟢 Pass | Order-sensitive fold over a set | [MWE](order-sensitive-set-fold.md#representative-mwe) | Known semantic difference |
| Aggregator (corpus12) | <0.01% | 🟢 Pass | Counterexample | `IsFiniteSet` of `Int` or `Nat`, negated | [Finding](../findings/apalache-bmc/apalache-bmc-007.md#the-dual-direction-observed-in-a-corpus) | [Soundness defect](../findings/apalache-bmc/apalache-bmc-007.md) |
| Aggregator (corpus12) | <0.01% | Counterexample | 🟢 Pass | `CASE` with several true guards | [MWE](case-multiple-true-guards.md#representative-mwe) | Known semantic difference |
| Aggregator (corpus12) | <0.01% | Counterexample | 🟢 Pass | Computed empty function-set domain | [Finding](../findings/apalache-bmc/apalache-bmc-017.md#reproduction) | [Soundness defect](../findings/apalache-bmc/apalache-bmc-017.md) |
| Aggregator (corpus12) | <0.01% | Counterexample | 🟢 Pass | Applying an infinite-domain function | [Finding](../findings/apalache-bmc/apalache-bmc-015.md#reached-through-application-not-only-domain) | [Soundness defect](../findings/apalache-bmc/apalache-bmc-015.md) |
| Aggregator (corpus10) | <0.01% | 🔴 Fail | 🟢 Pass | Non-enumerable next-state assignment | [MWE](non-enumerable-initial-assignment.md#reached-through-the-next-state-action) | TLC enumeration limit |
| Aggregator (corpus14) | <0.01% | 🔴 Fail | Varies | Membership test with `Int` or `Nat` as the element | [MWE](infinite-set-as-membership-element.md#representative-mwe) | TLC representation limit |
| Aggregator (corpus14) | <0.01% | Counterexample | 🟢 Pass | Empty-range function set in an invariant | [Finding](../findings/apalache-bmc/apalache-bmc-017.md#reached-through-the-invariant-and-through-a-let-wrapped-domain) | [Soundness defect](../findings/apalache-bmc/apalache-bmc-017.md) |
| Apalache crash | 0.16% | Supported | Input error | Nonconstant integer range | [MWE](nonconstant-integer-range.md#representative-mwe) | Known Apalache limitation |
| Apalache crash (corpus6) | 6.56% | 🟢 Pass | Input error | Apalache reaches a negative power | [MWE](negative-power-apalache-fails.md#representative-mwe) | Evaluation order |
| Apalache crash | 1.05% | Varies | Crash | Symbolic-set filtering | [MWE](set-filter-symbolic-set.md#representative-mwe) | [Unhandled defect](../findings/apalache-bmc/apalache-bmc-001.md) |
| Apalache crash | 0.16% | Varies | Crash | Symbolic-set equality | [MWE](symbolic-set-equality.md#representative-mwe) | [Unhandled defect](../findings/apalache-bmc/apalache-bmc-003.md) |
| Apalache crash | 0.05% | Varies | Guard | Function-set expansion | [MWE](function-set-expansion-guard.md#representative-mwe) | Intentional resource guard |
| Apalache crash (corpus47) | 0.79% | 🟢 Pass | Guard | Set map over a mapped set | [MWE](set-map-product-guard.md#representative-mwe) | Intentional resource guard |
| Apalache crash (corpus2) | 1.47% | Varies | Crash | Choosing a symbolic-set value | [MWE](choose-symbolic-set-element.md#representative-mwe) | [Unhandled defect](../findings/apalache-bmc/apalache-bmc-006.md) |

Resource-only timeouts and heap exhaustion are excluded because they do not
establish a semantic conformance difference. Known checker issues not observed
in the analyzed PBT session are also excluded.

[Vacuous initial predicate](vacuous-initial-predicate.md) has no table row
because both checkers pass it. It is recorded because it is the second
ingredient of the constant-level `FALSE` invariant row, and because an entry
with no initial state verifies nothing while still consuming a corpus slot and
both checkers.

## corpus1 and printer corruption

`corpus1` is the first session generated with `generator.kind = "module"`, and
its 653 aggregator deviations must be read with one caveat. The workflow gives
TLC `PrettyWriter` source and gives Apalache typed IR JSON, and
[`apalache-printer-008`](../findings/apalache-printer/apalache-printer-008.md)
makes that source mean something other than the IR whenever the writer
synthesizes a `LET` for a lambda argument and leaves it undelimited. Where that
happens the two checkers are not checking the same specification, so the
deviation is an artifact rather than a conformance difference.

The affected share is bounded but not pinned. Counting only a `LET` printed
immediately after `=` or `/\` at the start of a line gives 8.0% of the 653;
counting every `LET` that appears as an operand without delimiters gives 75.3%,
which overcounts because a following keyword such as `ELSE` terminates the body
harmlessly. One class is certain: the 18 deviations where TLC reports
`Attempted to evaluate an expression of form P /\ Q when P was` cannot arise
from the IR, which is built through a type-checking builder, so a non-Boolean
conjunct proves the source differs from the tree.

The two `corpus1` rows above were confirmed against that: neither involves a
`LET`, and both reproduce from a hand-written MWE on both checkers. The
remaining `corpus1` groups match existing rows by diagnostic, but their shares
are not reported here, and this session should not be used to revise the
percentages above until the writer is fixed and the corpus regenerated.

The corpus2 aggregator contains 43,279 deviations: 38,199 TLC-fail/Apalache-pass
pairs (88.26%) and 5,080 TLC-pass/Apalache-fail pairs (11.74%). Its high-volume
groups match the rows above. The remaining low-frequency diagnostics are
undefined runtime operands, infinite-set representation limits, or one
non-reproduced TLC parse failure; they do not establish another checker defect.

Independently of TLC, corpus2 contains 12,565 Apalache failure verdicts across
aggregated and residual results. The 12,457 specification-evaluation failures
fall into five existing classes: modulo by zero (4,459), division by zero
(4,263), unsupported `Seq(S)` (1,741), `0^0` (1,229), and unsupported `STRING`
(765). Of 108 counterexamples, 107 contain bounded `CHOOSE`, which Apalache
encodes as a nondeterministic symbolic choice. The remaining input combines an
empty-domain function set with undefined sequence, `CASE`, and variant
operations, so its counterexample does not establish a new defined-expression
defect. This independent classification adds no new finding.

Independently of Apalache, corpus2 contains 45,981 TLC failure verdicts across
aggregated and residual results. Partial or undefined operator evaluations
account for 45,460: function application outside its domain (14,588),
`CHOOSE` without a witness (12,871), `Head(<<>>)` (8,732), unmatched `CASE`
(5,227), invalid `SubSeq` bounds (1,165), `Tail(<<>>)` (1,083), nonpositive
modulo divisors (588), `0^0` (568), division by zero (561), and 77 related
unsafe variant, non-Boolean, or non-sequence evaluations. Another 286 failures
are existing infinite-set enumeration or representation limits, and 234 exceed
TLC's integer range. The sole parse-classified failure is a reproducible
semantic-analysis restriction: SANY does not implement labels inside `EXCEPT`
replacement expressions. It is documented above as an input-path capability
difference and does not establish a new TLC defect. This independent
classification adds no new TLC finding.

## corpus3 residuals

The triager originally left 1,389 of corpus3's 435,265 aggregator deviations as
`NEW`. Conservative diagnostic signatures now associate 1,029 of them with
existing or newly documented conformance classes and with
[`apalache-printer-008`](../findings/apalache-printer/apalache-printer-008.md).
The added conformance classes are infinite-set cardinality, difference,
intersection, subset testing, Cartesian products, and function sets, plus
negative exponents. None establishes a new checker defect.

The remaining 360 entries cannot be classified safely from their stored
metadata. Of these, 319 retain only TLC's truncated prefix `Attempted to apply
the operator overridden by the Java method`. Replays show that this group mixes
printer-induced runtime type errors with ordinary infinite-set capability
failures. Another 40 use the obsolete Apalache failure code 12, which represented
a counterexample before the corpus format gained the `counterexample` verdict;
they have no diagnostic detail, and the current envelope reader intentionally
rejects that encoding. The final entry retains only `Cannot decide if element:`.
These entries need original full diagnostics or replay with their historical
checker and generator revisions before they can support another classification.

## corpus8 residuals

The triager left 1,046 of corpus8's 279,870 aggregator deviations (0.37%) as
`NEW`. Every one was replayed against the bundled TLC through the same module
and configuration the workflow uses, so the full diagnostic is available rather
than the stored line. The replays establish no new finding and no new
conformance mismatch: every entry falls into a class this directory or
`findings/` already documents.

999 of the 1,046 are TLC-fail deviations. 523 are printer corruption rather than
a checker difference, and the remaining 476 are documented conformance classes
whose root cause is not in the stored line:

| Count | Replayed root cause | Class |
|---:|---|---|
| 523 | runtime type errors on a type-checked IR | [`apalache-printer-008`](../findings/apalache-printer/apalache-printer-008.md) |
| 200 | unmatched `CASE` | [case-without-matching-arm](case-without-matching-arm.md) |
| 148 | `CHOOSE` without a witness | [choose-without-witness](choose-without-witness.md) |
| 98 | function applied outside its domain | [function-application-outside-domain](function-application-outside-domain.md) |
| 11 | `Head(<<>>)` | [head-of-empty-sequence](head-of-empty-sequence.md) |
| 6 | integer outside TLC's range | [integer-outside-tlc-range](integer-outside-tlc-range.md) |
| 3 | infinite-domain quantification | [quantification-over-infinite-set](quantification-over-infinite-set.md) |
| 2 | `IsFiniteSet` of a filter over `Int` or `Nat` | [`apalache-bmc-007`](../findings/apalache-bmc/apalache-bmc-007.md#reached-through-a-set-filter) |
| 2 | `0^0` | [zero-power-zero-tlc-fails](zero-power-zero-tlc-fails.md) |
| 2 | comparing an overridden value with a finite set | [finite-set-containing-infinite-set](finite-set-containing-infinite-set.md) |
| 1 each | infinite-set difference, division by zero, negative exponent, `UNION` with an infinite member | the corresponding rows above |

The 523 printer-corruption entries are the same defect the corpus1 section
describes, now pinned rather than estimated. 504 report a TLC module override
refusing an impossible operand: `Cannot cast tlc2.value.impl.BoolValue to
tlc2.value.impl.IntValue` inside `Integers.Minus` (93), `Mod` (88), `Plus` (83),
`Expt` (80), `Divide` (77), `Times` (73), `Neg` (8) and `DotDot` (2), plus five
interval and two set operands. The other 19 are the same corruption seen through
a different symptom: an unbound state variable (11), a non-Boolean where TLC
needs a Boolean (3), an integer compared with a set (1), `DOMAIN` of a
non-function (1), a set-valued `Inv` (1), and two reported through a generic
exception. The IR is built through a type-checking builder, so none of these
operands can come from the tree Apalache checked.

156 of the 999 arrive inside `TLC threw an unexpected exception` with the real
diagnostic quoted in a `java.lang.RuntimeException`: function-domain errors
(57), `CHOOSE` without a witness (53), unmatched `CASE` (38), non-enumerable
quantifier bounds (3) and others. That wrapper is the open finding
[`tlc-001`](../findings/TLC/tlc-001.md); it changes how the failure is reported,
not what failed.

The other 47 entries are deviations in which both checkers completed and
disagreed on the invariant: 30 TLC-counterexample/Apalache-pass and 17
TLC-pass/Apalache-counterexample. They carry no failure detail at all, so no
diagnostic signature can reach them. 34 of the 47 render a `LET` as an
undelimited operand and are therefore printer artifacts rather than conformance
results. Each of the remaining 13 contains at least one documented cause: a
bounded `CHOOSE`, which Apalache encodes as a nondeterministic symbolic choice;
`IsFiniteSet` over `Int` or `Nat`, which is
[`apalache-bmc-007`](../findings/apalache-bmc/apalache-bmc-007.md); or an
empty-domain function set, which is
[`apalache-bmc-002`](../findings/apalache-bmc/apalache-bmc-002.md) and makes
Apalache's initial predicate vacuous.

Signatures added from these replays reclassify 19 corpus8 entries and 25
corpus7 entries. The rest stayed `NEW` for a structural reason rather than an
unknown cause: `TlcFailureDetail` stored TLC's *first* `Error:` line, and for
980 of them that line is a wrapper -- `Attempted to apply the operator
overridden by the Java method` (508), `Evaluating invariant Inv failed.` (316),
`TLC threw an unexpected exception.` (156) -- whose root cause is on a later
line. `TlcFailureDetail` now strips those wrappers and stores the first line of
the failure they report, within the same 80-character limit; the mean stored
detail grows from 43 to 57 characters and the corpus does not grow measurably,
because each entry is one file and already occupies a filesystem block.

Replaying corpus8's 1,046 residuals through the new extraction and the current
catalog classifies all 999 TLC-fail entries. The 47 both-completed deviations
remain out of reach at any detail length: a completed checker stores no detail. This applies to corpora recorded from now on. corpus7
and corpus8 keep the wrapper encoding, and their labels above come from the
replay rather than from their stored details. Storing the innermost diagnostic instead would let the
triager classify them without a replay.

## corpus9 residuals

corpus9 is the first session generated with custom operators, at commit
`0861dfb`. The triager left 40 of its 250,189 aggregator deviations (0.02%) as
`NEW`. Every one was decoded with the generator revision that produced the
corpus, and the printed source, the typed IR, and both checkers were replayed.

Because the workflow gives TLC `PrettyWriter` source and gives Apalache typed IR
JSON, the first question for each entry is whether the two tools were given the
same expression. Parsing the printed source back to IR with `apalache parse` and
comparing it to the workflow IR — modulo type annotations, source locations,
labels, and n-ary conjunction shape — answers it mechanically. 33 of the 40
differ: the printed `Inv` does not denote the tree Apalache checked. That is
[`apalache-printer-007`](../findings/apalache-printer/apalache-printer-007.md)
and [`apalache-printer-008`](../findings/apalache-printer/apalache-printer-008.md),
now pinned per entry rather than estimated as in the corpus1 section.

A structural difference does not by itself prove the deviation is an artifact:
one entry's absorbed operand (`LET ... IN X >= var0` for
`(LET ... IN X) >= var0`) is semantics-preserving. Four of the 33 have an
identified cause and are counted with their class below; the remaining 29 cannot
be read as conformance results while the writer is unfixed.

The 7 entries whose printed source does denote the IR are genuine results:

| Count | Cause | Class |
|---:|---|---|
| 3 | `~IsFiniteSet(Int)` and `~IsFiniteSet(Nat)` as the whole invariant | [`apalache-bmc-007`](../findings/apalache-bmc/apalache-bmc-007.md) |
| 1 | `~([{} -> {}] \subseteq {})` | [`apalache-bmc-002`](../findings/apalache-bmc/apalache-bmc-002.md) |
| 1 | membership in `DOMAIN [i \in Nat \|-> ...]` | [`apalache-bmc-015`](../findings/apalache-bmc/apalache-bmc-015.md) |
| 1 | a bounded `CHOOSE` with several witnesses | [choose-multiple-witnesses](choose-multiple-witnesses.md) |
| 1 | the step-bound mismatch described below | neither checker |

Three of the 33 carry a TLC failure detail and are now reachable by signature:
cardinality of an overridden `Seq(S)`
([function-over-infinite-domain](function-over-infinite-domain.md), previously
missed because the stored line is truncated before its closing period),
cardinality of `STRING` ([string-set-tlc-fails](string-set-tlc-fails.md)), and a
membership test against a filter over `Nat`
([filter-over-infinite-set](filter-over-infinite-set.md)). The other 37 entries
are deviations in which both checkers completed, so they store no detail and no
diagnostic signature can reach them; they stay `NEW`, as the corpus8 section
explains.

### The step bound was not the same bound for both checkers

Two corpus9 deviations were produced by the workflow rather than by either
checker. A generated module carried `Bound == step <= N` as TLC's state
constraint while Apalache was given `--length=N`, and the two are not
equivalent: TLC evaluates the invariant on a successor state before the
constraint discards it, so it checked states with `step` in `0..N+1` while
Apalache checked `0..N`. An invariant that first fails at `step = N + 1` was a
TLC counterexample and an Apalache pass:

```tla
---- MODULE StepBound ----
EXTENDS Integers
VARIABLE
\* @type: Int;
step
Init == step = 0
Next == step' = step + 1
Inv == 6 /= step
Bound == step <= 5
====
```

TLC reports `Invariant Inv is violated` with a seven-state trace ending at
`step = 6`; Apalache with `--length=5` reports `NoError`.

The generator now emits `step <= maximumSteps - 1`, which makes the two bounds
admit the same states; the module above becomes `Bound == step <= 4` and both
checkers pass it. Verified for step bounds 0, 1 and 5 against invariants that
first fail at each step from 0 to 7. Corpora recorded before this change keep
the wider constraint, so their deviations at exactly one step past the bound are
artifacts.

## corpus10 residuals

The triager left 46 of corpus10's 257,852 aggregator deviations (0.02%) as
`NEW`. corpus10 is the first session generated after the step-bound fix
described above, so no residual is the one-step artifact corpus9 had.

Each entry was checked the way the corpus9 section describes: the printed source
was parsed back to IR with `apalache parse` and compared with the workflow IR,
modulo type annotations, source locations, labels, n-ary conjunction shape,
where a `LET` binding sits relative to the expression that uses it, and a
negative integer literal reparsed as unary minus. 10 of the 46 differ, always in
the same way -- the `LET` the writer synthesizes for a lambda argument absorbed
the operator that followed it, so a conjunct or an argument the IR has is missing
from the parsed tree. Those are
[`apalache-printer-008`](../findings/apalache-printer/apalache-printer-008.md)
and not conformance results.

The other 36 print what Apalache checked. Every one contains at least one
documented cause. Where several are present, the entry is counted once, under
the union row if it has one, then the `IsFiniteSet` row, then the `CHOOSE` row:

| Count | Cause | Class |
|---:|---|---|
| 15 | `IsFiniteSet` over an infinite set expression | [`apalache-bmc-007`](../findings/apalache-bmc/apalache-bmc-007.md) |
| 8 | a function set whose domain is empty | [`apalache-bmc-002`](../findings/apalache-bmc/apalache-bmc-002.md) |
| 7 | a bounded `CHOOSE`, which Apalache encodes as a nondeterministic symbolic choice | [choose-multiple-witnesses](choose-multiple-witnesses.md) |
| 6 | an invariant that unites a finite set with `Int` or `Nat` | [`apalache-bmc-016`](../findings/apalache-bmc/apalache-bmc-016.md) |

Six of the eight empty-domain function sets are empty by construction, for
example `[{x \in S : FALSE} -> {}]`. The other two are empty only in the
reachable states -- one domain is a set map over a variable that `Init` sets to
`{}` and `Next` leaves unchanged -- and were confirmed by reading the module
rather than by folding the expression.

The last group is new. `S \union Nat` and `S \union Int` evaluate to `S`, with
no warning, so membership, equality, `Cardinality`, `IsFiniteSet` and bounded
quantification over the union all answer as if the infinite operand were empty.
It is wrong in both directions and appears in the corpus that way: four entries
are a TLC counterexample against an Apalache pass, one is the reverse, and one
is a TLC finiteness failure against an Apalache counterexample.
[`apalache-bmc-016`](../findings/apalache-bmc/apalache-bmc-016.md) records it.

Four of the 46 carry a TLC failure detail and are now reachable by signature: a
membership whose right side is not enumerable, reached from the next-state
action instead of the initial predicate
([non-enumerable-initial-assignment](non-enumerable-initial-assignment.md#reached-through-the-next-state-action));
two `IsFiniteSet` operands written as set expressions rather than filters,
`Nat \cap Int` and `{0} \cup Int \ Nat`
([`apalache-bmc-007`](../findings/apalache-bmc/apalache-bmc-007.md)); and one
`Successor state is not completely specified by action Next`, which the IR
comparison confirms is the lambda-`LET` absorbing a conjunct of `Next`, the
next-state analogue of the unassigned-variable symptom
[`apalache-printer-008`](../findings/apalache-printer/apalache-printer-008.md)
already lists. The remaining 42 are deviations in which both checkers completed,
so they store no detail and stay `NEW`, as the corpus8 section explains.

## corpus14 residuals

The triager left 11 of corpus14's 62,487 aggregator deviations (0.02%) as `NEW`.
Each was re-checked by printing the entry's TLA+ source and typed IR with
`fuzztla print --corpus corpus14` and running TLC and Apalache 0.62.2 on them
directly. All 11 reproduce the verdict pair the envelope records, and every one
has a documented cause:

| Count | Cause | Class |
|---:|---|---|
| 4 | `IsFiniteSet` of `Int` or `Nat`, or of a set expression that evaluates to one | [`apalache-bmc-007`](../findings/apalache-bmc/apalache-bmc-007.md) |
| 2 | a bounded `CHOOSE` whose predicate has several witnesses | [choose-multiple-witnesses](choose-multiple-witnesses.md) |
| 2 | a function set with an empty range and a computed empty domain | [`apalache-bmc-017`](../findings/apalache-bmc/apalache-bmc-017.md) |
| 2 | `Nat` or `Int` as the element of a membership test | [infinite-set-as-membership-element](infinite-set-as-membership-element.md) |
| 1 | an invariant that unites a finite set with `Nat` | [`apalache-bmc-016`](../findings/apalache-bmc/apalache-bmc-016.md) |

The `apalache-bmc-017` pair is what the new table row above records. One reaches
the defect from the invariant rather than the initial predicate, which is the
first observation of that direction; the other adds a `LET` whose body is the
literal `{}` to the known list of non-literal empty domains.

The membership pair is the only group that carries a TLC failure detail, and it
is now reachable by signature. Its message,
`Attempted to check if the non-enumerable value`, names the element rather than
the set, so none of the
[finite set containing `Nat`](finite-set-containing-infinite-set.md)
alternatives matched it.

The remaining nine are deviations in which both checkers completed, so they
store no detail and stay `NEW`, as the corpus8 section explains. That is the
shape of this residual: `IsFiniteSet`, `CHOOSE`, the union defect and the
function-set defect are all wrong-answer deviations with no diagnostic on either
side, and no aggregator signature can ever retire them.

## corpus29 residuals

corpus29 was generated with FuzzTLA `bfc3a25`. Its first triage left 3 Apalache
crashes, 46 TLC crashes and 111 aggregator deviations as `NEW`. Each was
re-checked with `fuzztla print --corpus corpus29` and TLC commit `142d0ba`
(tla2tools `1.8.0-20260917.033119-76`) or Apalache 0.62.2 (build `f0dec98`).
With the signatures added since, 1 Apalache crash, 45 TLC crashes and 109
deviations remain `NEW`:

| Count | Stage | Cause | Class |
|---:|---|---|---|
| 42 | TLC crash | temporal formula TLC cannot translate; the four `cannot handle` ones quantify over a state-dependent domain | [tlc-temporal-formula-limits](tlc-temporal-formula-limits.md) |
| 2 | TLC crash | `StackOverflowError` (1005) on a 2,000- and a 4,000-line module | not reduced, see below |
| 1 | TLC crash | `OutOfMemoryError` after an initial-state evaluation error | not reduced, see below |
| 1 | Apalache crash | `SetInRule.powSetIn is not implemented for infinite type`, from `Nat \notin SUBSET (...)` | not reduced; the message is noted in [infinite-set-as-membership-element](infinite-set-as-membership-element.md) |
| 37 | aggregator | TLC pass, Apalache counterexample: an eventuality fails in the initial state | [`tlc-008`](../findings/TLC/tlc-008.md) |
| 22 | aggregator | TLC pass, Apalache counterexample: order-sensitive `ApaFoldSet` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 1 | aggregator | TLC counterexample, Apalache pass: order-sensitive `ApaFoldSet` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 16 | aggregator | TLC counterexample, Apalache pass: `ENABLED` in a `CASE` guard | [`apalache-bmc-019`](../findings/apalache-bmc/apalache-bmc-019.md) |
| 1 | aggregator | TLC pass, Apalache counterexample: `CHOOSE` with several witnesses | [choose-multiple-witnesses](choose-multiple-witnesses.md) |
| 3 | aggregator | TLC pass, Apalache counterexample: `23d225ff`, `34ca0062`, `64f6a67d` | not reduced |
| 29 | aggregator | TLC fail with the `Evaluating action property` wrapper | [function-application-outside-domain](function-application-outside-domain.md#under-a-temporal-property) |

The triage that followed the first run reclassified the other three: the
`ApaFoldSeqLeft` form of
[`apalache-temporal-002`](../findings/apalache-temporal/apalache-temporal-002.md)
(2 crashes), a `%` error inside the invariant that TLC printed without its own
`Error:` prefix ([`tlc-002`](../findings/TLC/tlc-002.md), `5ec18198`), and
`SubSeq` with an upper bound past the end
([subseq-outside-domain](subseq-outside-domain.md), 2 deviations).

The crashes that were not reduced:

- `08a3eb9a` and `2097bfa0` overflowed the stack after the first initial state.
  On a rerun with the default thread stack on another host, TLC reports an
  ordinary evaluation error instead (`CHOOSE` without a witness and a function
  application outside its domain) and exits 75. The overflow depends on the
  stack size, not on the specification alone.
- `8382764e` reports `In applying the function ... which is not in its domain`
  while computing the initial states and then runs out of memory, with a 512 MB
  or a 4 GB heap alike, and exits 255. After the error `ModelChecker` replays
  `Init` with a `CallStackTool` to print the nested expressions. A class
  histogram during the replay shows 400 MB in two `SemanticNode[]` arrays, the
  `CallStack`, and the error surfaces in `CallStack.toString`. A plausible
  mechanism is that `FcnLambdaValue.toString` swallows an exception while it
  formats the message: the `CallStackTool` froze the stack when the exception
  passed, so every later push is kept. A small module that follows this path
  did not reproduce the growth, so the mechanism is unconfirmed. corpus54
  confirmed it, see [`tlc-018`](../findings/TLC/tlc-018.md).

## corpus30 residuals

corpus30 was generated with FuzzTLA `80f63a5` and TLC commit `142d0ba`
(tla2tools `1.8.0-20260917.033119-76`). Its triage left 30 TLC crashes and 83
aggregator deviations as `NEW`; the Apalache crashes all matched the catalog or
were worker timeouts (6,954 of 7,486). Each `NEW` entry was re-checked with
`fuzztla print --corpus corpus30` and the same TLC, or Apalache 0.62.2 (build
`f0dec98`):

| Count | Stage | Cause | Class |
|---:|---|---|---|
| 26 | TLC crash | temporal formula TLC cannot translate: `must be of forms` | [tlc-temporal-formula-limits](tlc-temporal-formula-limits.md) |
| 2 | TLC crash | temporal formula TLC cannot translate: `cannot handle` | [tlc-temporal-formula-limits](tlc-temporal-formula-limits.md) |
| 2 | TLC crash | `StackOverflowError` (1005) after the initial states; both rerun to ordinary evaluation errors at a 1 MB stack and overflow only at 512 KB or less | stack-size dependent, see below |
| 33 | aggregator | TLC pass, Apalache counterexample: an evaluation error in the initial state exits 0; 16 also mask an initial invariant violation | [`tlc-008`](../findings/TLC/tlc-008.md) |
| 12 | aggregator | TLC pass, Apalache counterexample: order-sensitive `ApaFoldSet` in `Inv` or `Prop` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 1 | aggregator | TLC pass, Apalache counterexample: `IsFiniteSet(Nat)` in `Inv`, `9522bda4` | [`apalache-bmc-007`](../findings/apalache-bmc/apalache-bmc-007.md) |
| 1 | aggregator | TLC pass, Apalache counterexample: `CHOOSE` over `DOMAIN <<...>>` with a vacuous predicate, `a6befd0a` | [choose-multiple-witnesses](choose-multiple-witnesses.md) |
| 13 | aggregator | TLC fail with the `Evaluating action property Prop failed.` wrapper (11 Apalache pass, 2 counterexample) | [function-application-outside-domain](function-application-outside-domain.md#under-a-temporal-property) |
| 2 | aggregator | TLC fail storing a `StackOverflowError` detail; a rerun reports an ordinary evaluation error and exits 75 | stack-size dependent, see the corpus29 section |
| 12 | aggregator | TLC counterexample, Apalache pass: a `CASE` with an `ENABLED` guard and no `OTHER` | [`apalache-bmc-019`](../findings/apalache-bmc/apalache-bmc-019.md) |
| 1 | aggregator | TLC counterexample, Apalache pass: order-sensitive `ApaFoldSet` in `Init`, `f1dcd41c` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 1 | aggregator | TLC counterexample, Apalache pass: a `SUBSET`-valued fold combinator, `05b268ce` | [`apalache-bmc-020`](../findings/apalache-bmc/apalache-bmc-020.md) |
| 6 | aggregator | TLC counterexample, Apalache pass: `ENABLED` in a non-`CASE` position (an `IF` condition, a set-filter predicate, a tuple element) | not reduced; possible variants of [`apalache-bmc-019`](../findings/apalache-bmc/apalache-bmc-019.md) |
| 1 | aggregator | TLC fail, exit 150, `the identifier var1 is either undefined or not an operator` raised while TLC prepares liveness checking, `abb1ffd8` | not reduced |

The 12 `CASE` rows carry the `apalache-bmc-019` shape in the text of the
invariant's operator tree but were not individually reduced. Of the two
`cannot handle` crashes, `6279a66a` adds the state-dependent `identifier var0
is either undefined or not an operator` tail; `9f62c5a3` prints the bare line.

The two `StackOverflowError` crashes are the corpus29 class. With a 1 MB
thread stack, `f36f1791` reports `CHOOSE x \in S: P, but no element of S
satisfied P` and `fa4216c8` reports a function application outside its domain;
both overflow at 512 KB or less. The deepest observed frames are ordinary
expression evaluation, `Tool.evalImpl`/`evalApplImpl` recursion past 1,000
frames, so the producer is expression depth, not a specific operator: a
synthetic invariant of 1,000 nested `(1 + ...)` additions overflows at 512 KB
and passes at 1 MB.

`abb1ffd8` is the one deviation whose detail has a catalog text at a new exit
status: the triager's signature for
`In evaluation, the identifier \w+ is either undefined or not an operator.`
expects exit 75 ([`apalache-printer-008`](../findings/apalache-printer/apalache-printer-008.md)),
and the state-dependent-domain rows of
[tlc-temporal-formula-limits](tlc-temporal-formula-limits.md) are crashes. Its
property is `P ~> FALSE` where `P` reads `var1` inside an `ApaFoldSeqLeft`
lambda; a rerun reports the message with error 2280, which maps to exit status
150.

## corpus31 residuals

corpus31 was generated with FuzzTLA `80f63a5`, the first run that quarantines
candidates against `signatures/all-defects.toml` (3,239 entries in
`00-known-defects`). Its triage left 17 TLC crashes and 42 aggregator deviations
as `NEW`; the Apalache crashes all matched the catalog or were worker timeouts.
Each `NEW` deviation was rerun with FuzzTLA `66a1262`, TLC commit `142d0ba`
(tla2tools `1.8.0-20260917.033119-76`) and Apalache 0.62.2 (build `f0dec98`);
all 42 reproduced their verdicts. No entry needs a new finding or class:

| Count | Stage | Cause | Class |
|---:|---|---|---|
| 17 | TLC crash | temporal formula TLC cannot translate: `must be of forms` | [tlc-temporal-formula-limits](tlc-temporal-formula-limits.md) |
| 31 | aggregator | TLC pass, Apalache counterexample: order-sensitive `ApaFoldSet` in `Inv` or `Prop` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 4 | aggregator | TLC pass, Apalache counterexample: order-sensitive `ApaFoldSet` in `Next` | [order-sensitive-set-fold](order-sensitive-set-fold.md#in-the-next-state-action) |
| 1 | aggregator | TLC pass, Apalache counterexample: order-sensitive `ApaFoldSet` in `Init`, `a6d495e7` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 2 | aggregator | TLC pass, Apalache counterexample: an evaluation error in the initial state exits 0; `611e21df` also masks an initial invariant violation | [`tlc-008`](../findings/TLC/tlc-008.md) |
| 1 | aggregator | TLC pass, Apalache counterexample: `CHOOSE` in `Next` with several witnesses, `2af3949d` | [choose-multiple-witnesses](choose-multiple-witnesses.md) |
| 3 | aggregator | TLC counterexample, Apalache pass: order-sensitive `ApaFoldSet` in `Init` (`1dbd8909`), `Inv` (`b8c1da55`) and `Prop` (`fb460876`) | [order-sensitive-set-fold](order-sensitive-set-fold.md) |

The 31 `Inv`/`Prop` folds were rerun but not individually reduced. Every
combinator returns its element argument or a value built only from it, such as
`VariantGetOrElse("Tag0", b, FALSE)`, `<<b>>`, `IF a /= b <=> FALSE THEN a ELSE b`,
or an inner fold seeded with `b`. In `b489b9be` the combinator is
`CHOOSE r \in R : b`: TLC never evaluates the no-witness case `b = FALSE`, because
the combinator ignores its accumulator and TLC passes arguments lazily.

In `2af3949d` the only transition quantifies over
`CHOOSE s \in {{}, {"1"}, {"1", "2"}} : var0`. TLC picks `{}`, so the transition
is disabled and `Inv == var0` holds; Apalache picks a non-empty set and reaches
`var0 = FALSE` in state 1.

`fb460876` nests an `ApaFoldSeqLeft` whose combinator returns its accumulator in
an `ApaFoldSet` combinator, so the set fold returns its last element. An MWE with
`Init == flag = ApaFoldSet(L8, FALSE, {TRUE, FALSE})` confirms TLC computes `TRUE`
and Apalache `FALSE`; the property `<>fold ~> FALSE` then fails only in TLC.

## corpus33 residuals

corpus33 quarantined 3,243 candidates in `00-known-defects`. Its triage left 12
TLC crashes and 43 aggregator deviations as `NEW`. Every Apalache crash (67)
matched the catalog or was a worker timeout (38). Each `NEW` deviation was
rerun with FuzzTLA `d4f274c` and TLC commit `142d0ba` (tla2tools
`1.8.0-20260917.033119-76`), with `SPECIFICATION Spec`, `INVARIANT Inv` and
`PROPERTY Prop`. The Apalache verdicts are those recorded by Apalache 0.62.2
(build `f0dec98`). No entry needs a new finding or class:

| Count | Stage | Cause | Class |
|---:|---|---|---|
| 12 | TLC crash | a label directly on `[][A]_v`: `must be of forms` | [`tlc-013`](../findings/TLC/tlc-013.md) |
| 1 | parser fail | set-map body `var0 \in S <=> FALSE` printed without parentheses, `044bf489` | [`apalache-printer-010`](../findings/apalache-printer/apalache-printer-010.md) |
| 37 | aggregator | TLC pass, Apalache counterexample: order-sensitive `ApaFoldSet` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 2 | aggregator | TLC counterexample, Apalache pass: order-sensitive `ApaFoldSet` in `Inv`, `2a9e4c79` and `341992c0` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 1 | aggregator | TLC pass, Apalache counterexample: `Inv` negates `CHOOSE` over `{TRUE, FALSE}` with a predicate true for both, `e89bc48f` | [choose-multiple-witnesses](choose-multiple-witnesses.md) |
| 1 | aggregator | TLC pass, Apalache counterexample: `[](P) => var0` raises `CHOOSE` without a witness and masks an initial invariant violation, exit 0, `a3b8df93` | [`tlc-008`](../findings/TLC/tlc-008.md) |
| 2 | aggregator | TLC fail storing a `StackOverflowError` detail; with a 4 MB stack both report `CHOOSE` without a witness in `Inv` and exit 75, `20a64241` and `30f63219` | stack-size dependent, see the corpus30 section |

On TLC's side, 39 of the 43 deviations rerun to a clean pass. The other two
reproduce their counterexamples with exit 12. The fold combinators were read
but not individually reduced. Most return their element argument, directly or
through an inner fold seeded with it. `341992c0` and `b9f8856f` fold with
`a => b`, and `26b07768` with `<<b>>`. `e89bc48f` also contains folds, but its
combinators produce a constant, so the fold order does not decide its verdict.

`044bf489` is a `bitflip` mutant. SANY rejects it with
`Multiply-defined symbol 'var0'`. With a fresh bound name in place of the state
variable, SANY would read the same text as a filter.

`fuzztla print --corpus corpus33` fails because the corpus configuration
predates the `feature_coverage` rename. `fuzztla print` without `--corpus`
decodes the entries.

## corpus35 residuals

corpus35 quarantined 3,252 candidates in `00-known-defects`. Its triage left 13
TLC crashes, 1 Apalache crash and 36 of the 37,675 aggregator deviations as
`NEW`; the parser reports were empty. Each `NEW` entry was rerun with FuzzTLA
`ef6df80` and TLC commit `142d0ba` (tla2tools `1.8.0-20260917.033119-76`), with
`SPECIFICATION Spec`, `INVARIANT Inv` and `PROPERTY Prop`. The Apalache verdicts
are those recorded by Apalache 0.62.2 (build `f0dec98`). One entry needs a new
finding:

| Count | Stage | Cause | Class |
|---:|---|---|---|
| 13 | TLC crash | a label directly on `[][A]_v`: `must be of forms` | [`tlc-013`](../findings/TLC/tlc-013.md) |
| 1 | Apalache crash | `OutOfMemoryError` in `BoundedChecker` at step 2 on a 1.4 MB IR, `4503a44d` | resource exhaustion, not a tool diagnosis |
| 30 | aggregator | TLC pass, Apalache counterexample: order-sensitive `ApaFoldSet` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 2 | aggregator | TLC counterexample, Apalache pass: order-sensitive `ApaFoldSet`, in `Inv` for `46f201a4` and in `Prop` for `9f739ce8` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 2 | aggregator | TLC pass, Apalache counterexample: `Next` picks with a `CHOOSE` whose predicate is true for both elements, `4bfacb8a` and `9a8c3677` | [choose-multiple-witnesses](choose-multiple-witnesses.md) |
| 1 | aggregator | TLC pass, Apalache counterexample: a function applied outside its domain in an eventuality of the initial state masks an initial invariant violation, exit 0, `e89ad464` | [`tlc-008`](../findings/TLC/tlc-008.md) |
| 1 | aggregator | TLC counterexample, Apalache pass: `Prop == <>(~(FALSE ~> FALSE)) => FALSE`, a valid property, exit 12, `c9e9762e` | new, [`tlc-014`](../findings/TLC/tlc-014.md) |

Every recorded verdict reproduced. 32 of the 36 deviations rerun to a clean
pass, `46f201a4` reports `Invariant Inv is violated by the initial state` with
exit 12, `9f739ce8` a violated temporal property with exit 13, `c9e9762e` a
violated temporal property with exit 12, and `e89ad464` prints its evaluation
error and the masked invariant violation while exiting 0.

The fold combinators were read but not individually reduced; most return their
element argument, directly or through an inner fold seeded with it. In 14 of the
32 the order-sensitive fold occurs only in `Prop`, so the deviation is reached
through the temporal property rather than through the invariant.

The Apalache `OutOfMemoryError` carries no stack: the worker JVM prints
`Terminating due to java.lang.OutOfMemoryError: Java heap space` and exits.
Rerunning the stored IR with the configured 1 GiB heap reproduces it inside
`PASS #13: BoundedChecker`, after 4m35s in the original run, on an input whose
IR is 1.4 MB. corpus34 has one entry of the same kind. Like the 3 worker
timeouts in the same report, it establishes no conformance difference; unlike
them it has no bucket, so it lands in `NEW`.

## corpus36 residuals

corpus36 quarantined 3,258 candidates in `00-known-defects`. Its triage left 9
TLC crashes and 34 of the 37,827 aggregator deviations as `NEW`; the parser
reports were empty, and the 33 Apalache crash outcomes all matched the catalog
or were worker timeouts (5). Each `NEW` entry was rerun with FuzzTLA `3f4ce33`
and TLC commit `142d0ba` (tla2tools `1.8.0-20260917.033119-76`), with
`SPECIFICATION Spec`, `INVARIANT Inv` and `PROPERTY Prop`, and Apalache 0.62.2
(build `f0dec98`). One entry needs a new finding:

| Count | Stage | Cause | Class |
|---:|---|---|---|
| 9 | TLC crash | a label directly on `[][A]_v`: `must be of forms` | [`tlc-013`](../findings/TLC/tlc-013.md) |
| 25 | aggregator | TLC pass, Apalache counterexample: order-sensitive `ApaFoldSet` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 2 | aggregator | TLC counterexample, Apalache pass: order-sensitive `ApaFoldSet` in `Prop`, `3953dd8f` and `b87f6eae` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 4 | aggregator | TLC pass, Apalache counterexample: an out-of-bounds tuple index under a labeled or negated `[]` exits 0, `216d4b2e`, `68ea3716`, `a6d4f140` and `e2ea7704` | [`tlc-008`](../findings/TLC/tlc-008.md) |
| 2 | aggregator | TLC pass, Apalache counterexample: a `CHOOSE` in `Inv` whose predicate is true for every element, `050ed260` and `91f493fb` | [choose-multiple-witnesses](choose-multiple-witnesses.md) |
| 1 | aggregator | TLC counterexample, Apalache pass: `\E p \in ApaFoldSet(...)` over a constant, function-set-valued fold keeps the transition disabled, `eebf3287` | new, [`apalache-bmc-021`](../findings/apalache-bmc/apalache-bmc-021.md) |

Every recorded verdict reproduced. 31 of the 34 deviations rerun to a clean
pass, `3953dd8f` and `b87f6eae` report a violated temporal property with exit
13, and `eebf3287` reports `Invariant Inv is violated` with exit 12. The four
`tlc-008` entries exit 0 after printing `Attempted to access index 0 of tuple`;
none of them also masks an invariant violation.

The nine TLC crashes are one shape, `label :: [][A]_v`, the row that corpus32,
corpus33 and corpus35 also contributed. Five of the nine wrap a constant action,
`label :: [][FALSE]_FALSE`.

The fold combinators of the 27 order-sensitive entries were read but not
individually reduced; all return their element argument, directly or wrapped in
a one-element tuple, a record field, a singleton function application or a
`CASE`. `eebf3287` also carries a fold, but its combinator ignores both
parameters, so the fold is order-insensitive and the deviation is the new
encoding defect rather than this class.

TLC2 prints its run date as its `Version`, not a build stamp, so the corpus's
stacktraces do not identify the tla2tools snapshot. The workflow shades
tla2tools into `fuzztla.jar`, with no Maven metadata for it; the 862 shaded
`tlc2`, `tla2sany`, `util` and `pcal` entries are byte-identical to
`1.8.0-20260917.033119-76`, which fixes the TLC commit above. The two extra
entries are FuzzTLA's `Apalache.tla` and `Variants.tla`.

## corpus40 residuals

corpus40 quarantined 3,258 candidates in `00-known-defects`. Its triage left 10
TLC crashes and 31 of the 40,069 aggregator deviations as `NEW`; the parser
reports were empty, and the 31 Apalache crash outcomes all matched the catalog
or were worker timeouts (7). Each `NEW` entry was rerun with FuzzTLA `56933a3`
and TLC commit `142d0ba` (tla2tools `1.8.0-20260917.033119-76`), with
`SPECIFICATION Spec`, `INVARIANT Inv` and `PROPERTY Prop`. Apalache 0.62.2
(build `f0dec98`) was rerun on `cadd3b01`, `6f624d7f` and `e6a186ec`; the other
Apalache verdicts are the recorded ones. One entry needs a new finding:

| Count | Stage | Cause | Class |
|---:|---|---|---|
| 10 | TLC crash | a label directly on `[][A]_v`: `must be of forms` | [`tlc-013`](../findings/TLC/tlc-013.md) |
| 20 | aggregator | TLC pass, Apalache counterexample: order-sensitive `ApaFoldSet` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 2 | aggregator | TLC counterexample, Apalache pass: order-sensitive `ApaFoldSet`, in `Inv` for `5e7948ee` and in `Prop` for `52f42327` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 4 | aggregator | TLC pass, Apalache counterexample: a `CHOOSE` whose predicate is true for several elements, in a `Next` guard for `8c2d5e43` and `a848f8da`, in `Prop` for `ba47e906` and `e6a186ec` | [choose-multiple-witnesses](choose-multiple-witnesses.md) |
| 2 | aggregator | TLC pass, Apalache counterexample: an evaluation error in an eventuality of the initial state masks an initial invariant violation, exit 0, `319127dc` and `9d2522df` | [`tlc-008`](../findings/TLC/tlc-008.md) |
| 1 | aggregator | TLC pass, Apalache counterexample: a fold combinator `CASE var0 -> FALSE [] TRUE -> var0` in `Prop` with both guards true, `cadd3b01` | [case-multiple-true-guards](case-multiple-true-guards.md) |
| 1 | aggregator | TLC counterexample, Apalache pass: `\E p \in ApaFoldSet(...)` over a function-set-valued fold keeps the transition disabled, `6f624d7f` | [`apalache-bmc-021`](../findings/apalache-bmc/apalache-bmc-021.md) |
| 1 | aggregator | TLC fail, Apalache counterexample: `step` reported undefined in a `~>` property whose fold combinator computes `parameter10 * step`, error 2280, `db6bd5b4` | new, [`tlc-015`](../findings/TLC/tlc-015.md) |

Every recorded TLC verdict reproduced. 25 of the 31 deviations rerun to a clean
pass; `319127dc` and `9d2522df` print their evaluation error and
`Invariant Inv is violated by the initial state` and still exit 0.
`5e7948ee` reports the initial invariant violation with error 2107,
`52f42327` a violated temporal property with error 2116, `6f624d7f`
`Invariant Inv is violated` with error 2110, and `db6bd5b4` fails with error
2280.

The ten TLC crashes are the `label :: [][A]_v` row of corpus32 to corpus36.
Seven have the subscript `FALSE`, such as `label3 :: [][FALSE]_FALSE` in
`a57df571`; `72b2a90b` and `cc5b2792` have `var0`, and `70aeb893` an
`ApaFoldSeqLeft`.

The fold combinators of the 22 order-sensitive entries were read but not
individually reduced. All return their element argument, directly, through an
inner fold seeded with it, through `EXCEPT ![step] = p`, or through an `IF`
whose condition is constant `FALSE` in context. `cadd3b01` and `9d2522df` fold
only over sequences, and their deviations have the causes in the table.
`e6a186ec` has an order-insensitive fold under an unused `LET` in `Inv`.

`db6bd5b4` is the corpus30 `abb1ffd8` diagnostic, which that section left
unreduced. It reduces to a `RECURSIVE` operator whose operator argument
multiplies a state variable. The `Naturals.tla` stub `a*b == TRUE` makes that
argument constant-level for SANY, and TLC's liveness translation does not look
inside operator arguments when it recomputes the level; `tlc-015` gives the
reproduction and the code path.

## corpus41 residuals

corpus41 quarantined 3,343 candidates in `00-known-defects`. Its triage left 22
TLC crashes and 67 of the 60,471 aggregator deviations as `NEW`; the parser
report was empty, and the 146 Apalache crash outcomes all matched the catalog
or were worker timeouts (98). Each `NEW` entry was rerun with FuzzTLA `af10a91`
and TLC commit `142d0ba` (tla2tools `1.8.0-20260917.033119-76`, shaded into
`fuzztla.jar`), with `SPECIFICATION Spec`, `INVARIANT Inv` and `PROPERTY Prop`.
Apalache 0.62.2 (build `f0dec98`) was rerun on `01ef2cc4`; the other Apalache
verdicts are the recorded ones. No entry needs a new finding:

| Count | Stage | Cause | Class |
|---:|---|---|---|
| 20 | TLC crash | a label directly on `[][A]_v`: `must be of forms` | [`tlc-013`](../findings/TLC/tlc-013.md) |
| 2 | TLC crash | `StackOverflowError` (1005) in the recursive `ApaFoldSeqLeft` of `Apalache.tla` over an exponentially growing sequence; with a 4 MB stack the run exhausts the heap in `Sequences.Concat` | resource limit, see below |
| 56 | aggregator | TLC pass, Apalache counterexample: order-sensitive `ApaFoldSet` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 3 | aggregator | TLC counterexample, Apalache pass: order-sensitive `ApaFoldSet`, in `Inv` for `40498b3a` and `79d122aa` and in `Prop` for `8ebe61e4` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 3 | aggregator | TLC pass, Apalache counterexample: an evaluation error in the initial state exits 0; `06c8d6ea` and `cbbcda02` negate a `[]` property through `=>` and also mask an initial invariant violation, `d5483d29` has a labeled `[]` | [`tlc-008`](../findings/TLC/tlc-008.md) |
| 2 | aggregator | TLC pass, Apalache counterexample: a `CHOOSE` whose predicate is true for several elements, in `Inv` for `240770dd` and in a `Next` guard for `4f23e165` | [choose-multiple-witnesses](choose-multiple-witnesses.md) |
| 1 | aggregator | TLC pass, Apalache counterexample: `Inv == ~(CASE var0 -> FALSE [] TRUE -> var0)` with both guards true at `var0 = TRUE`, `01ef2cc4` | [case-multiple-true-guards](case-multiple-true-guards.md) |
| 1 | aggregator | TLC counterexample, Apalache pass: `\E p \in ApaFoldSet(...)` over a function-set-valued fold keeps the transition disabled, `8dd6ee9e` | [`apalache-bmc-021`](../findings/apalache-bmc/apalache-bmc-021.md) |
| 1 | aggregator | TLC fail, Apalache counterexample: `Attempted to construct a set with too many elements (>1000000)` for a `CHOOSE` without a witness over a finite function set, `e2c03d31` | [choose-without-witness](choose-without-witness.md), see below |

Every recorded TLC verdict reproduced. The 59 order-sensitive entries were
confirmed by rerunning TLC with a local `Apalache.tla` whose `ApaFoldSet`
applies the combinator in the reverse order,
`__Op(ApaFoldSet(__Op, __v, __T), __w)`. All 59 change their TLC verdict. 56
move to Apalache's verdict: the three TLC counterexamples pass, and the others
report a violation, `The invariant of Inv is equal to FALSE` or `The property
of Prop is equal to FALSE`. `297eb9e9`, `5766e077` and `de888de8` reach an
evaluation error instead. The other eight deviations keep their TLC verdict
under the reversed fold and have the causes in the table.

The 20 TLC crashes with error 2214 are the `label :: [][A]_v` row of corpus32
to corpus40. Fourteen have the subscript `FALSE`, such as
`label3 :: [][(FALSE <=> FALSE)]_FALSE` in `8508b195`; four have `var0`, and
`16c1aa75` and `52ce1b0d` a function and a record constructor.

`d5483d29` is the labeled `[]` case of `tlc-008`: its property
`label10 :: [](CASE <<TRUE, FALSE>>[step] -> FALSE)` fails on index 0 in the
initial state and TLC exits 0. In a reduced module,
`lbl :: [](<<TRUE, FALSE>>[x] = TRUE)` exits 0, and the same property without
the label exits 12 on the initial invariant violation.

The two `StackOverflowError` crashes, `0c11b981` and `b933c6f6`, render to the
same specification. Its `Next` folds `var1` with a combinator that doubles its
accumulator, so the length of `var1` grows exponentially with the step. With
the 1 MB default stack TLC overflows in the recursive `ApaFoldSeqLeft`; with 4
MB or 64 MB it fails with `Java heap space` in `Sequences.Concat`, exit 75. The
producer is the specification's value size, not a TLC defect.

`e2c03d31` evaluates `CHOOSE b \in [[S -> T] -> {1, 2, 3}] : acc` with
`|[S -> T]| = 27`, so the bound has 3^27 elements, and the fold's accumulator
`acc` is `FALSE`. TLC stops at its enumeration limit before evaluating the
predicate. With `S` reduced to one element, TLC reports `CHOOSE x \in S: P, but
no element of S satisfied P` and exits 75, the choose-without-witness class.
The conformance documents describe the enumeration limit only for infinite
sets; the triager has no signature for it on a finite set.

## corpus42 residuals

corpus42 quarantined 3,295 candidates in `00-known-defects`. Its triage left 12
of the 139 TLC crashes and 62 of the 40,567 aggregator deviations as `NEW`; the
parser report was empty, and the 61 Apalache crash outcomes all matched the
catalog or were worker timeouts (30). Each `NEW` entry was rendered with FuzzTLA
`a13a4d1` and rerun with TLC commit `142d0ba` (tla2tools
`1.8.0-20260917.033119-76`), with `SPECIFICATION Spec`, `INVARIANT Inv` and
`PROPERTY Prop`. The Apalache 0.62.2 verdicts are the recorded ones. No entry
needs a new finding:

| Count | Stage | Cause | Class |
|---:|---|---|---|
| 11 | TLC crash | a label directly on `[][A]_v`: `must be of forms` | [`tlc-013`](../findings/TLC/tlc-013.md) |
| 1 | TLC crash | `CHOOSE` without a witness escapes as error 1000 while TLC fingerprints the initial state, `3e2b8922` | [`tlc-001`](../findings/TLC/tlc-001.md), see below |
| 53 | aggregator | TLC pass, Apalache counterexample: order-sensitive `ApaFoldSet` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 6 | aggregator | TLC counterexample, Apalache pass: order-sensitive `ApaFoldSet` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 2 | aggregator | TLC pass, Apalache counterexample: a `CHOOSE` whose predicate is true for several elements, in `Inv` for `8cd1b7d5` and in a `Next` guard for `03ab4962` | [choose-multiple-witnesses](choose-multiple-witnesses.md) |
| 1 | aggregator | TLC pass, Apalache counterexample: `Prop == ~[](...)` fails on a function application outside the domain in the initial state; TLC prints the initial `Inv` violation and exits 0, `db7bc163` | [`tlc-008`](../findings/TLC/tlc-008.md) |

Every recorded TLC verdict reproduced. The 59 order-sensitive entries were
confirmed as in corpus41, with a local `Apalache.tla` whose `ApaFoldSet`
applies the combinator in the reverse order. All 59 change their TLC verdict.
The six TLC counterexamples: five pass, and `dadcbb0b` reaches an unmatched
`CASE`. Of the 53 TLC passes, 52 report a violation of `Inv` or `Prop`, and
`2c526202` reaches a `CHOOSE` without a witness. The three other deviations
contain no `ApaFoldSet`, keep their TLC verdict under the reversed fold and
have the causes in the table.

The eleven error-2214 crashes are the `label :: [][A]_v` row of corpus32 to
corpus41, for example `label6 :: [][FALSE]_var0` in `1a74aa18`.

`3e2b8922` is a new surfacing of `tlc-001`, not a new defect. Its `Init`
assigns `var0` a set whose first element is a record field holding
`Variant("Tag0", <<ApaFoldSeqLeft(L, FALSE, ...)>>)`, where `L` evaluates
`CHOOSE b \in {1, 2, 3}: acc` with the accumulator `FALSE`. `Variant` is a
function constructor, which TLC keeps as a lazy `FcnLambdaValue`. It reduces to

```tla
Init == x = { <<[t \in {1} |-> CHOOSE i \in {1}: FALSE]>>[1], [t \in {1} |-> TRUE] }
```

which exits 255 with `The exception was a java.lang.RuntimeException` and the
`CHOOSE` message. With `-debug`, the error is raised in
`FcnLambdaValue.toFcnRcd`, called from `FcnRcdValue.compareTo` while
`SetEnumValue.normalize` sorts the set for `TLCStateMut.fingerPrint` in
`ModelChecker$DoInitFunctor.addElement`. The `tlc-001` reproduction takes the
same path through `UnionValue.fingerPrint` and a lazy `SetPredValue`: an
evaluation error in a lazy value forced by fingerprinting escapes the evaluator's
error classification. Replacing the `CHOOSE` with `<<5>>[2]` gives the same
wrapper with an out-of-bounds message; without the second function in the set,
or without the tuple around the first, TLC reports the ordinary error and exits
75. The `tlc-001` signature matches only the function-domain message, so the
triager leaves this entry `NEW`.

## corpus43 residuals

corpus43 is the first corpus that applies Community Modules operators
(CommunityModules release `202609120237`, commit `9aae8ea`), linked with
`link = "instance"` as described in the
[community-modules manual](../docs/manual/community-modules.md). It quarantined
3,069 candidates in `00-known-defects`. Its triage left 58 of the 248 TLC
crashes, 54 of the 472 Apalache crash outcomes and 938 of the 41,895 aggregator
deviations as `NEW`; the parser report was empty, and the other Apalache crash
outcomes matched the catalog or were worker timeouts (353). The `NEW` TLC
crashes were classified from their stored transcripts. The rerun entries were
rendered with FuzzTLA `a13a4d1` and checked with TLC commit `142d0ba`
(tla2tools `1.8.0-20260917.033119-76`) and `CommunityModules.jar` on the class
path, with `SPECIFICATION Spec`, `INVARIANT Inv` and `PROPERTY Prop`. Apalache
0.62.2 (build `f0dec98`) was rerun on `075a7ff4` and `377f54ed`; the other
Apalache verdicts are the recorded ones. Four
entry groups need new findings:

| Count | Stage | Cause | Class |
|---:|---|---|---|
| 39 | TLC crash | `IsInjective` override rejects a record or an unevaluated function constructor, error 2283 | [`tlc-016`](../findings/TLC/tlc-016.md), exit 255 as in [`tlc-002`](../findings/TLC/tlc-002.md) |
| 10 | TLC crash | a label directly on `[][A]_v`: `must be of forms` | [`tlc-013`](../findings/TLC/tlc-013.md) |
| 7 | TLC crash | `LongestCommonPrefix({})`, error 2283 | [choose-without-witness](choose-without-witness.md), exit 255 as in `tlc-002` |
| 1 | TLC crash | `AntiFunction` of a non-injective function in a temporal property, error 2154, `3914df96` | [`tlc-017`](../findings/TLC/tlc-017.md), exit 255 as in `tlc-002` |
| 1 | TLC crash | `SumBag` of a function with multiplicity 0 under `[][...]_FALSE`, error 2176, `932e82c8` | [bag-nonpositive-multiplicity](bag-nonpositive-multiplicity.md), exit 255 as in `tlc-002` |
| 54 | Apalache crash | `OutOfMemoryError: Java heap space` at 1 GB, no stack trace | [`apalache-performance-001`](../findings/apalache-performance/apalache-performance-001.md), see below |
| 427 | aggregator | TLC fail: `AntiFunction` of a non-injective function; Apalache counterexample (223) or pass (204) | [`tlc-017`](../findings/TLC/tlc-017.md) |
| 209 | aggregator | TLC fail: `FoldBag` of a value not in `Nat`, through `SumBag` or `ProductBag`; Apalache counterexample (164) or pass (45) | [bag-nonpositive-multiplicity](bag-nonpositive-multiplicity.md) |
| 173 | aggregator | TLC fail: `IsInjective` rejects its argument; Apalache counterexample (134) or pass (39) | [`tlc-016`](../findings/TLC/tlc-016.md) |
| 59 | aggregator | TLC fail: `LongestCommonPrefix` of `{}`; Apalache counterexample (49) or pass (10) | [choose-without-witness](choose-without-witness.md) |
| 35 | aggregator | TLC pass and Apalache counterexample (22), or the reverse (13): the order of `SetToSeq` | [order-sensitive-set-fold](order-sensitive-set-fold.md), see below |
| 25 | aggregator | TLC pass and Apalache counterexample (21), or the reverse (4): order-sensitive `ApaFoldSet` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 5 | aggregator | TLC pass, Apalache counterexample: a `CHOOSE` with several witnesses, `4c1fe437`, `6d4a9f23`, `be938c32`, `e3faf71f` and `f2edbd22` | [choose-multiple-witnesses](choose-multiple-witnesses.md) |
| 2 | aggregator | `IndexFirstSubSeq(<<>>, t)` is 1 in TLC and 0 in Apalache, `0081cf2a` and `e06e2dbe` | [`apalache-rewiring-001`](../findings/apalache-rewiring/apalache-rewiring-001.md) |
| 2 | aggregator | TLC pass, Apalache counterexample: an evaluation error in the initial state exits 0, under `<>` in `faa6c649` and under nested `[]` in `ffc934bc` | [`tlc-008`](../findings/TLC/tlc-008.md) |
| 1 | aggregator | TLC counterexample, Apalache pass: `Prop == CASE var0 -> FALSE [] IsFiniteSet(...) -> var0` with both guards true, `22c43654` | [case-multiple-true-guards](case-multiple-true-guards.md) |

The four error-message groups of the aggregator are identified by TLC's stored
diagnostic line: `The value` for `AntiFunction`, which is the line after the
override wrapper, and the `IsInjective`, `LongestCommonPrefix` and `FoldBag`
messages. Four `AntiFunction` entries (`0051805f`, `012c6491`, `02a570ec`,
`01433fbe`) and two `FoldBag` entries (`01a17416`, `05e43a7e`) were rerun, and
of the TLC crashes `177b83d4`, the source of the `tlc-016` reduction. The TLC
crashes report the same messages as the aggregator entries
but exit 255, because the error constants 2283
(`TLC_MODULE_ONE_ARGUMENT_ERROR`), 2154 (`TLC_MODULE_VALUE_JAVA_METHOD_OVERRIDE`)
and 2176 (`TLC_MODULE_APPLYING_TO_WRONG_VALUE`) are unmapped, the `tlc-002`
defect; `tlc-002` now lists them. `LongestCommonPrefix` is
defined as a `CHOOSE` over `CommonPrefixes(S)`, which is empty for `S = {}`;
Apalache evaluates the same definition. The ten error-2214 crashes are the
`label :: [][A]_v` row of corpus32 to corpus42.

All 70 pass/counterexample deviations were rerun, and the recorded TLC verdict
reproduced for 68. The two others are the `tlc-008` entries, for which the
rerun prints the evaluation error that the recorded pass hides. Each entry was
then rerun twice more: with `ApaFoldSet` applying the combinator in reverse
order, as in corpus41, and with the `SetToSeq` alias of the specification
replaced by `Reverse(SetToSeq(...))`. The reversed fold changes the TLC
verdict of the 25 fold entries: 23 move to Apalache's verdict, and `4b2090cb`
and `772a075a` reach a `CHOOSE` without a witness. The reversed sequence
changes the verdict of 35 of the 37 entries that apply `SetToSeq`: 33 move to
Apalache's verdict and 2 reach an evaluation error. Apalache defines `SetToSeq`
as `__ApalacheFoldSet` with `Append`, so the order of the sequence is the
order of the fold, while TLC's Java override returns one fixed order. The two
other `SetToSeq` entries also apply `IndexFirstSubSeq` to `<<>>` and keep their
verdict under both reversals; they are the `apalache-rewiring-001` rows.

A bag with a non-positive multiplicity is a new class, documented in
[bag-nonpositive-multiplicity](bag-nonpositive-multiplicity.md). The generator types a bag as `a -> Int`, so a multiplicity can be 0 or
negative, and the rerun entries have multiplicity 0, as in
`SumBag([x \in {1, 2, 3} |-> step])` with `step = 0` (`932e82c8`). Such a
function is not a bag. The Community Modules definition of `FoldBag` then
applies `pow[B[x]]` outside the domain `Nat \ {0}` of `pow`, so TLC's error
follows the definition. Its message, `which is not an element of Nat: 0 (in:
1:>0)`, names the wrong set. Apalache rewires `SumBag(B)` as the sum of
`y * B[y]` and `ProductBag(B)` as the product of `y ^ B[y]`, which are defined
for every multiplicity.

The 54 Apalache crashes share heavy use of `SubSeq` and `\o`, which the
rewired `SequencesExt` operators produce: 94% and 93% of them against 31% and
22% of the other entries past the parser. `075a7ff4` runs out of heap memory in
a fresh JVM with `-Xmx1g`, so the crash is not caused by state accumulated in
the worker. The smallest entry, `377f54ed`, reduces to
`LongestCommonPrefix(SubSeqs(<<1, 2, 3>>))`, which is the reproduction of
`apalache-performance-001`. 20 of the 54 entries apply `LongestCommonPrefix`;
the other 34 were not reduced.

The triager now classifies the four error-message groups and their TLC
crashes: `IsInjective` as `tlc-016`, `AntiFunction` as `tlc-017`,
`LongestCommonPrefix({})` as choose-without-witness (crashes as `tlc-002`), and
`FoldBag` as bag-nonpositive-multiplicity (crashes as `tlc-002`). Rerun on
corpus43, it leaves 10 TLC crashes (the `tlc-013` labels), the 54 Apalache
out-of-memory exits, which print no stack trace to match, and the 70
pass/counterexample deviations as `NEW`.

## corpus44 residuals

corpus44 repeats the corpus43 configuration with Community Modules operators
and the recall-first `signatures/all-defects.toml`, which quarantined 3,629
candidates in `00-known-defects`. Its triage left 10 of the 168 TLC crashes, 2
of the 144 Apalache crash outcomes and 77 of the 39,853 aggregator deviations
as `NEW`. The parser report was empty, and the other Apalache crash outcomes
matched the catalog or were worker timeouts (78). Every `NEW` entry was
rendered with FuzzTLA `91871fd`. The aggregator entries were rerun with TLC
commit `142d0ba` (tla2tools `1.8.0-20260917.033119-76`) and
`CommunityModules.jar` (commit `9aae8ea`) on the class path, with
`SPECIFICATION Spec`, `INVARIANT Inv`, and `PROPERTY Prop` unless `Prop` is
`TRUE`. Apalache 0.62.2 (build `f0dec98`) was rerun on the crashes and on
`41ca4840`. Two entry groups need new findings:

| Count | Stage | Cause | Class |
|---:|---|---|---|
| 10 | TLC crash | a label directly on `[][A]_v`: `must be of forms` | [`tlc-013`](../findings/TLC/tlc-013.md) |
| 2 | Apalache crash | `OutOfMemoryError: Java heap space` at 1 GB, no stack trace, `041ad8a7` and `ed052a2b` | not reduced, see below |
| 41 | aggregator | TLC pass and Apalache counterexample (36), or the reverse (5): the order of `SetToSeq` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 25 | aggregator | TLC pass and Apalache counterexample (24), or the reverse (1): order-sensitive `ApaFoldSet` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 3 | aggregator | the other order reaches an undefined expression: `Head(<<>>)` through `SetToSeq` in `ea69bae0`, an unmatched `CASE` through `SetToSeq` in `c860a666`, a `CHOOSE` without a witness through `ApaFoldSet` in `e3f84a75` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 3 | aggregator | TLC pass, Apalache counterexample: a `CHOOSE` with several witnesses, `b5623fe7`, and through `Inverse` in `3889be64` and `f06cd79a` | [choose-multiple-witnesses](choose-multiple-witnesses.md) |
| 3 | aggregator | TLC counterexample, Apalache pass: `ExistsSurjection(S, {})` with `S # {}`, `5ae1c837`, `531d2ddf` and `d6adcdd4` | [`apalache-rewiring-002`](../findings/apalache-rewiring/apalache-rewiring-002.md) |
| 1 | aggregator | TLC counterexample, Apalache pass: `VariantFilter` of a set with a `FALSE` payload and another tag leaves no initial state, `41ca4840` | [`apalache-bmc-022`](../findings/apalache-bmc/apalache-bmc-022.md) |
| 1 | aggregator | TLC pass, Apalache counterexample: `SeqMod(_, 0)` on the left of `~>` in the initial state exits 0, `c7308e5a` | [`tlc-008`](../findings/TLC/tlc-008.md) |

All 77 aggregator deviations are pass/counterexample pairs. Each was rerun
three times: as recorded, with `ApaFoldSet` applying the combinator in reverse
order, and with the `SetToSeq` alias replaced by `Reverse(SetToSeq(...))`, as
for corpus43. The recorded TLC verdict reproduced for 76 entries. The
exception is `c7308e5a`, whose rerun prints the modulo error that the recorded
pass hides, which is the `tlc-008` defect. A reversal moves 66 entries to
Apalache's verdict, where TLC's `The invariant of Inv is equal to FALSE` and
`The property of Prop is equal to FALSE` count as counterexamples. In 3 more
entries, a reversal reaches an evaluation error at the operation named in
the table. For these entries, Apalache's order reaches the same undefined
expression. The three `CHOOSE` rows were classified by inspection: in
`b5623fe7`, the predicate of `CHOOSE` is the state variable `var0`, and in the
other two `Inverse(f, S, T)` is applied where `f` is not injective or misses
`T`, so every choice satisfies the predicate of the `CHOOSE` in its definition.

The two new findings were reduced by hand. `ExistsSurjection({1, 2, 3}, {})`
is `FALSE` in TLC and `TRUE` in Apalache, which rewires it as
`Cardinality(S) >= Cardinality(T)`. In `41ca4840`, `Init` contains
`var0 \in VariantFilter("Tag3", {Variant("Tag3", FALSE), Variant("Tag2", ...), ...})`
and `var1 = FALSE`, with `Inv == var1`. Apalache's filter encoding asserts both
that the shared `FALSE` cell is in the filtered set and that it is not, so
`Init` has no model and the `--no-deadlock` run passes.

Both Apalache crashes also run out of heap memory in a fresh JVM with
`-Xmx1g` (`041ad8a7` after 169 seconds, `ed052a2b` after 320 seconds in state
3), so the long-lived worker does not cause them. Neither applies
`LongestCommonPrefix`, so they are not the
[`apalache-performance-001`](../findings/apalache-performance/apalache-performance-001.md)
reduction, and they may belong to its 34 unreduced corpus43 entries. In
`041ad8a7`, `Init` alone runs out of memory at `--length=0`. Replacing
subterms of the IR places the cost in a nest of four folds (`ApaFoldSet` and
`ApaFoldSeqLeft`) over sets of functions with set and sequence domains, with a
`Tag18(<<Int -> Int>>)` accumulator. Without the enclosing `Inverse` and
outer fold, the nest checks in about 300 seconds. Without the nest, `Init`
checks in 9 seconds. Replacing the innermost `ReplaceSubSeqAt` call in `Init`
by its literal argument still runs out of memory. Hand-written constant versions of the nest check in seconds, so no
reproduction exists yet. `ed052a2b` was not reduced.

The triager classifies by the failing checker's diagnostic, and the
pass/counterexample pairs have none, so it still leaves the 77 aggregator
deviations as `NEW`, as well as the 10 TLC crashes (the `tlc-013` labels) and
the 2 Apalache out-of-memory exits. `all-defects.toml` now has the signatures
`community-exists-surjection` and `variant-filter`, which quarantine future
candidates that apply `ExistsSurjection` or `VariantFilter`.

## corpus46 residuals

corpus46 repeats the corpus44 configuration unchanged.
`00-known-defects` quarantined 3,671 candidates, and none of them records
`community-exists-surjection` or `variant-filter`. Since 12 of the `NEW`
aggregator entries apply `ExistsSurjection` and 10 apply `VariantFilter`, the run
most likely read a signature database older than `eda9f1a`. Triage left 8 of the
154 TLC crashes, 5 of the 131 Apalache crash outcomes and 87 of the 39,639
aggregator deviations as `NEW`. The parser report was empty. The other Apalache
crash outcomes matched the catalog or were worker timeouts (69). No entry needs
a new finding or conformance report.

Every `NEW` entry was rendered with FuzzTLA `f08b942` plus the working-tree
changes later committed as `e2fc51b`. The aggregator entries were rerun with TLC
commit `142d0ba` (tla2tools `1.8.0-20260917.033119-76`) and
`CommunityModules.jar` (commit `9aae8ea`) as for corpus44. Apalache 0.62.2 (build
`f0dec98`) was rerun on the stack overflow and on the `CHOOSE` entry
`a6f3fea4`.

| Count | Stage | Cause | Class |
|---:|---|---|---|
| 8 | TLC crash | a label directly on `[][A]_v`: `must be of forms` | [`tlc-013`](../findings/TLC/tlc-013.md) |
| 1 | Apalache crash | `StackOverflowError` in `BoundedChecker` under `ConstSimplifierForSmt`, `fd8ffc38` | [`apalache-builder-001`](../findings/apalache-builder/apalache-builder-001.md) |
| 4 | Apalache crash | `OutOfMemoryError: Java heap space` at 1 GB, no stack trace, `4342c4b0`, `4bf3be79`, `8cf6140f` and `ad7f8560` | not reduced, see below |
| 24 | aggregator | TLC pass and Apalache counterexample (18), or the reverse (6, each a `~>` property): order-sensitive `ApaFoldSet` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 46 | aggregator | TLC pass and Apalache counterexample (36), or the reverse (10): the order of `SetToSeq` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 4 | aggregator | the other order reaches an undefined expression: `Head(<<>>)` through `ApaFoldSet` in `c9f4326c`, a `CHOOSE` without a witness through `SetToSeq` in `76094df9`, a function applied outside its domain through `SetToSeq` in `aa6beb02` and `fe0bac6c` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 1 | aggregator | TLC counterexample, Apalache pass: `SetToSeq({step, 1, step})` fails at `step = 2` in TLC's order and at `step = 0` in the reverse order, `128e5fba` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 4 | aggregator | TLC pass, Apalache counterexample: a `CHOOSE` with several witnesses, `0e9a5fe1`, `310444ca`, `a6f3fea4` and `edd23c19` | [choose-multiple-witnesses](choose-multiple-witnesses.md) |
| 3 | aggregator | TLC pass, Apalache counterexample: `Inverse` of the constant function `[x \in {TRUE, FALSE} \|-> FALSE]`, `3dba77b2`, `83040138` and `f3f1facc` | [choose-multiple-witnesses](choose-multiple-witnesses.md) |
| 5 | aggregator | TLC counterexample, Apalache pass: `ExistsSurjection(S, var0)` with `var0 = {}` in the TLC trace, `2a825460`, `60218500`, `7433d6e0`, `aabfade6` and `b5470c03` | [`apalache-rewiring-002`](../findings/apalache-rewiring/apalache-rewiring-002.md) |

All 87 aggregator deviations are pass/counterexample pairs: 63 TLC passes with
an Apalache counterexample and 24 the other way round. Each was rerun three
times, as for corpus44: as recorded, with `ApaFoldSet` applying the combinator
in reverse order, and with `Reverse(SetToSeq(...))`. The recorded TLC verdict
reproduced for all 87. A reversal moves 70 entries to Apalache's verdict. TLC's
`The invariant of Inv is equal to FALSE`, `The property of Prop is equal to
FALSE` and `Temporal property Prop was violated` count as counterexamples. For 4
more entries, a reversal reaches the evaluation error named in the table.

In `128e5fba`, neither order agrees with Apalache, which keeps the written
element order: `<<0, 1>>` at `step = 0` and `<<2, 1>>` at `step = 2`. Both
orders satisfy `IsPrefix(RemoveAt(SetToSeq(...), 1), <<1, 2, 3>>)`. The seven
`CHOOSE` rows were classified by inspection. In `0e9a5fe1` and `310444ca`, the
predicate of the `CHOOSE` is the state variable `var0`. In `a6f3fea4`, the
initial-state `Prop` is
`(IF CHOOSE b \in {FALSE, var0, FALSE}: var0 THEN step ELSE 1) > step`, and
Apalache's rerun violates it in its liveness encoding, not in `Inv`. In
`edd23c19`, both `<<TRUE>>` and `<<FALSE>>` satisfy `IsStrictPrefix(<<>>, b)`.
For the three `Inverse` rows, every element of the domain satisfies the
`CHOOSE` in the definition of `Inverse`.

In a fresh JVM, `fd8ffc38` overflows the default 1 MB thread stack and exits
255, while with `-Xss8m` Apalache reports an invariant violation in state 0. The
trace is cut at 1,024 frames. Below `ConstSimplifierForSmt.simplifyShallow`,
which is mapped over the builder `State`, it contains only the
`IndexedStateT.apply` / `Id.bind` chain of `apalache-builder-001`, with no
`typecomp` frame. The triager's `apalache-builder-001` signature now also
accepts a trace that reaches `scalaz.IndexedStateT` frames. The only earlier
crash traces with such frames, corpus40's `16cdb28d` and `2f30e2a6`, are
already `apalache-builder-001`.

The four out-of-memory crashes are dominated by `SequencesExt` slicing, like the
unreduced entries of
[`apalache-performance-001`](../findings/apalache-performance/apalache-performance-001.md).
`4342c4b0` computes `CommonPrefixes(SubSeqs(ReplaceSubSeqAt(...)))` in `Init`, and
`8cf6140f` folds `CommonPrefixes(CommonPrefixes(_))` over a set with `ApaFoldSet`.
`4bf3be79` applies `Inverse`, `Restrict` and `BagRemove`. `ad7f8560` applies
`ReplaceSubSeqAt`, `ReplaceAt`, `Remove` and `FlattenSeq`. None was rerun or
reduced.

## corpus47 residuals

corpus47 repeats the corpus44 configuration and was generated on another
machine. `00-known-defects` quarantined 3,669 candidates, and none of them
records `community-exists-surjection` or `variant-filter`. Since 9 of the `NEW`
aggregator entries apply `ExistsSurjection` and 5 apply `VariantFilter`, the run,
like corpus46, most likely read a signature database older than `eda9f1a`.
Triage left 16 of the 205 TLC crashes, 4 of the 126 Apalache crash outcomes and
110 of the 40,213 aggregator deviations as `NEW`. The parser report was empty.
The other Apalache crash outcomes matched the catalog or were worker timeouts
(64). One entry needs a new conformance report,
[set-map guard over duplicate elements](set-map-product-guard.md).

Every `NEW` entry was rendered with FuzzTLA `d943ec2` plus working-tree changes.
The aggregator entries were rerun with TLC commit `142d0ba` (tla2tools
`1.8.0-20260917.033119-76`) and `CommunityModules.jar` (commit `9aae8ea`), as
for corpus44. Apalache 0.62.2 (build `f0dec98`) was rerun on the reductions of
`f4eead9b`.

| Count | Stage | Cause | Class |
|---:|---|---|---|
| 16 | TLC crash | a label directly on `[][A]_v`: `must be of forms` | [`tlc-013`](../findings/TLC/tlc-013.md) |
| 1 | Apalache crash | `Too many elements to enumerate: 2519424` for a set map that a fold applies to its accumulator, `f4eead9b` | [set-map-product-guard](set-map-product-guard.md) |
| 3 | Apalache crash | `OutOfMemoryError: Java heap space` at 1 GB, no stack trace, `696bf86c`, `717170d2` and `b31946ad` | not reduced |
| 75 | aggregator | TLC pass and Apalache counterexample (68), or the reverse (7): the order of `SetToSeq` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 20 | aggregator | TLC pass and Apalache counterexample (18), or the reverse (2): order-sensitive `ApaFoldSet` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 4 | aggregator | the other order reaches an undefined expression: a `CHOOSE` without a witness through `SetToSeq` in `31e2d52b` and `8048ff34` and through `ApaFoldSet` in `144ece6d`, a function applied outside its domain through `SetToSeq` in `a79961e4` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 4 | aggregator | TLC pass, Apalache counterexample: a `CHOOSE` with several witnesses, `4319c0a6` and `9cef3979`, and through `Inverse` in `bf743091` and `f5ba4213` | [choose-multiple-witnesses](choose-multiple-witnesses.md) |
| 4 | aggregator | `ExistsSurjection(S, {})` with `S # {}`: TLC counterexample and Apalache pass in `3ec3dda3`, `4b2f478b` and `770821e1`; the reverse under `=> var1` with `var1 = FALSE` in `1cdbe12c` | [`apalache-rewiring-002`](../findings/apalache-rewiring/apalache-rewiring-002.md) |
| 3 | aggregator | TLC pass, Apalache counterexample: an evaluation error in the initial state exits 0, under `[](P) => FALSE` in `0f2f227d` and `21ce5187` and in `P ~> FALSE` in `a4f0a4e1` | [`tlc-008`](../findings/TLC/tlc-008.md) |

All 110 aggregator deviations are pass/counterexample pairs: 97 TLC passes
with an Apalache counterexample and 13 the other way round. Each was rerun
three times, as for corpus44: as recorded, with `ApaFoldSet` applying the
combinator in reverse order, and with `Reverse(SetToSeq(...))`. The recorded
TLC verdict reproduced for 107 entries. The exceptions are the three `tlc-008`
entries, whose reruns print the evaluation error that the recorded pass hides;
`TLC.process()` returns 0 for each of them. TLC `142d0ba` still has the defect,
which [tlaplus/tlaplus#1440](https://github.com/tlaplus/tlaplus/pull/1440)
fixes. A reversal moves 95 entries to
Apalache's verdict. For 4 more entries, a reversal reaches the evaluation error
named in the table. Three of the TLC counterexamples, `30eb94e1`, `4b2f478b`
and `f9c6167b`, violate `Prop`, not `Inv`, and reproduce only with
`PROPERTY Prop` in the configuration.

The `CHOOSE` rows were classified by rerunning or by inspection. In `4319c0a6`,
a conjunct of the next-state action is a `CHOOSE` over `{TRUE, FALSE}` whose
predicate reduces to `Front(<<TRUE, FALSE>>)[1]`, which holds for both values. In `9cef3979`, the invariant is
`(CHOOSE b \in ToSet(<<TRUE, FALSE>>): Head(<<TRUE, FALSE>>)) <=> FALSE`.
TLC chooses `FALSE` in both. Replacing the conjunct by `TRUE` in `4319c0a6`, and
restricting the bound set to `{TRUE}` in `9cef3979`, moves TLC to Apalache's
counterexample. `bf743091` and `f5ba4213` apply `Inverse` to a constant
function, so every element of the domain satisfies the `CHOOSE` in its
definition.

`f4eead9b` is the first Apalache crash with `Too many elements to enumerate`.
Its next-state action quantifies over an `ApaFoldSet` whose combinator maps the
accumulator with five more bound variables, 108 combinations per step. Apalache
counts the mapped accumulator by its tuples, 2, 216 and 23,328, and refuses the
third step at 23,328 × 108 = 2,519,424. The accumulator stays equal to its
two-element initial value, and TLC, rerun on the entry, reports no error. The
reduction and the guard are described in
[set-map-product-guard](set-map-product-guard.md). The new `all-defects.toml`
signature `set-map-duplicate-product` matches this shape. It also matches
`68056c1e`, an Apalache worker timeout.

The three out-of-memory crashes were not rerun or reduced. The triager still
leaves the pass/counterexample pairs, the `tlc-013` crashes and the
out-of-memory exits as `NEW`.

## corpus48 residuals

corpus48 repeats the corpus44 configuration. `00-known-defects` quarantined
2,744 candidates, and, as in corpus46 and corpus47, none of them records
`community-exists-surjection` or `variant-filter`, while signatures from
`3f593bd` are recorded. The run therefore read a signature database older than
`eda9f1a`. Current signatures match seven entries outside quarantine:
`variant-filter` matches `2293f827`, `aff95064`, `1ecc92e6`, `5f3ce434` and
`8e117211`, and `community-exists-surjection` matches `50e3dff5` and
`b885fdff`. A match does not mean that the operator caused the outcome. Triage
classified all 8 TLC crashes and 7 of the 13 Apalache crash outcomes. The other
6 Apalache outcomes are worker timeouts. It left 13 of the 4,915 aggregator
deviations as `NEW`. The parser report was empty. No entry needs a new finding
or conformance report.

Every entry was rendered with FuzzTLA `267741a`. The Apalache crashes and
timeouts were rerun with Apalache 0.62.2 (build `f0dec98`), and `a1bd3093` with
TLC commit `142d0ba` (tla2tools `1.8.0-20260917.033119-76`) and
`CommunityModules.jar` (commit `9aae8ea`).

| Count | Stage | Cause | Class |
|---:|---|---|---|
| 4 | TLC crash | `Head` of a computed empty sequence, `1348b79b`, `18306416`, `1ecc92e6` and `246622d6` | [head-of-empty-sequence](head-of-empty-sequence.md), exit 255 as in [`tlc-002`](../findings/TLC/tlc-002.md) |
| 4 | TLC crash | `SubSeq` outside the domain, directly in `5f3ce434`, `8e117211` and `f28166ea`, and through `ReplaceSubSeqAt` in `3d46811c` | [subseq-outside-domain](subseq-outside-domain.md), exit 255 as in [`tlc-002`](../findings/TLC/tlc-002.md) |
| 4 | Apalache crash | `Do not know how pick an element` from a `FinFunSet`: a function set is the first element of a set enumeration, `28b1c06a`, `3e359e93`, `57dd40f2` and `955aa98f` | [`apalache-bmc-006`](../findings/apalache-bmc/apalache-bmc-006.md#function-sets) |
| 1 | Apalache crash | `Unexpected equality test` from `[f EXCEPT ![[S -> T]] = e]`, `2bc7df5d` | [`apalache-bmc-003`](../findings/apalache-bmc/apalache-bmc-003.md) |
| 2 | Apalache crash | `Trying to expand a set of functions`: a filter over `ApaFoldSeqLeft(_, [S -> T], _)` in `34c313b9`, and `[S -> T] \union E` as a set element in `aff95064` | [`apalache-cli-001`](../findings/apalache-cli/apalache-cli-001.md), [function-set-expansion-guard](function-set-expansion-guard.md) |
| 6 | Apalache timeout | out of heap at 1 GB (`50e3dff5`, `ac48e97e`), invariant violation in state 0 after 212 s (`8fe5b6c5`), still unrolling after 7 minutes (`1453162f`, `2293f827`, `6bee23dd`) | not reduced |
| 6 | aggregator | TLC pass, Apalache counterexample: order-sensitive `ApaFoldSet` whose combinator returns its element, `acd634f8`, `e11ef591`, `ed13d50b`, `f00ed00b`, `f1444ba4` and `fb5f0a0b` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 4 | aggregator | TLC pass and Apalache counterexample (3), or the reverse (`990e5fb0`): the order of `SetToSeq`, `00f1bb25`, `342c14bc` and `e935bb09` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 1 | aggregator | TLC pass, Apalache counterexample: `Inverse` of the constant function `[x \in {TRUE, FALSE} \|-> FALSE]`, `b6ba7f8f` | [choose-multiple-witnesses](choose-multiple-witnesses.md) |
| 1 | aggregator | TLC counterexample, Apalache pass: `ExistsSurjection`, `b885fdff` | [`apalache-rewiring-002`](../findings/apalache-rewiring/apalache-rewiring-002.md) |
| 1 | aggregator | TLC pass, Apalache counterexample: `Min({})` under `<>` in the initial state exits 0 and hides the violation of `Inv`, `a1bd3093` | [`tlc-008`](../findings/TLC/tlc-008.md) |

The aggregator rows were classified by inspection. Unlike the earlier corpora,
they were not rerun with reversed fold or `SetToSeq` orders. In the fold rows,
the invariant or property is `ApaFoldSet(LAMBDA a, x: x, FALSE, {TRUE, FALSE})`
or a nest of folds that returns the last element. The TLC rerun of `a1bd3093`
prints `CHOOSE x \in S: P, but no element of S satisfied P` in `FiniteSetsExt`
and `Invariant Inv is violated by the initial state`, and exits 0.

The six timeouts were rerun in a fresh JVM with `-Xmx1g`, `--length=5` and a
7-minute limit. They are resource limits, not verdicts that contradict TLC.
`8fe5b6c5` agrees with TLC, which fails on an unmatched `CASE` in `Inv`.

The four Apalache crash shapes reproduce in hand-written modules.
`x \in {[BOOLEAN -> BOOLEAN], {[b \in {TRUE} |-> TRUE]}}` crashes in `CherryPick`,
while the same enumeration with the function set second checks. Both
`[[s \in {{[b \in {TRUE} |-> TRUE]}} |-> 1] EXCEPT ![[{FALSE} -> BOOLEAN]] = 2]`
and `\E p \in [{1} -> BOOLEAN] \union {[i \in {2} |-> TRUE]}: ...` crash, and so
does `{f \in ApaFoldSeqLeft(Keep, [{1, 2} -> BOOLEAN], <<1>>): FALSE}`. None of
these shapes had a signature. `all-defects.toml` now has the signature
`function-set-first-set-element`. It also adds the `EXCEPT` shape to
`function-set-equality`, and the union and fold-filter shapes to
`function-set-expansion`.

## corpus49 residuals

corpus49 is the first `module` run with the recursion library
(`classpath = ["tla/recursion"]`, `link = "diff"`). The run read
`all-defects.toml`, and `00-known-defects` quarantined 3,134 candidates. Triage
classified 180 of the 199 TLC crashes and 22 of the 122 Apalache crash outcomes.
Another 27 Apalache outcomes are worker timeouts. It left 20 of the 30,566
aggregator deviations as `NEW`. The parser report was empty. The residuals yield two new
findings,
[`apalache-temporal-005`](../findings/apalache-temporal/apalache-temporal-005.md)
and
[`apalache-performance-002`](../findings/apalache-performance/apalache-performance-002.md).
No entry needs a new conformance report.

Every entry was rendered with FuzzTLA `1fd3fe9`. Apalache reruns used 0.62.2
(build `f0dec98`) with `-Xmx1g`. TLC reruns used the standalone tla2tools
(commit `5dbdb42`) with the corpus's `tla/recursion` modules.

| Count | Stage | Cause | Class |
|---:|---|---|---|
| 69 | Apalache crash | out of heap at 1 GB in `SeqInsertionSort` or `SetToSortedSeq`, whose Apalache definitions nest `ApaFoldSeqLeft` | [`apalache-performance-002`](../findings/apalache-performance/apalache-performance-002.md) |
| 4 | Apalache crash | out of heap at 1 GB in `SeqReverse` of a sequence that doubles in every step, `9ac47c6f`, `ac2a9ab9`, `ba01d4f2` and `e08f6b6a` | not reduced |
| 27 | Apalache timeout | worker timeouts | not rerun |
| 9 | TLC crash | temporal formula TLC cannot translate: `must be of forms` | [tlc-temporal-formula-limits](tlc-temporal-formula-limits.md) |
| 8 | TLC crash | `StackOverflowError` (1005) in a recursive `RecursionTLC` operator over a sequence of about 50 to 250 elements; `021fc64e` passes with `-Xss16m` | [`tlc-performance-001`](../findings/tlc-performance/tlc-performance-001.md) |
| 2 | TLC crash | `Attempted to access index 0 of tuple`, a sequence applied to `step` under `[]` in `Prop`, `a729c9f7` and `f0d39021` | [function-application-outside-domain](function-application-outside-domain.md#under-a-temporal-property), exit 255 as in [`tlc-002`](../findings/TLC/tlc-002.md) |
| 17 | aggregator | TLC pass, Apalache counterexample (16), or the reverse (`edac0346`, in a `Next` guard): order-sensitive `ApaFoldSet` or `ApaFoldSeqLeft` whose combinator returns its element | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 2 | aggregator | TLC pass, Apalache counterexample: `CHOOSE` with several witnesses, in `Prop` (`1eb9dbdf`) and in a `Next` bound (`2fd931c8`) | [choose-multiple-witnesses](choose-multiple-witnesses.md) |
| 1 | aggregator | TLC counterexample, Apalache pass: `[][A]_var0` violated by the last transition, `c0a82824` | [`apalache-temporal-005`](../findings/apalache-temporal/apalache-temporal-005.md) |

The aggregator rows were classified by rerunning Apalache on the rendered JSON
with the workflow's arguments, `--temporal=Liveness --length=6 --no-deadlock`.
Several invariants print as constants, such as `IsFiniteSet({TRUE, FALSE})`, but
the violated formula is `Prop`, for example
`<>ApaFoldSet(LAMBDA a, x: x, var0, {TRUE, FALSE})` in `b6b7a4ea`. In
`c0a82824`, TLC reports the violation of `Prop` after 5 transitions. Apalache
reports it only at `--length=7`, because the workflow checks it under
`Fairness => Prop`.

## corpus50 residuals

corpus50 repeats the corpus49 configuration. It read `all-defects.toml` from
before the corpus49 triage, without `apalache-always-action-bound` or
`recursion-insertion-sort`: no quarantined entry records either signature.
`00-known-defects` quarantined 3,123 candidates, and the known-defect
signatures rejected 153,021 of the 324,585 generation attempts. Triage
classified 165 of the 169 TLC crashes and 57 of the 101 Apalache crash outcomes.
Another 12 Apalache outcomes are worker timeouts. It left 38 of the 32,165
aggregator deviations as `NEW`. The parser report was empty. Every residual
belongs to a known class, so there is no new finding or conformance report.

Every entry was rendered with FuzzTLA `3ce623d`. Apalache reruns used 0.62.2
(build `f0dec98`) with `-Xmx1g`. TLC was not rerun: its rows are classified from
the diagnostics stored with the entries, which do not record the TLC commit.

| Count | Stage | Cause | Class |
|---:|---|---|---|
| 32 | Apalache crash | out of heap at 1 GB; 31 apply `SeqInsertionSort`, `7de57303` applies `SetToSortedSeq` | [`apalache-performance-002`](../findings/apalache-performance/apalache-performance-002.md) |
| 12 | Apalache timeout | worker timeouts | not rerun |
| 3 | TLC crash | a label directly on `[][A]_v` in `Prop`: `must be of forms`, `6e54a44a`, `a2b2658b` and `c8970e74` | [`tlc-013`](../findings/TLC/tlc-013.md) |
| 1 | TLC crash | `StackOverflowError` (1005) in nested `ApaFoldSeqLeft` over `var1`, which grows fourfold in every step, `ea55848e` | [`tlc-performance-001`](../findings/tlc-performance/tlc-performance-001.md) |
| 34 | aggregator | TLC pass, Apalache counterexample (33), or the reverse (`9559dd1e`): order-sensitive `ApaFoldSet` whose combinator returns its element, directly or through a nested fold, `Head(SeqReverse(x))` or `(FALSE => acc) <=> x` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 2 | aggregator | TLC pass, Apalache counterexample: `CHOOSE b \in BOOLEAN` with a predicate both values satisfy, in `Inv` (`25860454`) and in `Next` (`b0338bdc`) | [choose-multiple-witnesses](choose-multiple-witnesses.md) |
| 2 | aggregator | TLC counterexample, Apalache pass: `\E p \in ApaFoldSeqLeft(...)` whose combinator returns a function set keeps the transition disabled, `4c30c8a0` and `ab6d1a21` | [`apalache-bmc-021`](../findings/apalache-bmc/apalache-bmc-021.md) |

The aggregator rows were classified by rerunning Apalache on the rendered JSON
with the workflow's arguments, `--inv=Inv --temporal=Liveness --length=6
--no-deadlock`. All 38 reproduce the corpus verdict.

The current `recursion-insertion-sort` signature matches all 32 heap
exhaustions. The corpus49 signature `apalache-always-action-bound`,
`(GLOBALLY (STUTTER ...))`, also matched `Spec`'s `[][Next]_vars` and hence
every input: 40 of 40 sampled `04quality-pass` entries. It is now
`(GLOBALLY (STUTTER (~ (OPER_APP Next)) _))`, which uses the negation pattern
added to the signature language for this purpose. It matches none of the 40 and
still matches the three `tlc-013` entries, whose `Prop` is `[][A]_v`.

## corpus53 residuals

corpus53 is a `module` run with the recursion library. It read
`all-defects.toml`, and the known-defect signatures rejected 280,033 of the
582,358 generation attempts. Triage classified 368 of the 451 TLC crashes and
63 of the 344 Apalache crash outcomes. Another 1 TLC outcome and 223 Apalache
outcomes are worker timeouts. It left 73 of the 52,903 aggregator deviations as
`NEW`. The parser report was empty. The residuals yield one new finding,
[`apalache-performance-003`](../findings/apalache-performance/apalache-performance-003.md),
and extend [`tlc-010`](../findings/TLC/tlc-010.md) to errors on an initial
state. No entry needs a new conformance report.

Every entry was rendered with FuzzTLA `703c9fa`. Apalache reruns used 0.62.2
(build `f0dec98`) with `-Xmx1g`. TLC reruns used commit `8f4bc8b` (tla2tools
`1.8.0-20260925.164314-82`) with the corpus's `tla/recursion` modules.

| Count | Stage | Cause | Class |
|---:|---|---|---|
| 58 | Apalache crash | out of heap at 1 GB; 57 apply `SeqReverse` to a sequence that doubles in every step, and `4a84fcd9` concatenates in a generated `ApaFoldSet` combinator | [`apalache-performance-003`](../findings/apalache-performance/apalache-performance-003.md) |
| 223 | Apalache timeout | worker timeouts; 178 match `fold-concatenation` | not rerun |
| 50 | TLC crash | `StackOverflowError` (1005) in `SeqReverse` of a sequence that doubles in every step | [`tlc-performance-001`](../findings/tlc-performance/tlc-performance-001.md) |
| 5 | TLC crash | error 1000 while TLC evaluates a tableau property on an initial state, such as a labelled `[]P` or `[]P => FALSE`: `415f8dad`, `83969f2d`, `9a6295b6`, `d4d262c4` and `f51e03a7` | [`tlc-010`](../findings/TLC/tlc-010.md) |
| 27 | TLC crash | `TLC worker exited while processing the input`, all applying `SeqReverse`; standalone TLC reports a temporal counterexample (exit 13) for all 27, and a workflow replay completes all 27 with a counterexample from both checkers | transient worker failure |
| 1 | TLC timeout | worker timeout | not rerun |
| 67 | aggregator | TLC pass, Apalache counterexample (64), or the reverse (`837c2105`, `efce3c53` and `f3d70137`): order-sensitive `ApaFoldSet` whose combinator returns its element | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 6 | aggregator | TLC pass, Apalache counterexample: `CHOOSE` with several witnesses and no fold, as an action conjunct (`0b7a5c70`: `CHOOSE b \in {TRUE, FALSE} : var0`) or bound | [choose-multiple-witnesses](choose-multiple-witnesses.md) |

The aggregator rows were classified from their specifications; the six `CHOOSE`
rows and the fold rows `002bb06d`, `837c2105`, `efce3c53` and `f3d70137` were
checked by hand, and the others by a sample of their combinators. They were not
rerun.

The TLC worker failures left no diagnostic: the worker process died before it
replied. A replay of the 27 inputs through `fuzztla run`, in a fresh corpus with
4 Apalache workers instead of 16, completed every one. Memory pressure on the
host is the likely cause, but it was not confirmed.

The triager now assigns the 50 stack overflows to `tlc-performance-001` and the
5 initial-state escapes to `tlc-010`. On corpus50 and corpus52 this also
classifies 14 former `NEW` TLC crashes and changes no other classification.

## corpus54 residuals

corpus54 is a `module` run with the recursion library. It read
`all-defects.toml`, and the known-defect signatures rejected 727,191 of the
1,519,994 generation attempts. Triage classified 1,465 of the 1,471 TLC crashes
and 84 of the 845 Apalache crash outcomes. Another 642 Apalache outcomes are
worker timeouts. It left 139 of the 136,576 aggregator deviations as `NEW`. The
parser report was empty. The residuals yield one new finding,
[`tlc-018`](../findings/TLC/tlc-018.md), which also explains corpus29's
`8382764e`. No entry needs a new conformance report.

Every entry was rendered with FuzzTLA `bcfbb00`. Apalache reruns used 0.62.2
with `-Xmx1g`. TLC reruns used commit `8f4bc8b` (tla2tools
`1.8.0-20260925.164314-82`) with the corpus's `tla/recursion` modules.

| Count | Stage | Cause | Class |
|---:|---|---|---|
| 117 | Apalache crash | out of heap at 1 GB; all match `fold-concatenation` | [`apalache-performance-003`](../findings/apalache-performance/apalache-performance-003.md) |
| 2 | Apalache crash | out of heap at 1 GB, no signature: `44611d6d` concatenates `var0` with itself three times in every step; `248f4b31` takes `UNION` of an `ApaFoldSet` over sets of sequences of functions | not reduced |
| 642 | Apalache timeout | worker timeouts | not rerun |
| 5 | TLC crash | out of heap at 512 MB; all match `fold-concatenation`. `2df927e9` and `82c06d78` fold `var0` with `LAMBDA a, x: a \o a`; with 4 GB, the `Sequences.Concat` override reports `Java heap space` (exit 75) | resource limit |
| 1 | TLC crash | out of heap at 512 MB after reporting a function application outside the domain in a one-state specification, `3cf5b69b`; Apalache passes | [`tlc-018`](../findings/TLC/tlc-018.md) |
| 128 | aggregator | TLC pass, Apalache counterexample (125), or the reverse (`81519dff`, `82e825d4` and `edf92f8a`): order-sensitive `ApaFoldSet` whose combinator returns its element, directly or through a nested fold, `=>`, `\E` or `Append` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 9 | aggregator | TLC pass, Apalache counterexample: `CHOOSE` with several witnesses and no `ApaFoldSet`, such as `CHOOSE b \in {TRUE, FALSE} : var0` as an action conjunct | [choose-multiple-witnesses](choose-multiple-witnesses.md) |
| 2 | aggregator | TLC counterexample, Apalache pass: `\E p \in ApaFoldSeqLeft(...)` (`bae5dadf`) or `\E p \in ApaFoldSet(...)` (`98cca561`) whose combinator returns a function set keeps the transition disabled | [`apalache-bmc-021`](../findings/apalache-bmc/apalache-bmc-021.md) |

The aggregator rows were classified from their specifications, by the
combinators of their folds and the predicates of their `CHOOSE` expressions.
The reverse rows `82e825d4` and `edf92f8a` were rerun: Apalache passes, and TLC
violates `Inv` in an initial state, where `Inv` applies the order-sensitive
fold. The other rows were not rerun. 13 of the 128 fold rows also contain a
`CHOOSE`; they were classified by the fold.

The run did not apply `fold-concatenation`: its statistics record no match of
it, although generation 0 started on 2026-09-26, after the signature was added.
The current database matches 122 of the 125 heap exhaustions, so the run most
likely used a build or checkout from before `bb7c7fb`.

The TLC worker crashes store only `Terminating due to
java.lang.OutOfMemoryError: Java heap space`, so the triager cannot separate
`tlc-018` from a resource limit, and it has no signature for it.

## corpus67 residuals

corpus67 is a `module` run with the recursion library that compares TLC with
one worker (`tlc`) and TLC with `n` workers (`tlcn`); it runs no Apalache. It read
`all-defects.toml`, and the known-defect signatures rejected 2,375,870 of the
4,570,158 generation attempts. Triage classified all but one of the 1,197 `tlc`
and the 1,191 `tlcn` crashes. The exception is one worker timeout,
in both checkers. All 183 aggregator deviations are `FIRST_ERROR`. No entry is
`NEW`. The timeout yields one new finding,
[`tlc-performance-002`](../findings/tlc-performance/tlc-performance-002.md).
No entry needs a new conformance report.

The entry was rendered with FuzzTLA `c524cde`. TLC reruns used commit `932d35e`
(tla2tools `1.8.0-20261015.150947-106`) with the corpus's `tla/recursion`
modules. The crash rows were checked by grouping their stored diagnostics by
error code and first message; every group is one that its finding records.

| Count | Stage | Cause | Class |
|---:|---|---|---|
| 1,143 + 1,133 | TLC crash | module errors under exit status 255: `Head` or `Tail` of `<<>>`, `SubSeq` and `%` outside their domains, and overflow | [`tlc-002`](../findings/TLC/tlc-002.md) |
| 28 + 28 | TLC crash | error 1000 in a constant eventuality | [`tlc-009`](../findings/TLC/tlc-009.md) |
| 14 + 20 | TLC crash | error 1000 while checking liveness | [`tlc-010`](../findings/TLC/tlc-010.md) |
| 11 + 9 | TLC crash | `StackOverflowError` in the recursion library | [`tlc-performance-001`](../findings/tlc-performance/tlc-performance-001.md) |
| 1 + 1 | TLC timeout | `5319b006`: one reachable state; TLC reports a function application outside the domain after 51.5 s, then runs out of heap in the replay | [`tlc-performance-002`](../findings/tlc-performance/tlc-performance-002.md), then [`tlc-018`](../findings/TLC/tlc-018.md) |
| 183 | aggregator | one checker reports a counterexample, the other an evaluation error | `FIRST_ERROR` |

Counts are `tlc` + `tlcn`. 26 entries crashed in one checker only. The other
checker failed or reported a counterexample, and the crash side is in the rows
above (`tlc-002`, `tlc-010`, `tlc-performance-001`). As for `FIRST_ERROR`, the
two checkers explore states in different orders and stop at different errors.

## corpus83 residuals

corpus83 is a metamorphic (`mt`) `module` run over the `04quality-pass` entries of
corpus75, with temporal rewrites. It compares TLC with one worker (`tlc`) with
TLC with eight workers (`tlcn`) and runs no Apalache. It holds 819 quarantined
samples in `00-known-defects`. Its 4,982 `tlc` and 5,117 `tlcn` crashes left 25 and
24 entries `NEW`. The 7 entries in `02tlc-fail` and `02tlcn-fail` were all
classified, and no entry is in `03aggregator-fail`. Nine of the `NEW` entries were
missed by two signature gaps, which are now fixed; the other 16 are classified
below by hand. No entry needs a new finding or a new conformance report.

The entries were rendered with FuzzTLA `4bb3bb7d`. The crashes ran TLC commit
`090e85c` (TLC2 version 2026.10.30.154139), the corpus's `tools/tla2tools.jar`,
which the reruns below also used. The rows other than `tlc-006` were classified
from the stored diagnostics and the rendered specifications.

| Count | Stage | Cause | Class |
|---:|---|---|---|
| 8 + 8 | TLC crash | error 1000 while TLC evaluates a tableau property on an initial state; the failing state is not the first, so TLC prints `Computed 2 initial states...` before the error, which the signature did not allow | [`tlc-010`](../findings/TLC/tlc-010.md), signature fixed |
| 1 + 1 | TLC crash | `76137ff2`: `Cardinality(Int)` in the rewritten action, exit 255 under 2181, printed without `Error:` after `Evaluating action property StepProperty failed.` | [`tlc-002`](../findings/TLC/tlc-002.md), signature fixed |
| 3 + 3 | TLC crash | `cannot handle`: `\A` over a domain that reads `step`, `8a75561c`, `c95ee4b2` and `f5257d01` | [tlc-temporal-formula-limits](tlc-temporal-formula-limits.md), state-dependent domain |
| 2 + 2 | TLC crash | `cannot handle`: `\E q \in {Head(<<>>)}` around a temporal formula, `6ab5c9ff` and `b49950f1` | [`tlc-011`](../findings/TLC/tlc-011.md), failing domain |
| 1 + 1 | TLC crash | `cannot handle`: `\E e \in {c} : [](P) \/ ...` whose constant body applies a function outside its domain, `00fb230b` | [`tlc-011`](../findings/TLC/tlc-011.md), failing body |
| 2 + 2 | TLC crash | `must be of forms`: a label directly on `[][A]_v`, `afae22d1` and `f5e41468` | [`tlc-013`](../findings/TLC/tlc-013.md) |
| 2 + 2 | TLC crash | `must be of forms`: `~(IF IsFiniteSet({1, 2, 3}) THEN FALSE ELSE ...)`, `574183bc` and `7f4af918` | [tlc-temporal-formula-limits](tlc-temporal-formula-limits.md), negated constant `IF` |
| 1 + 1 | TLC crash | `must be of forms`: `(\E q \in {} : FALSE ~> FALSE => FALSE) => FALSE`, `076ff525` | [tlc-temporal-formula-limits](tlc-temporal-formula-limits.md), negated quantifier over `{}` |
| 2 + 2 | TLC crash | `OutOfMemoryError`, no diagnostic: `\E e \in 0 .. 46340 * 46340` in `436ba39f` and `\E e \in a .. 32768 * 32768` in `84cbd87d` | [`tlc-006`](../findings/TLC/tlc-006.md) |
| 3 + 2 | TLC crash | `OutOfMemoryError`, no diagnostic: nested folds concatenate `var0` with itself, so its length grows by a factor of 30 or more per step, `20551c9e`, `8206ba80` and `c9e65edc` | resource limit |

Counts are `tlc` + `tlcn`. `20551c9e` crashed only in `tlc`, with its 2 GB heap.
`tlcn`, with 8 GB, passed it in 1 min 43 s with six distinct states and a largest
value of 273,066,667 elements. Its spec builds that value, so this is not a TLC
defect.

`436ba39f` and `84cbd87d` were rerun with `-Xmx512m` and
`-XX:AbortVMOnException=java.lang.OutOfMemoryError`. Both abort in
`IntervalValue.toSetEnum()`, called from `EnumerableValue.elements` in
`Tool.contexts`: the bounded `\E` materializes its interval, as in `tlc-006`. Both
intervals come from the rewrites. `InAsExists` turns `x \in 0 .. y * y`, which
`ModInRange` introduced with `y = 46340` or `32768`, into a bounded `\E`.

The rewrites also introduced the failing expressions of `76137ff2` and `00fb230b`.
The generator drew the fresh operand `y` of `ModInRange`
as `CASE TRUE -> Cardinality(Int) [] ...`, and that of `FunApplyConst` as a
function applied outside its domain. Both rules are valid, and the generator
may draw a fresh operand that fails to evaluate
([Metamorphic testing](../docs/manual/metamorphic-testing.md#5-writing-rules)), so
these entries are TLC's documented handling of an evaluation error.

## corpus84 residuals

corpus84 is a `pbt` `module` run that compares TLC with one worker (`tlc`) with
Apalache. It holds 988 quarantined samples in `00-known-defects`. Triage left 116
of the 2,159 TLC crashes, 6 of the 11,778 TLC failures and 26 of the 39,798
aggregator deviations `NEW`. Every Apalache crash outcome was classified; 10,452
of the 14,272 are worker timeouts. The Apalache failures were all classified,
and the parser reports were empty. The residuals yield one new finding,
[`tlc-023`](../findings/TLC/tlc-023.md), and extend
[`tlc-012`](../findings/TLC/tlc-012.md) to `ENABLED <<A>>_v`. No entry needs a
new conformance report.

The entries were rendered with FuzzTLA `89796b2d`. The checkers were the
corpus's `tools/tla2tools.jar`, TLC commit `bc1b506` (TLC2 version
2026.11.15.002146), and `tools/apalache.jar`, Apalache 0.63.0. TLC reruns used
the same JAR. Apalache was not rerun.

| Count | Stage | Cause | Class |
|---:|---|---|---|
| 83 | TLC crash | `must be of forms`: `SF_v(A)` under `[]`, possibly negated, labeled or nested | [tlc-temporal-formula-limits](tlc-temporal-formula-limits.md) |
| 3 | TLC crash | `must be of forms`: a negated `WF_v(A)` under `[]` (`94fa7f9a`, `e040eac4`), or a `WF_v(A)` with an action inside its action (`7935d79a`) | [tlc-temporal-formula-limits](tlc-temporal-formula-limits.md) |
| 1 | TLC crash | `must be of forms`: `[](\A q \in {a, b}: WF_FALSE(A))`, a conjunction of `WF` formulas under `[]`, `5875e141` | [`tlc-023`](../findings/TLC/tlc-023.md), new |
| 2 | TLC crash | `must be of forms`: a label directly on `[][A]_v`, `083ae701` and `08a28a0f` | [`tlc-013`](../findings/TLC/tlc-013.md) |
| 20 | TLC crash | `cannot handle`: a bounded quantifier whose domain reads the state | [tlc-temporal-formula-limits](tlc-temporal-formula-limits.md), state-dependent domain |
| 2 | TLC crash | `cannot handle`: `\E q \in Int` (`4a459e25`) and `\A q \in Nat` (`daf8f0f0`) | [tlc-temporal-formula-limits](tlc-temporal-formula-limits.md), `Int` or `Nat` |
| 4 | TLC crash | `cannot handle`: a constant domain that fails to evaluate (`3f95fd6d`, `43b15ac2`, `85d6abd5`), or a body that does (`8aa235a5`, `CASE FALSE -> FALSE`) | [`tlc-011`](../findings/TLC/tlc-011.md) |
| 1 | TLC crash | error 2148, the `WF_v(A)` message, for `ENABLED <<A>>_var2` in `Prop` where `A` does not prime `var2`, `bed27271` | [`tlc-012`](../findings/TLC/tlc-012.md), signature added |
| 2 | TLC fail | exit 150, `the identifier step is either undefined`: `step * ...` in an `ApaFoldSet` or `ApaFoldSeqLeft` combinator in `Prop`, `3a941090` and `f8e8acbc` | [`tlc-015`](../findings/TLC/tlc-015.md) |
| 2 + 1 | TLC fail, aggregator | exit 150, `the identifier ... is either undefined`: `ENABLED` over a primed expression that reads a variable no conjunct assigns, `cd8e5b51`, `ce10f0b2` and `a6ddb59c` | TLC's evaluation of `ENABLED` |
| 2 + 1 | TLC fail, aggregator | exit 75, `StackOverflowError` in the worker, `03c6d436`, `1ffda1c9` and `199223ca` | the corpus29 deep-expression class |
| 12 | aggregator | TLC pass, Apalache counterexample (9), or the reverse (`38098b79`, `b0f223cc` and `baaa0ca1`): order-sensitive `ApaFoldSet` whose combinator returns its element, `=>` or `<<x>>` | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 7 | aggregator | TLC counterexample, Apalache pass: `ENABLED` as a `CASE` guard | [`apalache-bmc-019`](../findings/apalache-bmc/apalache-bmc-019.md) |
| 3 | aggregator | TLC counterexample, Apalache pass: `ENABLED` in a non-`CASE` position, `01abad73`, `19dc5609` and `3680dacc` | not reduced; possible variants of [`apalache-bmc-019`](../findings/apalache-bmc/apalache-bmc-019.md) |
| 2 | aggregator | TLC counterexample, Apalache pass (`0046bb28`), or the reverse (`39e39bd4`); large specifications with nested folds and `CHOOSE` | not reduced |

The crash rows were classified from the stored diagnostics and the rendered
`Prop`. `5875e141` and `bed27271` were reduced with TLC `bc1b506`; the
reductions are in their findings. The `\A` domain of `5875e141` evaluates to a
two-element set, and TLC rejects `[](\A q \in {1, 2}: WF_x(A))` and
`[](WF_x(A) /\ WF_x(B))` but checks `[]WF_x(A) /\ []WF_x(B)`.

The five exit-150 failures were rerun with `SPECIFICATION Spec`, `INVARIANT Inv`
and `PROPERTY Prop`, `-Xmx512m` and the corpus's `-fp` and `-seed`. Each reports
the undefined identifier at a position in `Prop` and exits 151, as
in `tlc-015`. In `3a941090` and `f8e8acbc` the position is under `*` in a fold
combinator. In the other three it is inside a primed expression under
`ENABLED`; with `Prop == TRUE ~> ENABLED (\A q \in {x'}: FALSE)`, TLC reports the
same message for `x`, since it evaluates a primed variable under `ENABLED` only
after an assignment binds it.

The three stack overflows were rerun with the default thread stack and with
`-Xss64m`. Both report the same result: `03c6d436` a `CHOOSE` without a
witness, `1ffda1c9` a nonpositive divisor of `%`, and `199223ca` an initial
state that violates `Inv`, which agrees with Apalache's counterexample. The
worker's smaller stack overflows first, as in corpus29.

The aggregator rows were classified from their specifications, by their fold
combinators and the positions of `ENABLED`. They were not rerun.

The triager now assigns error 2148 crashes to `tlc-012`, which reclassifies
`bed27271`. It still has no signature for `tlc-015`, and its pattern for `the
identifier ... is either undefined` expects exit 75, so the exit-150 failures
stay `NEW`.

## corpus85 residuals

corpus85 is a `pbt` `module` run that compares TLC with one worker (`tlc`) with
Apalache. Unlike corpus84, it lists no known-defect database, so no input was
quarantined and every signature shape reached the checkers. Triage left 2,436 of
the 4,467 TLC crashes, 8 of the 12,964 TLC failures, 9 of the 15,975 Apalache
crash outcomes and 46 of the 37,280 aggregator deviations `NEW`; 12,666 of the
Apalache crash outcomes are worker timeouts. The Apalache failures were all
classified. The triager does not read `01parser-fail`, which holds 25 entries.
The residuals yield one new finding,
[`apalache-temporal-007`](../findings/apalache-temporal/apalache-temporal-007.md).
No entry needs a new conformance report.

The entries were rendered with FuzzTLA `1a813728` and matched against
`signatures/all-defects.toml` in one JVM. The checkers were the corpus's
`tools/tla2tools.jar`, TLC commit `bc1b506` (TLC2 version 2026.11.15.002146),
and `tools/apalache.jar`, Apalache 0.63.0. Reruns used the same JARs and SANY
from the same `tla2tools.jar`.

| Count | Stage | Cause | Class |
|---:|---|---|---|
| 2,316 | TLC crash | `must be of forms` or `cannot handle`, matching `tlc-eventually-action`, `tlc-always-action-under-temporal`, `tlc-temporal-equivalence`, `tlc-fairness-under-eventuality` or another TLC temporal signature | [tlc-temporal-formula-limits](tlc-temporal-formula-limits.md) |
| 86 | TLC crash | `must be of forms`: `SF_v(A)` under `[]`, possibly negated, labeled, nested, in an `IF` branch or under a bounded `\A` | [tlc-temporal-formula-limits](tlc-temporal-formula-limits.md) |
| 3 | TLC crash | `must be of forms`: a label directly on `[][A]_v`, `04423f5f`, `55f5ab02` and `e7609a8f` | [`tlc-013`](../findings/TLC/tlc-013.md) |
| 2 | TLC crash | `must be of forms`: `WF_v(A)` under `[]` on the left of `=>`, `6a54d3b6` and `7ec8028d` | [tlc-temporal-formula-limits](tlc-temporal-formula-limits.md), negated `WF` |
| 18 | TLC crash | `cannot handle`: a bounded quantifier whose domain reads the state | [tlc-temporal-formula-limits](tlc-temporal-formula-limits.md), state-dependent domain |
| 5 | TLC crash | `cannot handle`: a quantifier over `Int` (`b975cdf3`, `f721eb82`), `STRING` (`572d0c2e`, `92201b08`) or `Seq(S)` (`46938f64`) | [tlc-temporal-formula-limits](tlc-temporal-formula-limits.md), non-enumerable domain |
| 6 | TLC crash | `cannot handle`: a constant domain or body that fails to evaluate, such as `Head(<<>>)` or a mismatched `VariantGetUnsafe` | [`tlc-011`](../findings/TLC/tlc-011.md) |
| 4 + 1 | TLC fail, aggregator | exit 150, `the identifier step is either undefined`: `step` in a primed expression under `ENABLED` | TLC's evaluation of `ENABLED`, as in corpus84 |
| 1 + 2 | TLC fail, aggregator | exit 150, `the identifier step is either undefined`: `step * ...` in a fold combinator in `Prop`, `d8861ea3`, `82f20647` and `c76165fb` | [`tlc-015`](../findings/TLC/tlc-015.md) |
| 1 + 1 | TLC fail, aggregator | exit 75, `StackOverflowError` in the worker, `8130a49d` and `3a573133` | the corpus29 deep-expression class |
| 2 | TLC fail | exit 75, a state whose variable holds `Seq({FALSE, TRUE})` (`84c93be7`) or `Seq({1})` (`a43550f4`) | [infinite-set-as-state-value](infinite-set-as-state-value.md), signature extended |
| 9 | Apalache crash | `rewriter error: Prime operator is only implemented for variables`: `<<A>>_e` or `[A]_e` with a non-variable `e` under `~>` | [`apalache-temporal-007`](../findings/apalache-temporal/apalache-temporal-007.md), new |
| 18 | aggregator | TLC pass, Apalache counterexample (17), or the reverse (`5df8d2a9`): order-sensitive `ApaFoldSet` whose combinator returns its element | [order-sensitive-set-fold](order-sensitive-set-fold.md) |
| 4 | aggregator | TLC pass, Apalache counterexample: `CHOOSE` whose predicate holds for several elements, `1f99c18c`, `38309ef4`, `7d5b1179` and `e9316981` | [choose-multiple-witnesses](choose-multiple-witnesses.md) |
| 13 | aggregator | TLC counterexample, Apalache pass: `ENABLED` as a `CASE` guard | [`apalache-bmc-019`](../findings/apalache-bmc/apalache-bmc-019.md) |
| 7 | aggregator | TLC counterexample, Apalache pass: `ENABLED` nested in a `CASE` guard, for example under a fold combinator in `c31ad1da` | [`apalache-bmc-019`](../findings/apalache-bmc/apalache-bmc-019.md); only `c31ad1da` was read |
| 20 | parser fail | `Label ... must contain formal parameter`: a nested `CASE` that absorbs the enclosing arms moves a label under a `CHOOSE` or quantifier | [`apalache-printer-009`](../findings/apalache-printer/apalache-printer-009.md) |
| 5 | parser fail | `Level error in applying operator ApaFoldSet` or `ApaFoldSeqLeft`: an action-level fold argument passed to a combinator that applies `UNCHANGED` or `ENABLED` to its parameter | FuzzTLA generator, not a checker defect |

The TLC crash rows were classified from the signature matches, the stored
diagnostics and the rendered `Prop`; each crash is counted once, by the
outermost shape of the formula that TLC rejected. No row is new. The fail rows
were rerun with `SPECIFICATION Spec`, `INVARIANT Inv` and `PROPERTY Prop`,
`-Xmx512m`, and the corpus's `-fp` and `-seed`; each reproduced its stored
diagnostic, and the stack overflow `8130a49d` reports a `CHOOSE` without a
witness with `-Xss4m`. The exit-150 positions were located in the rendered
modules: under `ENABLED` inside a primed subexpression, or under `*` in a fold
combinator.

The Apalache crashes were reduced from `6f80c427`'s JSON IR; the reduction is in
the finding. The aggregator rows were classified from their specifications, by
their fold combinators, their `CHOOSE` predicates and the positions of
`ENABLED`; they were not rerun.

The parser failures store no diagnostic and were rerun with SANY. The label
failures all match the `printer-nested-case-arm` signature. In the level
failures, the fold argument is primed or applies `UNCHANGED`, as in
`ApaFoldSet(Lambda79, (var0' = var0'), S)` in `fa7c548f`, and the combinator
applies `UNCHANGED` or `ENABLED` to its parameter, as `Lambda15` in `8fac4cd0`
does with `UNCHANGED parameter13`. SANY accepts an action-level fold argument
when the combinator applies neither, so the failures point at a generator
obligation that [ir-generators](../docs/architecture/ir-generators.md) section 7
does not state: a fold argument is drawn in the enclosing action context while
the combinator body treats its parameters as state-level. They were not reduced
further. Three of the five also match `printer-nested-case-arm`.

The triager now assigns the prime error to `apalache-temporal-007` and a `Seq(S)`
state value to infinite-set-as-state-value, which reclassifies the nine Apalache
crashes and `84c93be7` and `a43550f4`. The illegal-assignment variant of
`apalache-temporal-007`, for a variable subscript, stays filed under
[`apalache-assignments-001`](../findings/apalache-assignments/apalache-assignments-001.md).

## Auditing the classified entries

corpus14's 62,478 classified deviations were audited two ways. Every row
re-derives from its stored envelope, so the CSV matches the catalog it claims.
89 entries sampled across all 24 TLC-failing classes were re-run, and each
reproduced its stored diagnostic exactly, so the recorded failures are real and
the stored detail is a faithful root-cause line rather than a wrapper.

The classification itself needed one fix. An aggregator entry stores one line,
TLC line-wraps its messages, and several distinct messages share a first line,
so a first-line signature can merge classes silently. Extracting TLC's message
constants from `tla2tools` shows two such prefixes among the signatures:

| Stored first line | TLC messages sharing it |
|---|---|
| `Attempted to compute the value of an expression of[ form]` | no-witness `CHOOSE`, non-enumerable `CHOOSE` bound, N-tuples `CHOOSE`, `SUBSET` of a non-enumerable set |
| `In applying the function` | argument not in the domain, argument does not match the formal parameter (three arities) |

The first was realized. TLC wraps the non-enumerable-bound variant one word
earlier, so `...of an expression of` without `form` is always
[`CHOOSE` over `Int` or `Nat`](choose-over-infinite-set.md) and never a missing
witness. 69 corpus14 entries had been filed as
[`CHOOSE` without a witness](choose-without-witness.md); the signature now
separates them, and 20 re-runs confirmed the split. The `...of form` spelling
stays ambiguous in principle, but 40 sampled entries were all the no-witness
`CHOOSE`.

The second is latent: 40 sampled `In applying the function` entries were all the
domain variant.

The two crash reports were audited the same way and needed no change. Every row
of `02apa-crash-triage.csv` (1,524) and `02tlc-crash-triage.csv` (163)
re-derives from its stored stacktrace, no entry matches more than one finding
signature, and neither report contains a `NEW`. 19 Apalache crashes sampled
across all seven classes were re-run and reproduced their diagnosis and their
classification. Crash signatures do not suffer the aggregator's one-line limit:
they match the whole stored diagnostic, so a shared message prefix cannot merge
classes there.

Two crash classes are deliberate groupings rather than single causes --
[`apalache-cli-001`](../findings/apalache-cli/apalache-cli-001.md) and
[`tlc-002`](../findings/TLC/tlc-002.md) each collect the diagnoses that exit
under a generic status, which is the defect they record. corpus14's instances
are added to both tables.

956 of the 1,524 Apalache crash outcomes (62.7%) are worker timeouts at the
30-second stage limit rather than tool diagnoses. They carry no Apalache output
beyond JVM warnings, none matches a signature, and the `TIMEOUT` bucket keeps
them out of `NEW`. They establish no conformance difference, but they are the
majority of this stage's budget.

## everystate

[everystate](https://github.com/mattzcarey/everystate) runs as the generic checker
([ADR 0033](../docs/decisions/0033-generic-checker.md)) and is compared with TLC alone.
corpus96-everystate (`v0.4.6`, TLC `faafd17`) adds these documents; the report is
[corpus96-everystate](../docs/reports/corpus96-everystate-pbt.md).

| Deviations (of 1,996) | TLC | everystate | Short title | Assessment |
|---:|---|---|---|---|
| 66 | 🔴 Fail | 🟢 Pass | [everystate evaluates `0^0`](zero-power-zero-everystate.md) | Value difference |
| 2 | 🟢 Pass | 🔴 Fail | [Different deferred subexpressions](lazy-function-constructor.md) | Evaluation order |
| 3 | 🟢 Pass | 🔴 Fail | [Finite set containing an infinite set](finite-set-containing-infinite-set.md#everystate) | Representation limit |
| 9 | 🔴 Fail | 🟢 Pass | [Finite set containing an infinite set](finite-set-containing-infinite-set.md#everystate) | Representation limit |

The deferred-subexpression row counts the two reduced entries. Nine more entries where TLC
passes and everystate fails on an undefined subexpression, and 37 where TLC fails on one and
everystate passes, were not reduced. Defects of everystate are in
[`findings/everystate`](../findings/everystate/).

everystate `v0.4.7` gives TLC's result on the `0^0` and infinite-set rows; the
deferred-subexpression rows remain.

corpus102-everystate (`v0.4.7`, TLC `ee917f6`) compares exit statuses (`errors = "exact"`) and
adds no document; the report is
[corpus102-everystate](../docs/reports/corpus102-everystate-pbt.md). everystate claims TLC
compatibility, so a deviation it could avoid is an everystate finding. everystate fixed the
constant-level and infinite-set rows after `v0.4.7`, so they are recorded here and not filed.
These rows explain the 12,178 aggregator deviations that are not a FuzzTLA staging error:

| Deviations (of 40,601) | TLC | everystate | Short title | Assessment |
|---:|---|---|---|---|
| 10,654 | 🔴 Fail | 🟢 Counterexample or pass | [Constant-level `FALSE` invariant](constant-false-invariant.md) | Restriction of TLC; everystate `3e5ba2b` follows it with exit 151 |
| 1,511 | 🔴 Fail | 🟢 Counterexample or pass | [Constant property that TLC rejects](constant-property-tlc-rejects.md) | Restriction of TLC; as above, and exit 77 for a tautology |
| 3 | 🔴 Fail | 🟢 Counterexample | [A recursive operator's argument evaluated as a constant](../findings/TLC/tlc-015.md) | TLC defect |
| 6 | 🔴 Fail | 🟢 Counterexample | [A property error reported after the search](../findings/everystate/everystate-005.md) | everystate defect |
| 4 | 🔴 Fail | 🟢 Pass or counterexample | [Finite set containing an infinite set](finite-set-containing-infinite-set.md#everystate) | Representation limit; everystate `2376fbf` follows TLC |

The other 28,423 are entries whose module instantiates `RecursionTLC`, which the generic stage
did not copy beside the module; everystate stopped with "Cannot find source file for module
RecursionTLC". Of 400 of them rerun with the module present, everystate agreed with TLC on all.

corpus103-everystate (`v0.4.7`, TLC `ee917f6`, 500,000 entries) adds no document; the report is
[corpus103-everystate](../docs/reports/corpus103-everystate-pbt.md). Every deviation was rerun on
everystate `fa1dad3`, the head of `main` on 2026-12-11. These rows explain the 41,285 aggregator
deviations:

| Deviations (of 41,285) | TLC | everystate | Short title | Assessment |
|---:|---|---|---|---|
| 40,805 | 🔴 Fail | 🟢 Counterexample or pass | [Constant-level `FALSE` invariant](constant-false-invariant.md), [constant property](constant-property-tlc-rejects.md) | Restriction of TLC; everystate `3e5ba2b` follows it |
| 205 | 🔴 Fail | 🟢 Counterexample or pass | [A property error reported after the search](../findings/everystate/everystate-005.md) | everystate defect |
| 170 | 🔴 Fail or 🟢 pass | 🟢 Pass or 🔴 fail | [Different deferred subexpressions](lazy-function-constructor.md) | everystate defect, [`everystate-007`](../findings/everystate/everystate-007.md) |
| 40 | 🔴 Fail | 🟢 Counterexample or pass | [Finite set containing an infinite set](finite-set-containing-infinite-set.md#everystate) | Representation limit; everystate `2376fbf` follows TLC |
| 32 | 🔴 Fail | 🟢 Counterexample or pass | [`<>FALSE` simplified](../findings/everystate/everystate-008.md) | everystate defect |
| 30 | 🔴 Fail | 🟢 Counterexample or pass | [Filtering `Nat`](filter-over-infinite-set.md#everystate) | Restriction of TLC; everystate `2376fbf` follows it |
| 2 | 🟢 Pass | 🟢 Pass, fewer states | [Two sets with one fingerprint](../findings/everystate/everystate-006.md) | everystate defect |
| 1 | 🔴 Fail | 🟢 Counterexample | `CHOOSE` without a witness (`b3491f2d`) | `v0.4.7` only; `2376fbf` gives TLC's result |

The 41 crashes of TLC on [temporal formulas it cannot check](tlc-temporal-formula-limits.md),
where everystate checks the property, are rows of that document and were not checked one by one;
on `07cdd046`, `[]([IF FALSE THEN FALSE ELSE FALSE]_FALSE)`, which is `TRUE`, everystate's pass is
correct.

corpus107-everystate (`v0.4.7`, TLC `308bdb6`, 500,000 entries) adds no document; the report is
[corpus107-everystate](../docs/reports/corpus107-everystate-pbt.md). Every deviation outside the
constant-level rows, and 300 sampled constant-level deviations, were rerun on everystate
`v0.4.11` (`7c0442b`), the head of `main` on 2026-12-13. These rows explain the 41,621 aggregator
deviations:

| Deviations (of 41,621) | TLC | everystate | Short title | Assessment |
|---:|---|---|---|---|
| 41,280 | 🔴 Fail | 🟢 Counterexample or pass | [Constant-level `FALSE` invariant](constant-false-invariant.md), [constant property](constant-property-tlc-rejects.md) | Restriction of TLC; everystate `3e5ba2b` follows it (300 of 300 sampled) |
| 174 | 🔴 Fail or 🟢 pass | 🟢 Pass or 🔴 fail | [Different deferred subexpressions](lazy-function-constructor.md) | everystate defect, [`everystate-007`](../findings/everystate/everystate-007.md) |
| 102 | 🔴 Fail | 🟢 Counterexample | [A property error reported after the search](../findings/everystate/everystate-005.md) | everystate defect; 7 are error 2280 under `ENABLED` |
| 12 | 🔴 Fail | 🟢 Counterexample | [A state variable under `*` in a `RECURSIVE` operator's argument](../findings/TLC/tlc-015.md) | TLC defect |
| 42 | 🔴 Fail | 🟢 Counterexample or pass | [Finite set containing an infinite set](finite-set-containing-infinite-set.md#everystate) (36), [filtering `Nat`](filter-over-infinite-set.md#everystate) (3), [difference with an infinite set](difference-with-infinite-set.md) (2), an index into `<<>>` (`77ba76a1`) | Representation limit; everystate `2376fbf` gives TLC's result on all 42 |
| 10 | 🔴 Fail | 🟢 Counterexample or pass | [`<>FALSE` simplified](../findings/everystate/everystate-008.md) | everystate defect |
| 1 | 🔴 Fail | 🟢 Pass | [`UNION` of a set holding `Int`](../findings/everystate/everystate-009.md) | everystate defect |

## WarpSpec

[WarpSpec](https://github.com/praveenperera/warpspec) runs as the generic checker
([ADR 0033](../docs/decisions/0033-generic-checker.md)) and is compared with TLC alone.
corpus98-warpspec (`6ba9097`, TLC `faafd17`) adds no document; the report is
[corpus98-warpspec](../docs/reports/corpus98-warpspec-pbt.md). These rows of existing documents
explain its aggregator deviations:

| Deviations (of 4,863) | TLC | WarpSpec | Short title | Assessment |
|---:|---|---|---|---|
| 3,614 | 🔴 Fail | 🟢 Counterexample | [Constant-level `FALSE` invariant](constant-false-invariant.md) | Restriction of TLC |
| 484 | 🔴 Fail | 🟢 Counterexample | [Constant property that TLC rejects](constant-property-tlc-rejects.md) | Restriction of TLC |
| 4 | 🔴 Fail | 🟢 Pass | [Constant property that TLC rejects](constant-property-tlc-rejects.md) | Restriction of TLC |
| 102 | 🔴 Fail | 🟢 Counterexample | [Integer outside TLC's supported range](integer-outside-tlc-range.md#warpspec) | Value range |
| 68 | 🔴 Fail | 🟢 Pass | [Integer outside TLC's supported range](integer-outside-tlc-range.md#warpspec) | Value range |
| 2 | 🔴 Fail | 🟢 Counterexample | [Finite set containing an infinite set](finite-set-containing-infinite-set.md) | Representation limit |

The other 589 deviations are not conformance differences. On 521, TLC passed or found a
counterexample and WarpSpec failed; a rerun of 212 of them found the encoding overflow of
[`warpspec-002`](../findings/warpspec/warpspec-002.md) on 209 and a difference in check order
on 3. Seven are [`warpspec-001`](../findings/warpspec/warpspec-001.md). On the remaining 61,
TLC stopped on an evaluation error and WarpSpec reached a violation first, in another initial
state or successor, or TLC reported the violation together with the error. Defects of
WarpSpec are in [`findings/warpspec`](../findings/warpspec/).

corpus99-warpspec-gpu ran the same WarpSpec revision on an NVIDIA GPU (TLC `5073dc5`); the
report is [corpus99-warpspec-gpu](../docs/reports/corpus99-warpspec-gpu-pbt.md). WarpSpec claims
TLC compatibility, so a deviation that WarpSpec could avoid is a WarpSpec finding, not a
conformance row, unless TLA+ leaves the result open, as for `CHOOSE`. The campaign adds one
WarpSpec section, on `CHOOSE`, and the findings `warpspec-003` to `warpspec-005`:

| Deviations (of 4,550) | TLC | WarpSpec | Short title | Assessment |
|---:|---|---|---|---|
| 3,930 | 🔴 Fail | 🟢 Counterexample | [Constant-level `FALSE` invariant](constant-false-invariant.md) | Restriction of TLC; WarpSpec `3ba4f18` follows it with exit 151 |
| 123 | 🔴 Fail | 🟢 Counterexample | [Integer outside TLC's supported range](integer-outside-tlc-range.md#warpspec) | Value range; `3ba4f18` follows TLC under `warpspec tlc` |
| 56 | 🔴 Fail | 🟢 Pass | [Integer outside TLC's supported range](integer-outside-tlc-range.md#warpspec) | Value range; as above |
| 120 | 🔴 Fail | 🟢 Counterexample | [A violation reported over TLC's first error](../findings/warpspec/warpspec-005.md) | WarpSpec defect |
| 9 | 🔴 Fail | 🟢 Pass or Counterexample | [`Nat` compared with a finite set](../findings/warpspec/warpspec-004.md) | WarpSpec defect |
| 5 | 🟢 Pass, other state count | 🟢 Pass | [`CHOOSE` with several witnesses](choose-multiple-witnesses.md#warpspec) | Known WarpSpec limitation |
| 1 | 🟢 Pass | 🔴 Fail | [Function constructor evaluated where TLC defers it](../findings/warpspec/warpspec-003.md) | WarpSpec defect |

The other 306 are [`warpspec-002`](../findings/warpspec/warpspec-002.md) (292) and
[`warpspec-001`](../findings/warpspec/warpspec-001.md) (14).

corpus106-warpspec-gpu ran WarpSpec v0.4.0 (`67b6b00`) on the GPU against TLC `308bdb6`, with
the recursion library; the report is
[corpus106-warpspec-gpu](../docs/reports/corpus106-warpspec-gpu-pbt.md). It adds no conformance
document, and the findings `warpspec-009` to `warpspec-012`:

| Deviations (of 487) | TLC | WarpSpec | Short title | Assessment |
|---:|---|---|---|---|
| 150 | 🔴 Fail | 🟢 Pass | [Integer outside TLC's supported range](integer-outside-tlc-range.md#warpspec) | Value range; `--tlc-ints` follows TLC |
| 140 | 🔴 Fail | 🟢 Counterexample | [Integer outside TLC's supported range](integer-outside-tlc-range.md#warpspec) | As above |
| 145 | 🟢 Pass | 🔴 Fail | [A failing constant invariant evaluated without an initial state](../findings/warpspec/warpspec-009.md) | WarpSpec defect |
| 50 | 🔴 Fail | 🟢 Counterexample | [A constant `FALSE` invariant over a set of functions not rejected](../findings/warpspec/warpspec-010.md) | WarpSpec defect |
| 1 | 🟢 Counterexample | 🔴 Fail | [A constructor's body under `DOMAIN` evaluated](../findings/warpspec/warpspec-011.md) | WarpSpec defect |
| 1 | 🔴 Fail | 🟢 Pass | [The first true disjunct of a `RECURSIVE` operator in an action](../findings/warpspec/warpspec-012.md) | WarpSpec defect, compiled pipeline |

## tla-rs

[tla-rs](https://github.com/fabracht/tla-rs) runs as the generic checker
([ADR 0033](../docs/decisions/0033-generic-checker.md)) with `errors = "nonzero"`, so the
aggregator compares only whether it exits 0. corpus104-tls-rs (`3d9db21`, TLC `308bdb6`, 200,000
entries) adds no conformance document; the report is
[corpus104-tls-rs](../docs/reports/corpus104-tls-rs-pbt.md). Every deviation was rerun on tla-rs
`8713e0b`, the head of `main` on 2026-12-11, with the same results. These rows
explain the 10,238 aggregator deviations:

| Deviations (of 10,238) | TLC | tla-rs | Cause | Assessment |
|---:|---|---|---|---|
| 8,259 | 🟢 Pass | 🔴 Fail | `Any`, defined in `RecursionTLC.tla`, is a keyword in every module | tla-rs defect, fabracht/tla-rs#401 |
| 995 | 🟢 Pass | 🔴 Fail | An `Init` that no state satisfies is an error | tla-rs defect, fabracht/tla-rs#424 |
| 425 | 🟢 Pass | 🔴 Fail | A `LET` operator with an operator parameter does not parse | tla-rs defect, fabracht/tla-rs#423 |
| 113 | 🟢 Pass | 🔴 Fail | `EXCEPT` outside the domain | [`tla-rs-001`](../findings/tla-rs/tla-rs-001.md) |
| 107 | 🟢 Pass | 🔴 Fail | `FALSE` as a subscript of `WF_`, `SF_` or `[A]_` | tla-rs defect, fabracht/tla-rs#429 |
| 92 | 🟢 Pass | 🔴 Fail | `UNCHANGED e` for an `e` that is not a variable does not parse | tla-rs defect, fabracht/tla-rs#357 and #367 |
| 87 | 🟢 Pass | 🔴 Fail | An unused `LET` definition or operator argument is evaluated | tla-rs defect, fabracht/tla-rs#296 |
| 61 | 🟢 Pass | 🔴 Fail | `ENABLED` in an initial assignment | [`tla-rs-002`](../findings/tla-rs/tla-rs-002.md) |
| 5 | 🟢 Pass | 🔴 Fail | `<<A>>_v` inside an action | tla-rs defect, fabracht/tla-rs#188 |
| 5 | 🟢 Pass | 🔴 Fail | Fairness evaluated for a property without a liveness part | [`tla-rs-007`](../findings/tla-rs/tla-rs-007.md) |
| 3 | 🟢 Pass | 🔴 Fail | `Q` of `FALSE ~> Q` evaluated | [`tla-rs-006`](../findings/tla-rs/tla-rs-006.md) |
| 7 | 🟢 Pass | 🔴 Fail | `ENABLED` or a subscript in a fairness condition or a property, 3 of them related to fabracht/tla-rs#436 | Not examined |
| 36 | 🔴 Fail | 🟢 Pass | `Int` or `Nat` compared with a finite set or held in a state | [`tla-rs-003`](../findings/tla-rs/tla-rs-003.md) |
| 19 | 🔴 Fail | 🟢 Pass | `Int` or `Nat` enumerated as `-100..100` or `0..100` | Preset: `--symbolic-integers` follows TLC |
| 14 | 🔴 Fail | 🟢 Pass | `0^0`, and an integer literal outside TLC's range | [`tla-rs-004`](../findings/tla-rs/tla-rs-004.md) |
| 5 | 🔴 Fail | 🟢 Pass | An error in `A` of `[][A]_v` on a step that leaves `v` unchanged | [`tla-rs-005`](../findings/tla-rs/tla-rs-005.md) |
| 4 | 🔴 Fail | 🟢 Pass | A constant `FALSE` invariant or a tautology, which TLC rejects | tla-rs defect, fabracht/tla-rs#438 and #439 |
| 1 | 🔴 Counterexample | 🟢 Pass | `<>IsFiniteSet(Int)`: `Int` is `-100..100` | Preset: `--symbolic-integers` follows TLC |

The first twelve rows are the 10,159 deviations where TLC passed and tla-rs exited 1, the others
the 79 where TLC failed or found a counterexample and tla-rs passed. Of the 11 entries where TLC
crashed and tla-rs passed, which the aggregator does not compare, 4 more are `tla-rs-003` and 3
more `tla-rs-004`. The upstream issues were opened by the tla-rs maintainer, several from earlier
FuzzTLA runs.

## IronTLA

[IronTLA](https://github.com/miolini/irontla) runs as the generic checker
([ADR 0033](../docs/decisions/0033-generic-checker.md)) with `generic/irontla.toml`, in its
interpreter, and states that it follows TLC's exit statuses, so every deviation it could avoid
is a finding. corpus105-irontla (`5b91dac`, TLC `308bdb6`, 50,000 entries with the recursion
library) adds no conformance document; the report is
[corpus105-irontla](../docs/reports/corpus105-irontla-pbt.md). IronTLA's `main` at `8909a10`
changes only documentation. These rows explain the 4,397 aggregator deviations:

| Deviations (of 4,397) | TLC | IronTLA | Cause | Assessment |
|---:|---|---|---|---|
| 2,317 | 🔴 Fail | 🟡 Counterexample, 🟢 Pass | Constant `FALSE` invariant or property, or a tautology, which TLC rejects | [`irontla-006`](../findings/irontla/irontla-006.md) |
| 884 | 🟡 Counterexample, 🟢 Pass | 🔴 Fail | A label with parameters does not parse | [`irontla-004`](../findings/irontla/irontla-004.md) |
| 402 | 🟡 Counterexample, 🟢 Pass | 🔴 Fail | Nested temporal operators are unsupported | [`irontla-005`](../findings/irontla/irontla-005.md) |
| 395 | 🟡 Counterexample, 🔴 Fail | 🟢 Pass, 🟡 Counterexample, 🔴 Fail | The state-level part of a property is not checked | [`irontla-002`](../findings/irontla/irontla-002.md) |
| 148 | 🟡 Counterexample, 🟢 Pass | 🔴 Fail | `ENABLED A` with a variable that `A` leaves unassigned | [`irontla-003`](../findings/irontla/irontla-003.md) |
| 83 | 🔴 Fail | 🟡 Counterexample, 🟢 Pass | `0^0`, a negative exponent or an integer outside TLC's range | [`irontla-007`](../findings/irontla/irontla-007.md) |
| 42 | 🟡 Counterexample, 🟢 Pass | 🔴 Fail | An unused operator argument is evaluated | [`irontla-009`](../findings/irontla/irontla-009.md) |
| 19 | 🔴 Fail | 🟡 Counterexample | Liveness checked after the search | [`irontla-013`](../findings/irontla/irontla-013.md) |
| 18 | 🔴 Fail | 🟢 Pass, 🟡 Counterexample | `A` of `[][A]_v` not evaluated on steps that leave `v` unchanged | [`irontla-012`](../findings/irontla/irontla-012.md) |
| 16 | 🔴 Fail | 🟢 Pass, 🟡 Counterexample | A `CASE` without a true arm in an action is `FALSE` | [`irontla-011`](../findings/irontla/irontla-011.md) |
| 13 | 🟡 Counterexample, 🟢 Pass | 🔴 Fail | `Nat` or `Int` as a value is undefined | [`irontla-008`](../findings/irontla/irontla-008.md) |
| 9 | 🔴 Fail | 🟡 Counterexample, 🟢 Pass | `{} \subseteq S` does not evaluate `S` | [`irontla-014`](../findings/irontla/irontla-014.md) |
| 3 | 🟢 Pass | 🟢 Pass, fewer states | `[A]_c` with a constant `c` is `FALSE` in an action | [`irontla-001`](../findings/irontla/irontla-001.md) |
| 48 | mixed | mixed | A `CASE` without a true arm that IronTLA does not reach (8), and 40 not attributed to one class, 33 of them with constructs of the rows above or of [`irontla-010`](../findings/irontla/irontla-010.md) | Not examined further |

IronTLA also rejects a definition of `:=`, so it cannot read `Apalache.tla`
([`irontla-015`](../findings/irontla/irontla-015.md)); the preset sets `apalache = false`.

## ttla

[ttla](https://github.com/voiys/tiger-tla) runs as the generic checker
([ADR 0033](../docs/decisions/0033-generic-checker.md)) with `generic/ttla.toml`, and accepts
TLC's command-line flags and exit codes, so every deviation it could avoid is a finding.
corpus105-ttla (`a4fd43b`, TLC `308bdb6`, 256,751 entries with the recursion library, folds and
variants) adds no conformance document; the report is
[corpus105-ttla](../docs/reports/corpus105-ttla-pbt.md). ttla's `main` at `402143f` changes
only documentation, benchmarks, packaging and the agent skill text. These rows explain the 437
aggregator deviations:

| Deviations (of 437) | TLC | ttla | Cause | Assessment |
|---:|---|---|---|---|
| 135 | 🟡 Counterexample, 🟢 Pass | 🔴 Fail | A state-level property evaluated before the search, as a constant | [`ttla-002`](../findings/ttla/ttla-002.md) |
| 72 | 🔴 Fail | 🟡 Counterexample, 🟢 Pass | A property's state predicates evaluated after TLC does | [`ttla-005`](../findings/ttla/ttla-005.md) |
| 41 | 🔴 Fail | 🟢 Pass, 🟡 Counterexample | A `RECURSIVE` operator's disjunction in an action stops at the first true disjunct | [`ttla-004`](../findings/ttla/ttla-004.md) |
| 28 | 🔴 Fail | 🟢 Pass, 🟡 Counterexample | A property over an empty or constant set, which TLC rejects | [`ttla-008`](../findings/ttla/ttla-008.md) |
| 19 | 🟡 Counterexample | 🔴 Fail | Every successor computed before any is checked | [`ttla-010`](../findings/ttla/ttla-010.md) |
| 16 | 🔴 Fail | 🟡 Counterexample | The bound of `\E` with a false body is not evaluated | [`ttla-009`](../findings/ttla/ttla-009.md) |
| 5 | 🟢 Pass, 🟡 Counterexample | 🔴 Fail | A filter over a fold's accumulator is not enumerable | [`ttla-003`](../findings/ttla/ttla-003.md) |
| 4 | 🟢 Pass, 🟡 Counterexample | 🔴 Fail | The value of a variant is evaluated where TLC defers it | [`ttla-006`](../findings/ttla/ttla-006.md) |
| 4 | mixed | mixed | `IsFiniteSet` of an infinite set fails | [`ttla-007`](../findings/ttla/ttla-007.md) |
| 113 | 🟡 Counterexample, 🟢 Pass, 🔴 Fail | 🔴 Fail, 🟡 Counterexample, 🟢 Pass | 19 errors while checking liveness, and 94 mostly evaluation errors that TLC does not reach | Not examined further |

ttla also panics when an invariant fails in a successor beside a liveness property
([`ttla-001`](../findings/ttla/ttla-001.md)), on 57 entries where TLC failed or crashed, which
the aggregator does not compare.

ttla `v0.11.0` (`26669a8`, [PR #515](https://github.com/tlaplus/model-checker-hardening/pull/515))
gives TLC's result on `ttla-001`, `ttla-007` and `ttla-009` and on the state-level property
cases of `ttla-002`: 134 of the 437 deviations above now agree with TLC. The instantiated-module
case of `ttla-002`, `ttla-003` to `ttla-006`, `ttla-008` and `ttla-010` remain.

## Cross-check of the generic checkers

The [cross-check](../docs/reports/cross-check-generic-checkers.md) runs each generic checker's
findings on the others. It and the regression tests add two conformance documents, from
hand-written modules:

| TLC | Generic checkers | Short title | Assessment |
|---|---|---|---|
| 🔴 Fail | 🟢 Pass: Manyan, ttla, tlx, tla-rs, IronTLA; 🔴 Fail: everystate, WarpSpec | [Function with an empty bound and an infinite one](function-over-empty-product.md) | TLC representation limit |
| 🟢 Pass | 🟢 Pass: Manyan, ttla, tlx, everystate, tla-rs; 🔴 Fail: WarpSpec, IronTLA | [Liveness tableau larger than WarpSpec's node limit](liveness-tableau-node-limit.md) | WarpSpec implementation limit |

## Reproducing a corpus entry

`fuzztla print` renders an entry with the generator settings it is given, so
`--corpus <dir>` is required to reproduce what the workflow checked. Without it
the defaults apply and an entry that declares action operators prints a module
missing them, and since integer literals decode around the corpus's
`integer_base`, an entry can print different constants. Either parses and
checks but is not the input the corpus recorded.
Three corpus14 entries were first mis-triaged that way: the truncated modules
made two deviations disappear and changed the diagnostic of a third.
