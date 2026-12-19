---- MODULE EnabledUnassigned ----
EXTENDS Integers
VARIABLES x, y
Init == x = 0 /\ y = 0
Next == x < 2 /\ x' = x + 1 /\ UNCHANGED y
Inv == ENABLED (FALSE => FALSE)
====
