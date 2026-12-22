---- MODULE LivenessError ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' = 1 - x
Spec == Init /\ [][Next]_x
Prop == <>[][x' = x]_(<<1>>[2])
====
