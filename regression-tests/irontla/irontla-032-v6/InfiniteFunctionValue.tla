---- MODULE InfiniteFunctionValue ----
EXTENDS Integers
VARIABLE x
F == [y \in Nat |-> y]
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == F[3] = 3
====
