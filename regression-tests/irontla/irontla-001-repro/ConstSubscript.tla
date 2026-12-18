---- MODULE ConstSubscript ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 3 /\ x' = x + 1 /\ [FALSE]_FALSE
Inv == x < 2
====
