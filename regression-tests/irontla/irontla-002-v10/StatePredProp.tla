---- MODULE StatePredProp ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == IF TRUE THEN x = 1 /\ [](x < 9) ELSE TRUE
====
