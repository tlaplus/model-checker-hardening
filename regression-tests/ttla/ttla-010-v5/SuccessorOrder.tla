---- MODULE SuccessorOrder ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x' \in {x + 1, 5}
Inv == IF x = 5 THEN <<>>[1] = 1 ELSE x < 1
====
