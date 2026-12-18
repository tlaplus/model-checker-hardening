---- MODULE NextLazy ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x' = [r \in {1} |-> CHOOSE v \in {1} : FALSE]
Spec == Init /\ [][Next]_x
====
