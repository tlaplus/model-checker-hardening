---- MODULE InitError ----
VARIABLE x
Init == x = 0
Next == x' = CHOOSE a \in {1} : FALSE
====
