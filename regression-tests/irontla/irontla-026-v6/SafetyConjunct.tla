---- MODULE SafetyConjunct ----
EXTENDS Integers
VARIABLE x
Q == [](x < 1)
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == Q /\ TRUE
====
