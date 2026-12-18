---- MODULE WfSub ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == []<><<FALSE>>_(<<10, 20>>[x + 3])
====
