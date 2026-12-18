---- MODULE Fair ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x /\ WF_x(<<TRUE, FALSE>>[x] /\ x' = x + 1)
Prop == [][x' >= x]_x
====
