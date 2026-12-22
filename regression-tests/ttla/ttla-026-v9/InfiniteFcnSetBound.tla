---- MODULE InfiniteFcnSetBound ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ \E b \in [Int -> {1}] : x' = x + 1
Spec == Init /\ [][Next]_x
====
