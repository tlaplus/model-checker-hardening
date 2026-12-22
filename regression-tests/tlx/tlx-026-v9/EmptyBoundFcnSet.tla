---- MODULE EmptyBoundFcnSet ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == { a : a \in {}, b \in [Int -> {1}] } = {}
====
