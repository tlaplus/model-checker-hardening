---- MODULE BoxWf ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == x = 1
Prop == [](WF_x(CASE FALSE -> TRUE))
====
