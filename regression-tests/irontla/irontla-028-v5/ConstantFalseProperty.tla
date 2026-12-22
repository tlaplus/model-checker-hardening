---- MODULE ConstantFalseProperty ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == L :: ([](x >= 0) /\ FALSE)
====
