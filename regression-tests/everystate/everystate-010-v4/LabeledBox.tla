---- MODULE LabeledBox ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 3 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == IF x = 1 THEN <<1>>[2] = 1 ELSE TRUE
Prop == L :: [](x = 0)
====
