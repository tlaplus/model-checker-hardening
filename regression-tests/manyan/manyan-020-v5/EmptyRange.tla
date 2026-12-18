---- MODULE EmptyRange ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' \in [STRING -> {}]
Spec == Init /\ [][Next]_x
====
