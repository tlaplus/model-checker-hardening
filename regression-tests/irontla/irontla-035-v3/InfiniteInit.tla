---- MODULE InfiniteInit ----
EXTENDS Integers
VARIABLE x
Init == x \in 5
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
====
