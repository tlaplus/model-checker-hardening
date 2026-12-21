---- MODULE ForallThenError ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == (\A i \in 1 .. 50000 : TRUE) /\ x' = CHOOSE n \in {} : TRUE
====
