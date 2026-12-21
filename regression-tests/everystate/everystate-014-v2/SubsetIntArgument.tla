---- MODULE SubsetIntArgument ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == [e \in {SUBSET Nat} |-> TRUE][SUBSET Nat]
====
