---- MODULE InfiniteInit ----
EXTENDS Integers
VARIABLE x
Init == x \in Nat \cup {1}
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
====
