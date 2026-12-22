---- MODULE InfiniteInit ----
EXTENDS Integers
VARIABLE x
Init == x \in Nat /\ x < 2
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
====
