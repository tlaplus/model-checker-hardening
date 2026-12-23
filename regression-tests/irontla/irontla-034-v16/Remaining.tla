---- MODULE Remaining ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x /\ SF_x(<<1, 2>>[x + 1] = 1 /\ x' = x + 1)
Prop == <>(x = 0)
====
