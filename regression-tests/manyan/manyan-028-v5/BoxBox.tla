---- MODULE BoxBox ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' = <<1, 2>>[x + 1]
Spec == Init /\ [][Next]_x
Prop == <>[](x < 1) /\ [][](x < 1)
====
