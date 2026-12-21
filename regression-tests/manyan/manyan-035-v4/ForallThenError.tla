---- MODULE ForallThenError ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == (\A s \in SUBSET (1 .. 16) : TRUE) /\ x' = CHOOSE n \in {} : TRUE
====
