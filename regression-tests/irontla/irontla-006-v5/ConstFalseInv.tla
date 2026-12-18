---- MODULE ConstFalseInv ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == FALSE
Prop == []TRUE /\ FALSE
====
