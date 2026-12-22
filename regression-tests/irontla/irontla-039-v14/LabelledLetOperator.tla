---- MODULE LabelledLetOperator ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == LET A(n) == x < 2 /\ x' = x + n IN L :: A(1)
Spec == Init /\ [][Next]_x
====
