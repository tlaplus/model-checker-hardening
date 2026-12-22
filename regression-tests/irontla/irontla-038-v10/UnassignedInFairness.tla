---- MODULE UnassignedInFairness ----
EXTENDS Integers
VARIABLES x, y
Init == x = 0 /\ y = 0
Next == UNCHANGED <<x, y>>
Spec == Init /\ [][Next]_<<x, y>>
Prop == WF_FALSE(x < 1)
====
