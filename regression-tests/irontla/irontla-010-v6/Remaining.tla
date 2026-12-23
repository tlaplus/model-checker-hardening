---- MODULE Remaining ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1 /\ \E i \in {0, 1} : (i = 0 \/ <<1>>[2] = i)
Spec == Init /\ [][Next]_x
====
