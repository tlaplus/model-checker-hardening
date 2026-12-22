---- MODULE GuardDisjunction ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ (IF TRUE \/ <<1>>[2] = 1 THEN x' = x + 1 ELSE FALSE)
Spec == Init /\ [][Next]_x
====
