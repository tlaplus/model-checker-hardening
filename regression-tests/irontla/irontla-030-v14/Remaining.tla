---- MODULE Remaining ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == [a |-> DOMAIN [i \in {1} |-> <<1>>[2]], b |-> 5].b = 5
====
