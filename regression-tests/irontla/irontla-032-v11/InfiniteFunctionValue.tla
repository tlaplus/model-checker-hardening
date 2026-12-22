---- MODULE InfiniteFunctionValue ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == 4 \in {n \in Nat : n > 3}
====
