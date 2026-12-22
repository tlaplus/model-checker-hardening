---- MODULE FilterMembership ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x \notin {y \in {5} : <<1>>[2] = y} /\ x' = x + 1
Spec == Init /\ [][Next]_x
====
