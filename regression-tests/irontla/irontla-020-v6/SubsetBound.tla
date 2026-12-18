---- MODULE SubsetBound ----
EXTENDS Integers
VARIABLE x
Init == x = TRUE
Next == x' = FALSE /\ \E s \in SUBSET (IF x THEN 1..27 ELSE {}) : s = {}
Inv == x
====
