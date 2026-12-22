---- MODULE InfiniteInit ----
EXTENDS Integers
VARIABLE x
Init == \E q \in Nat : x = q
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
====
