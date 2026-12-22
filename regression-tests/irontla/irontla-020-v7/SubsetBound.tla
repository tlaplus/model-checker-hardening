---- MODULE SubsetBound ----
EXTENDS Integers
VARIABLE x
Init == x = TRUE
Next == \E s \in SUBSET (IF x THEN 1..20 ELSE {}), q \in {1} : s = {} /\ x' = FALSE
Inv == x
====
