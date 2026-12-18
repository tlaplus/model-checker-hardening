---- MODULE BoxAction ----
EXTENDS Integers
VARIABLE x, y
Init == x = 0 /\ y = 0
Next == x < 2 /\ x' = x + 1 /\ y' = y
Spec == Init /\ [][Next]_<<x, y>>
A == <<>>[1] = 1
Prop == [][A]_FALSE
====
