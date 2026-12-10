------------------------------ MODULE BagsTLC ------------------------------
(***************************************************************************)
(* The operators of the standard module Bags under the names of            *)
(* BagsApalache (ADR 0035 section 5). TLC evaluates the Java overrides of  *)
(* Bags; BagsApalache copies the definitions they override.                *)
(***************************************************************************)
EXTENDS Bags, Integers

\* The bag of the positive counts of B, as in BagsApalache.
Positive(B) == [e \in {d \in DOMAIN B : B[d] > 0} |-> B[e]]

SetOfBag(B) == BagToSet(B)

BagOfSet(S) == SetToBag(S)

InBag(e, B) == BagIn(e, B)

CopiesOf(e, B) == CopiesIn(e, B)

BagSum(B1, B2) == Positive(B1) (+) Positive(B2)

BagMinus(B1, B2) == B1 (-) B2

BagUnionAll(S) == BagUnion(S)

IsSubBag(B1, B2) == B1 \sqsubseteq B2

BagSize(B) == BagCardinality(Positive(B))
=============================================================================
