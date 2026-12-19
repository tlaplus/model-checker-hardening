---- MODULE ExceptApply ----
EXTENDS Naturals
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == [[i \in {1, 2} |-> 0] EXCEPT ![0] = 1] = [i \in {1, 2} |-> 0]
====
