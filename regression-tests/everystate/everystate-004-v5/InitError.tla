---- MODULE InitError ----
VARIABLE x
Init == x = 0
Next == x' = [a \in {1} |-> 0][2]
====
