---- MODULE FuzzInput ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == (x < 2 /\ x' = x + 1) \/ UNCHANGED x
Spec == Init /\ [][Next]_x
Prop == WF_x(x' = <<>>[x + 1])
====
