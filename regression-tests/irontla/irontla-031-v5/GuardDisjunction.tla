---- MODULE GuardDisjunction ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == (x = 0 \/ <<1>>[2] = 1) /\ x' = x + 1 /\ x = 7
Spec == Init /\ [][Next]_x
====
