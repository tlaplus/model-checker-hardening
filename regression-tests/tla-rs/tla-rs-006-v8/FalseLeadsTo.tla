---- MODULE FalseLeadsTo ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == IF x = 0 THEN <>(x = 2) ELSE <>(<<TRUE>>[x] = TRUE)
====
