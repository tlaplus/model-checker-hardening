---- MODULE NextDomain ----
EXTENDS Naturals
VARIABLE x
Init == x = 0
Next == x' = [r \in {{1}} |-> 1][{2}]
Spec == Init /\ [][Next]_x
====
