---- MODULE Remaining ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
F(v) == 1 = 2
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == F(x)
====
