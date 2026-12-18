---- MODULE NextLazy ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x' = [r \in {1} |-> CASE x = 7 -> 1]
Spec == Init /\ [][Next]_x
====
