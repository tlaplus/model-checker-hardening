---- MODULE InitError ----
VARIABLE x
Init == x = CHOOSE a \in {1} : FALSE
Next == UNCHANGED x
====
