---- MODULE InitError ----
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Inv == [a \in {1} |-> 0][2] = 0
====
