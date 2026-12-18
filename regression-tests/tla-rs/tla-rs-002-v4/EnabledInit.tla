---- MODULE EnabledInit ----
EXTENDS Integers
VARIABLES x, y
Init == x = 0 /\ y = IF ENABLED (x' = 1) THEN TRUE ELSE FALSE
Next == x < 2 /\ x' = x + 1 /\ UNCHANGED y
Inv == y = TRUE
====
