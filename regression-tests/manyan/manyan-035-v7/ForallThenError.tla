---- MODULE ForallThenError ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == (\A i \in 1 .. 1000000 : TRUE) /\ x' = 1
====
