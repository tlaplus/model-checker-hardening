---- MODULE Remaining ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == (x < 2 /\ x' = x + 1) \/ (\E a \in {}, b \in <<1>>[2] : x' = a)
Spec == Init /\ [][Next]_x
====
