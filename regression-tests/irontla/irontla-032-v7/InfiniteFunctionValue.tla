---- MODULE InfiniteFunctionValue ----
EXTENDS Integers
VARIABLE x
F[y \in Nat] == y
G(f) == f[3]
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == G(F) = 3
====
