---- MODULE ZeroPower ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == 1000000 * 1000000 > 0
====
