---- MODULE ActionPropertyFirst ----
EXTENDS Integers
VARIABLE x
Init == x = 1
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == x < 1
Prop == [][x' = x]_x
====
