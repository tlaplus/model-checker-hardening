---- MODULE InfiniteLaterBound ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == \A a \in {}, b \in {q \in Int : q > 0} : TRUE
====
