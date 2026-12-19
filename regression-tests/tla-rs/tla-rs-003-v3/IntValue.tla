---- MODULE IntValue ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == {1} \in {Nat, {1}}
====
