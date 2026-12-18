---- MODULE LetTemporal ----
EXTENDS Naturals
VARIABLE x
Q == <>(x = 3)
Init == x = 0
Next == x < 3 /\ x' = x + 1
Spec == Init /\ [][Next]_x
P == [](LET y == x IN <>(y = 3))
====
