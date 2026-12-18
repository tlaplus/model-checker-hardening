---- MODULE NatValue ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == Int \cap {1, 2} = {1, 2}
====
