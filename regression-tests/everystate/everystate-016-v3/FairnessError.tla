---- MODULE FairnessError ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == WF_x(x < 5 /\ <<1>>[x + 1] = 1 /\ x' = x + 1)
====
