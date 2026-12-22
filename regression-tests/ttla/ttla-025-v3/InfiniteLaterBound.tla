---- MODULE InfiniteLaterBound ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == { a + b : a \in {}, b \in Int } = {}
====
