---- MODULE ExceptOnConstructor ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == [[i \in {"a", "b"} |-> 0] EXCEPT !["a"] = 1]["a"] = 1
====
