---- MODULE InitError ----
VARIABLE x
Init == x = [a \in {1} |-> 0][2]
Next == UNCHANGED x
====
