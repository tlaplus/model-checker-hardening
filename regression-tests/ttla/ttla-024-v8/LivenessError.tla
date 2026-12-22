---- MODULE LivenessError ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == <>[][x' = x + 5]_(<<1>>[x + 1])
====
