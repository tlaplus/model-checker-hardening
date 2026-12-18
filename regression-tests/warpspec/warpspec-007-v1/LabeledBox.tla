---- MODULE LabeledBox ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' = CASE x = 1 -> 1
Spec == Init /\ [][Next]_x
Prop == L :: [](x = 1)
Inv == TRUE
====
