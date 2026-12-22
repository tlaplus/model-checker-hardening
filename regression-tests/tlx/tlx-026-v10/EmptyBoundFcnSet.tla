---- MODULE EmptyBoundFcnSet ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ (\A a \in {}, b \in [Int -> {1}] : TRUE) /\ x' = x + 1
Spec == Init /\ [][Next]_x
====
