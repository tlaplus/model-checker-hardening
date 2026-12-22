---- MODULE FilterMembership ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == \A S \in {{y \in {5} : <<1>>[2] = y}} : x \notin S
====
