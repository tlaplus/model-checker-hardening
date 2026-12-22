---- MODULE InfiniteFcnSetBound ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == (CHOOSE b \in [Int -> {1}] : TRUE)[1] = 1
====
