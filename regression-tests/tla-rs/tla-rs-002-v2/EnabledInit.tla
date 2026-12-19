---- MODULE EnabledInit ----
EXTENDS Integers
VARIABLES x, y
Init == y = ENABLED (x' = 1) /\ x = 0
Next == x < 2 /\ x' = x + 1 /\ UNCHANGED y
Inv == y = TRUE
====
