---- MODULE UnassignedInFairness ----
EXTENDS Integers
VARIABLES x, y
Init == x = 0 /\ y = 0
Next == x < 3 /\ x' = x + 1 /\ y' = y
Spec == Init /\ [][Next]_<<x, y>>
Prop == WF_y(y < 1 /\ y' = y + 1)
====
