---- MODULE FilterEmptyFunctionSet ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == {f \in [Int -> {}] : f[1] = 1} = {}
====
