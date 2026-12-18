---- MODULE SuccessorOrder ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == \E i \in {1, 2} : x' = IF i = 2 THEN x + 1 ELSE <<>>[1]
Inv == x < 1
====
