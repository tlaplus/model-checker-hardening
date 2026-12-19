---- MODULE EmptyRange ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x' = IF [STRING -> {}] = {} THEN 1 ELSE 2
Spec == Init /\ [][Next]_x
====
