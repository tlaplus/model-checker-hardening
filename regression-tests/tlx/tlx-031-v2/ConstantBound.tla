---- MODULE ConstantBound ----
EXTENDS Integers
VARIABLES x, y
Init == x = 0 /\ y = 0
Next == \E a, b \in 1..200 : x < 2 /\ y' = 200 * a + b /\ x' = x + 1
Inv == y = 0
====
