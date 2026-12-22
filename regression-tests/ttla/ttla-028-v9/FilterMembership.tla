---- MODULE FilterMembership ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == x \notin {y \in Nat : y > 3 /\ <<1>>[2] = y}
====
