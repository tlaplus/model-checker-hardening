---- MODULE NextDomain ----
EXTENDS Naturals
VARIABLE x
Init == x = 0
Next == x' = [r \in {"a"} |-> 1]["c"]
Spec == Init /\ [][Next]_x
====
