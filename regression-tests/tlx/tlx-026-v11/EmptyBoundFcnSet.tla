---- MODULE EmptyBoundFcnSet ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ ((\E a \in {}, b \in [Int -> {1}] : x' = 5) \/ x' = x + 1)
Spec == Init /\ [][Next]_x
====
