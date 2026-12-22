---- MODULE InfiniteInit ----
EXTENDS Integers
VARIABLE x
Init == x \in Int
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
====
