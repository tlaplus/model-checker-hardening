---- MODULE SubsetBound ----
EXTENDS Integers
VARIABLE x
Init == x = TRUE
Next == \E s \in SUBSET (IF x THEN 1..20 ELSE {}) : s = {} /\ x' = FALSE
Inv == x
====
