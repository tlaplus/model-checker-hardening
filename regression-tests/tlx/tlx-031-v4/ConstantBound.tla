---- MODULE ConstantBound ----
EXTENDS Integers
VARIABLES x, y
Init == x = 0 /\ y = 0
Next == x < 2 /\ y' \in 1..40000 /\ x' = x + 1
Inv == y = 0
====
