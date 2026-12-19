---- MODULE EmptyForall ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == \A q \in <<{1, 2}, [t \in {1} |-> x]>>[1] : FALSE
====
