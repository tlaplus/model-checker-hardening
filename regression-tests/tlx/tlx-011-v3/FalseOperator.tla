---- MODULE FalseOperator ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Never(v) == FALSE
Prop == LET N(v) == FALSE IN N(x)
====
