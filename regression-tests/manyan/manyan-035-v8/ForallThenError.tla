---- MODULE ForallThenError ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' = CHOOSE n \in {} : TRUE /\ (\A s \in SUBSET (1 .. 19) : TRUE)
====
