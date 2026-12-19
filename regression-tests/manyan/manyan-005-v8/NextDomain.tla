---- MODULE NextDomain ----
EXTENDS Naturals
VARIABLE x
Init == x = [r \in {"a", "b"} |-> 1]["c"]
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
====
