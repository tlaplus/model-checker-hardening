---- MODULE Remaining ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == []WF_x(x' = x + 1) => <>(x = 2)
====
