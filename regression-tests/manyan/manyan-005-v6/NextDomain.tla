---- MODULE NextDomain ----
EXTENDS Naturals
VARIABLE x
Init == x = 0
Next == x' = [a |-> 1, b |-> 2]["c"]
Spec == Init /\ [][Next]_x
====
