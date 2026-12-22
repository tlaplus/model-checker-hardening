---- MODULE FairnessError ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == WF_x(<<1>>[2] = 1 /\ x' = x + 1)
====
