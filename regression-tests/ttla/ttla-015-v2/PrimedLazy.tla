---- MODULE PrimedLazy ----
EXTENDS Integers
VARIABLE x, y
Init == x = 0 /\ y = 0
Next == x < 2 /\ x' = x + 1 /\ y' = y
Spec == Init /\ [][Next]_<<x, y>>
Inv == ENABLED (<<[t \in {1} |-> x], 1>>'[2] = 1)
====
