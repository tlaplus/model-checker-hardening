---- MODULE ExceptOutside ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == [[s \in {"a"} |-> 1] EXCEPT !["b"] = 2] = [s \in {"a"} |-> 1]
====
