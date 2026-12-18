---- MODULE LetTemporal ----
EXTENDS Naturals
VARIABLE x
Q == <>(x = 3)
Init == x = 0
Next == x < 3 /\ x' = x + 1
Spec == Init /\ [][Next]_x
P == (LET c == 1 IN x = 1) ~> (x = 3)
====
