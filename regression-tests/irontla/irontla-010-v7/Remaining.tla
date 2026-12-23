---- MODULE Remaining ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0 /\ (\E i \in {1, 2} : <<1>>[i] = 1)
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
====
