---- MODULE ExceptOutside ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == [[n \in {0, 1} |-> n] EXCEPT ![7] = 3] = [n \in {0, 1} |-> n]
====
