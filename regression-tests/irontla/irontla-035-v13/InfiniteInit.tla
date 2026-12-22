---- MODULE InfiniteInit ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == \E q \in Nat : x' = q
Spec == Init /\ [][Next]_x
====
