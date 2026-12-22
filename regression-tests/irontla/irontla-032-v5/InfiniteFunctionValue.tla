---- MODULE InfiniteFunctionValue ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == \E s \in {{n \in Nat : n > 3}} : 4 \in s
====
