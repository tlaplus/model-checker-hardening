---- MODULE SubsetBound ----
EXTENDS Integers
VARIABLE x
Init == x = TRUE
Next == \E s \in [(IF x THEN 1..27 ELSE {}) -> BOOLEAN] : x' = FALSE
Inv == x
====
