---- MODULE InfiniteFunctionValue ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == \A f \in {[y \in Int |-> y]} : f[3] = 3
====
