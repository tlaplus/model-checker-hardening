---- MODULE ForallThenError ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == (\E s \in SUBSET (1 .. 19) : s = 1 .. 19) /\ x' = CHOOSE n \in {} : TRUE
====
