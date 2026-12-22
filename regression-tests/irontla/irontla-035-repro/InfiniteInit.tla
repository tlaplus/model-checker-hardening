---- MODULE InfiniteInit ----
EXTENDS Integers
VARIABLE x
Init == x \in Nat
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == x < 5
====
