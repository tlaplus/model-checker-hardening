---- MODULE InfiniteInit ----
EXTENDS Integers
VARIABLE x
Init == x \in [{1} -> Nat]
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
====
