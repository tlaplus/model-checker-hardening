---- MODULE ActionErrorInLiveness ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == WF_(<<1>>[x + 1])(x < 2 /\ x' = x + 1)
====
