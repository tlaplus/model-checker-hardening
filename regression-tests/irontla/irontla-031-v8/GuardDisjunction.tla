---- MODULE GuardDisjunction ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ (\E q \in {1, 2} : <<1>>[q] = 1) /\ x' = x + 1
Spec == Init /\ [][Next]_x
====
