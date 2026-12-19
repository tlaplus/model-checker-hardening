---- MODULE NextDomain ----
EXTENDS Naturals
VARIABLE x
Init == x = 0
Next == x' = [r \in {TRUE} |-> 1][FALSE]
Spec == Init /\ [][Next]_x
====
