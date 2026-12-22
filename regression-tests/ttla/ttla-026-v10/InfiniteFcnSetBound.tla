---- MODULE InfiniteFcnSetBound ----
EXTENDS Integers
VARIABLE x
Init == x = 0 /\ \E b \in [Int -> {1}] : TRUE
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
====
