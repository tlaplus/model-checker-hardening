---- MODULE EmptyRange ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x' \in [STRING -> {}] \union {1}
Spec == Init /\ [][Next]_x
====
