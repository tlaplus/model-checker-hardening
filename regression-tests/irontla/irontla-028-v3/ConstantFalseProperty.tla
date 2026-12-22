---- MODULE ConstantFalseProperty ----
EXTENDS Integers
VARIABLE x
F(v) == FALSE
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == LET z == x IN F(z)
====
