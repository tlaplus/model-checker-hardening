---------------------------- MODULE BagsApalache ----------------------------
(***************************************************************************)
(* The definitions of the standard module Bags (ADR 0035 section 5), with  *)
(* folds where Bags.tla recurses, as Apalache evaluates them. BagsTLC      *)
(* applies the same operators of Bags itself, whose Java overrides TLC     *)
(* evaluates. A bag is a function into Int; the definitions also apply to  *)
(* functions that are no bags, with zero or negative counts, and so must   *)
(* the overrides. Fuzztla typechecks this module, so its signatures type   *)
(* the generated calls.                                                    *)
(***************************************************************************)
EXTENDS Integers, Apalache

\* The bag of the positive counts of B. TLC's overrides of (+) and BagCardinality reject a
\* function that is no bag, so both modules pass them this bag instead.
\* @type: (a -> Int) => (a -> Int);
Positive(B) == [e \in {d \in DOMAIN B : B[d] > 0} |-> B[e]]

\* @type: (a -> Int) => Set(a);
SetOfBag(B) == DOMAIN B

\* @type: Set(a) => (a -> Int);
BagOfSet(S) == [e \in S |-> 1]

\* @type: (a, a -> Int) => Bool;
InBag(e, B) == e \in DOMAIN B

\* @type: (a, a -> Int) => Int;
CopiesOf(e, B) == IF e \in DOMAIN B THEN B[e] ELSE 0

\* Positive(B1) (+) Positive(B2)
\* @type: (a -> Int, a -> Int) => (a -> Int);
BagSum(B1, B2) ==
    LET P1 == Positive(B1)
        P2 == Positive(B2)
    IN [e \in (DOMAIN P1) \union (DOMAIN P2) |->
            (IF e \in DOMAIN P1 THEN P1[e] ELSE 0) + (IF e \in DOMAIN P2 THEN P2[e] ELSE 0)]

\* B1 (-) B2
\* @type: (a -> Int, a -> Int) => (a -> Int);
BagMinus(B1, B2) ==
    LET B == [e \in DOMAIN B1 |-> IF e \in DOMAIN B2 THEN B1[e] - B2[e] ELSE B1[e]]
    IN [e \in {d \in DOMAIN B : B[d] > 0} |-> B[e]]

\* BagUnion(S): Bags.tla sums the counts of e over the bags of S.
\* @type: Set(a -> Int) => (a -> Int);
BagUnionAll(S) ==
    [e \in UNION {DOMAIN B : B \in S} |->
        LET \* @type: (Int, a -> Int) => Int;
            Add(sum, B) == sum + (IF e \in DOMAIN B THEN B[e] ELSE 0)
        IN ApaFoldSet(Add, 0, S)]

\* B1 \sqsubseteq B2
\* @type: (a -> Int, a -> Int) => Bool;
IsSubBag(B1, B2) ==
    /\ (DOMAIN B1) \subseteq (DOMAIN B2)
    /\ \A e \in DOMAIN B1 : B1[e] <= B2[e]

\* BagCardinality(Positive(B)): Bags.tla sums the counts.
\* @type: (a -> Int) => Int;
BagSize(B) ==
    LET P == Positive(B)
        \* @type: (Int, a) => Int;
        Add(sum, e) == sum + P[e]
    IN ApaFoldSet(Add, 0, DOMAIN P)
=============================================================================
