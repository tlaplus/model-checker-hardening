---- MODULE ActionPropertyFirst ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == <<1>>[x + 1] = 1
Prop == [][x' = x]_x
====
