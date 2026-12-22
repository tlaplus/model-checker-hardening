---- MODULE GuardDisjunction ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ (x = 0 \/ <<1>>[2] = 1) /\ x' = x + 1
Spec == Init /\ [][Next]_x
====
