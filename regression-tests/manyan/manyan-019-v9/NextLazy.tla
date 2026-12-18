---- MODULE NextLazy ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = [r \in {1} |-> Tail(<<>>)]
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
====
