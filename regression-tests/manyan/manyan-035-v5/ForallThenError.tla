---- MODULE ForallThenError ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == (\A s \in SUBSET (1 .. 19) : TRUE) /\ x' = 1 \div 0
====
