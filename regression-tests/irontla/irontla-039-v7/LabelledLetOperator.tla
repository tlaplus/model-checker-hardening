---- MODULE LabelledLetOperator ----
EXTENDS Integers
VARIABLE x
Init == x \in (LET F(a) == {0} IN L :: F(1))
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
====
