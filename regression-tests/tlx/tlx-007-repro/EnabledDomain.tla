---- MODULE EnabledDomain ----
VARIABLES x, b
Init == x = 0 /\ b = FALSE
Next == x = 0 /\ x' = 1 /\ b' = ENABLED ([i \in {1} |-> i = 2][2])
Inv == b = FALSE
====
