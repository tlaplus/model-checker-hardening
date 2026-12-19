---- MODULE CaseConjunct ----
EXTENDS Integers
VARIABLE x
Init == x = 0 /\ (CASE FALSE -> TRUE)
Next == x < 2 /\ x' = x + 1 /\ (CASE x = 7 -> TRUE)
Inv == TRUE
====
