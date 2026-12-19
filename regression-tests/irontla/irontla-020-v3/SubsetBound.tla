---- MODULE SubsetBound ----
EXTENDS Integers
VARIABLE x
Init == x = TRUE
Next == \E s \in SUBSET (IF x THEN 1..19 ELSE {}) : s = {} /\ x' = FALSE
Inv == x
====
