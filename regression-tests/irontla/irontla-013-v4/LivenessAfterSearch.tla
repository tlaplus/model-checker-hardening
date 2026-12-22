---- MODULE LivenessAfterSearch ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x < 3 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == x < 0
Prop == <>(<<TRUE>>[x])
====
