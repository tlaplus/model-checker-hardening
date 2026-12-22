---- MODULE ErrorBeforeViolation ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == x < 2
Prop == <>(x = 2) => <>(<<1>>[x + 1] = 2)
====
