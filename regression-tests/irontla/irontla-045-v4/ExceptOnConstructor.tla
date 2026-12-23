---- MODULE ExceptOnConstructor ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == [[i \in {1, 2} |-> x] EXCEPT ![2] = @ + 1][2] = x + 1
====
