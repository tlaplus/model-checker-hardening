---- MODULE UnassignedInFairness ----
EXTENDS Integers
VARIABLES x, y
Init == x = 0 /\ y = 0
Next == UNCHANGED <<x, y>>
Spec == Init /\ [][Next]_<<x, y>>
Prop == SF_x(x < 1 /\ x' = x + 1)
====
