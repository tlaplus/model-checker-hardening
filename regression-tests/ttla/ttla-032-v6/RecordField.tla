---- MODULE RecordField ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + [a |-> [i \in {1} |-> <<1>>[2]], b |-> 1].b
Spec == Init /\ [][Next]_x
====
