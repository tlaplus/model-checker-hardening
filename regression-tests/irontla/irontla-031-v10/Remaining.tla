---- MODULE Remaining ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x < 2 /\ (LET g == x < 5 \/ <<1>>[2] = 1 IN g) /\ x' = x + 1
Spec == Init /\ [][Next]_x
====
