---- MODULE EmptyRange ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == \E f \in [STRING -> {}] : x' = 1
Spec == Init /\ [][Next]_x
====
