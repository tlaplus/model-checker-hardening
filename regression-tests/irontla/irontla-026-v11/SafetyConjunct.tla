---- MODULE SafetyConjunct ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == [](x < 9) /\ [][x' = x + 2]_x
====
