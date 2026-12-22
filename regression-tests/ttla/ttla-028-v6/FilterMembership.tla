---- MODULE FilterMembership ----
EXTENDS Integers
VARIABLE x
Init == x \in {0} /\ x \notin {y \in {5} : <<1>>[2] = y}
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
====
