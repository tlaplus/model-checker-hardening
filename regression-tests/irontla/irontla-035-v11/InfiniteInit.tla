---- MODULE InfiniteInit ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' \in Nat
Spec == Init /\ [][Next]_x
Inv == x < 5
====
