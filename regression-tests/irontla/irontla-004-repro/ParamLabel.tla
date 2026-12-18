---- MODULE ParamLabel ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == \A i \in {1, 2} : lbl(i) :: x < 5 + i
====
