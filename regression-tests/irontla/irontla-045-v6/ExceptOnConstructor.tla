---- MODULE ExceptOnConstructor ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == DOMAIN [[i \in {1, 2} |-> 0] EXCEPT ![1] = 1] = {1, 2}
====
