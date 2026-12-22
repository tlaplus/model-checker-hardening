---- MODULE InfiniteFunctionValue ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == \E f \in {[y \in Int |-> 1]} : x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
====
