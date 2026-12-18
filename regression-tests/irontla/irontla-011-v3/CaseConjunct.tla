---- MODULE CaseConjunct ----
EXTENDS Integers
VARIABLE x
Init == x \in {0} /\ (CASE x = 1 -> TRUE)
Next == x < 2 /\ x' = x + 1 /\ (CASE x = 7 -> TRUE)
Inv == TRUE
====
