---- MODULE CaseConjunct ----
EXTENDS Integers
VARIABLE x
Init == x = (CASE FALSE -> 0)
Next == x < 2 /\ x' = x + 1 /\ (CASE x = 7 -> TRUE)
Inv == TRUE
====
