---- MODULE Remaining ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x' = 0
Spec == Init /\ [][Next]_x
Inv == \E s \in SUBSET (1..24) : s = {}
====
