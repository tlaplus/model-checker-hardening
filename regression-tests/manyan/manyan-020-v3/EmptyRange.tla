---- MODULE EmptyRange ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' \in [Int -> {}] \union {1}
Spec == Init /\ [][Next]_x
====
