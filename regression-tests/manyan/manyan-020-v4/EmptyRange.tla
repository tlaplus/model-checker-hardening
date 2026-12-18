---- MODULE EmptyRange ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x' \in [Seq({1}) -> {}] \union {1}
Spec == Init /\ [][Next]_x
====
