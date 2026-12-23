---- MODULE ExceptOnConstructor ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
F == [i \in {1, 2} |-> 0]
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == [F EXCEPT ![1] = 1][1] = 1
====
