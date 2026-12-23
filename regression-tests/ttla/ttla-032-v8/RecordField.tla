---- MODULE RecordField ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == [a |-> [i \in {1, 2} |-> <<1>>[i]], b |-> 5].a[1] = 1
====
