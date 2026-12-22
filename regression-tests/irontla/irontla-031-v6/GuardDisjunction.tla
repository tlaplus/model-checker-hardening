---- MODULE GuardDisjunction ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ (TRUE => (TRUE \/ <<1>>[2] = 1)) /\ x' = x + 1
Spec == Init /\ [][Next]_x
====
