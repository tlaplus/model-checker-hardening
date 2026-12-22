---- MODULE LabelledLetOperator ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = (LET F(a) == x + a IN L :: F(1))
Spec == Init /\ [][Next]_x
====
