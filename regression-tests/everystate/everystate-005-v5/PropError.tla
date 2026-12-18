---- MODULE PropError ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == (x < 2 /\ x' = x + 1) \/ UNCHANGED x
Spec == Init /\ [][Next]_x
Prop == <>(<<1>>[x + 2] = 1)
Inv == TRUE
====
