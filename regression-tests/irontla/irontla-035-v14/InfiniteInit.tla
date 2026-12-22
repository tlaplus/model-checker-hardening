---- MODULE InfiniteInit ----
EXTENDS Integers
VARIABLE x
Init == x \in 0..1
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
====
