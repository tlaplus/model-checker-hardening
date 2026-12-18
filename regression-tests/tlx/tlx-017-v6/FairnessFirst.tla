---- MODULE FairnessFirst ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == TRUE
Prop == [](WF_x(x < 2 /\ x' = x + 1))
====
