---- MODULE UnionAbort ----
EXTENDS Naturals
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == x \in {[b \in {TRUE} |-> [r \in {1, 2} |-> 0]][TRUE]} \cup {<<0>>}
====
