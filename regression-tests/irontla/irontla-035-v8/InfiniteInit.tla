---- MODULE InfiniteInit ----
EXTENDS Integers
VARIABLE x
Init == x \in SUBSET Nat
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
====
