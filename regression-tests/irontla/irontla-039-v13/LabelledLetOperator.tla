---- MODULE LabelledLetOperator ----
EXTENDS Integers
VARIABLE x
P(a) == a < 5
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == L :: P(x)
====
