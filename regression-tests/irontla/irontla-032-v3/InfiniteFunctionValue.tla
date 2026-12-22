---- MODULE InfiniteFunctionValue ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == <<[y \in Int |-> 1]>>[1][2] = 1
====
