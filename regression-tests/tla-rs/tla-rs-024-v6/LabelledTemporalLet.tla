---- MODULE LabelledTemporalLet ----
EXTENDS Integers
VARIABLE x
F(a) == <>(x = a)
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == L :: F(9)
====
