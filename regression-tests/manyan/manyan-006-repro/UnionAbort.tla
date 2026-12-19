---- MODULE UnionAbort ----
EXTENDS Naturals
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == (CHOOSE f \in {[b \in {TRUE} |-> [r \in {1, 2} |-> 0]][TRUE]} \cup {<<0>>} : FALSE)[x] = 0
====
