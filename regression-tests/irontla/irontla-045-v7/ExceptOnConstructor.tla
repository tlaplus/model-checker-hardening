---- MODULE ExceptOnConstructor ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = [i \in {1, 2} |-> 0]
Next == x' = [x EXCEPT ![1] = 1]
Spec == Init /\ [][Next]_x
====
