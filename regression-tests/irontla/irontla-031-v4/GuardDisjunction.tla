---- MODULE GuardDisjunction ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == (TRUE \/ <<1>>[2] = 1) /\ FALSE /\ x' = x + 1
Spec == Init /\ [][Next]_x
====
