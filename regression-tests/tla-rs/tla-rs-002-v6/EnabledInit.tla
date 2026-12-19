---- MODULE EnabledInit ----
EXTENDS Integers
VARIABLES x, y
Init == x = 0 /\ y = TRUE /\ ENABLED (x' = 1)
Next == x < 2 /\ x' = x + 1 /\ UNCHANGED y
Inv == y = TRUE
====
