---- MODULE LabelledLetOperator ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == LET F(a) == a < 5 IN L :: (F(x) /\ TRUE)
====
