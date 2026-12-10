------------------------------ MODULE BagsPairs ------------------------------
(***************************************************************************)
(* The pairwise self-test of libraries/bags (ADR 0035 section 5): TLC      *)
(* evaluates both modules of every diff-linked operator and asserts that   *)
(* they agree on bags, functions into positive counts, including the empty *)
(* bag. Functions that are no bags, which fuzzing generates, are left out: *)
(* there the overrides may deviate. A false assumption names the line of  *)
(* the operator whose pair disagrees. Spec and Inv only let the fuzztla    *)
(* TLC worker check this module.                                           *)
(***************************************************************************)
EXTENDS Integers

T == INSTANCE BagsTLC
A == INSTANCE BagsApalache

Elements == {1, 2, 3}
Bags == UNION {[D -> 1..2] : D \in SUBSET Elements}
SetsOfBags == SUBSET {[e \in {1} |-> 1], [e \in {1, 2} |-> 2], [e \in {} |-> 1]}

ASSUME \A B \in Bags : T!SetOfBag(B) = A!SetOfBag(B)
ASSUME \A S \in SUBSET Elements : T!BagOfSet(S) = A!BagOfSet(S)
ASSUME \A B \in Bags, e \in Elements : T!InBag(e, B) = A!InBag(e, B)
ASSUME \A B \in Bags, e \in Elements : T!CopiesOf(e, B) = A!CopiesOf(e, B)
ASSUME \A B1, B2 \in Bags : T!BagSum(B1, B2) = A!BagSum(B1, B2)
ASSUME \A B1, B2 \in Bags : T!BagMinus(B1, B2) = A!BagMinus(B1, B2)
ASSUME \A S \in SetsOfBags : T!BagUnionAll(S) = A!BagUnionAll(S)
ASSUME \A B1, B2 \in Bags : T!IsSubBag(B1, B2) = A!IsSubBag(B1, B2)
ASSUME \A B \in Bags : T!BagSize(B) = A!BagSize(B)

VARIABLE checked
Spec == checked = TRUE /\ [][UNCHANGED checked]_checked
Inv == checked
=============================================================================
