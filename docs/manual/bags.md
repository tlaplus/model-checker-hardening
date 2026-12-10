# The Bags overrides

TLC evaluates the operators of the standard module `Bags` by Java overrides, not by their
TLA<sup>+</sup> definitions. A Bags campaign compares the overrides with the definitions
they override ([ADR 0035](../decisions/0035-tlc-internal-defect-classes.md) §5). Each
library operator comes as a pair of modules, linked by diff as for
[recursive operators](recursive-operators.md):

- `BagsTLC` extends `Bags`, so the parser and TLC apply the overrides;
- `BagsApalache` copies the definitions of `Bags.tla`, with folds where `Bags.tla`
  recurses, and types the generated calls.

The aggregator compares TLC's verdict with Apalache's.

## 1. Setting up a corpus

```sh
./bin/fuzztla init --how=pbt --corpus corpus-bags --library libraries/bags.toml
./bin/fuzztla run --corpus corpus-bags
```

`init` copies `libraries/bags/` into `<corpus>/tla/bags/`.

## 2. Operators

| Library operator | `Bags` operator |
| --- | --- |
| `SetOfBag(B)` | `BagToSet(B)` |
| `BagOfSet(S)` | `SetToBag(S)` |
| `InBag(e, B)` | `BagIn(e, B)` |
| `CopiesOf(e, B)` | `CopiesIn(e, B)` |
| `BagSum(B1, B2)` | `Positive(B1) (+) Positive(B2)` |
| `BagMinus(B1, B2)` | `B1 (-) B2` |
| `BagUnionAll(S)` | `BagUnion(S)` |
| `IsSubBag(B1, B2)` | `B1 \sqsubseteq B2` |
| `BagSize(B)` | `BagCardinality(Positive(B))` |

- **Bag arguments are any function into `Int`.** The generator draws them that way, so
  counts of zero and below occur. The definitions are defined on such functions, and
  the overrides should agree with them.
- **`Positive(B)` keeps the positive counts.** The overrides of `(+)` and
  `BagCardinality` reject any other function, which would decide most entries that
  apply either operator, so both modules pass them `Positive(B)`.
- **`SubBag` is left out,** since its result is a power set.

## 3. What a campaign finds

On TLC `ee917f6`, `IsSubBag` and `InBag` deviate from the definitions on zero counts,
and `IsSubBag` overflows on 32-bit counts
([toddlipcon/tlaplus-bugs](https://github.com/toddlipcon/tlaplus-bugs/tree/main/bugs) 20).
Until known-defect signatures quarantine these, a campaign reports them repeatedly.

`src/test/resources/bags/BagsPairs.tla` checks that TLC finds both modules equal on
bags. Add a new operator there too.
