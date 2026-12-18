---- MODULE NextLazy ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = [r \in {1} |-> Tail(<<>>)]
Next == x' = [r \in {1} |-> Head(<<>>)]
Spec == Init /\ [][Next]_x
====
