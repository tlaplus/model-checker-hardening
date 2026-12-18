---- MODULE ZeroPower ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == -2147483648 - 1 < 0
====
