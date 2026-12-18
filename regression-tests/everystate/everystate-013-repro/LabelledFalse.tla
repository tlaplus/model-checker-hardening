---- MODULE LabelledFalse ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Never(v) == FALSE
Pick(a, b) == b
Prop == [](x >= 0) /\ lbl :: FALSE
====
