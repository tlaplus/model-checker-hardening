---- MODULE InfiniteInit ----
EXTENDS Integers
VARIABLE x
Init == x \in {q \in Nat : q < 2}
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
====
