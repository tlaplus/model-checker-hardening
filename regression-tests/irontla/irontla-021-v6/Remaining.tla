---- MODULE Remaining ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
V(a) == LET b == a IN <<b>>
Init == x = 0
Next == UNCHANGED V(x) /\ x' = x
Spec == Init /\ [][Next]_x
====
