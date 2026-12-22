---- MODULE InfiniteInit ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' \in 5
Spec == Init /\ [][Next]_x
====
