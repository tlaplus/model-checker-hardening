---- MODULE RecordField ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
G(r) == r.b
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == G([a |-> [i \in {1} |-> <<1>>[2]], b |-> 5]) = 5
====
