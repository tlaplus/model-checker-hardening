---- MODULE CaseConjunct ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1 /\ (CASE FALSE -> FALSE)
Inv == TRUE
====
