---- MODULE UnneededFairness ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == WF_(<<10, 20>>[x + 3])(FALSE)
====
