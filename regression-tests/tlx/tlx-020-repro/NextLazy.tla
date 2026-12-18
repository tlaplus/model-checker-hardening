---- MODULE NextLazy ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x' = [r \in {1} |-> Head(<<>>)]
Spec == Init /\ [][Next]_x
====
