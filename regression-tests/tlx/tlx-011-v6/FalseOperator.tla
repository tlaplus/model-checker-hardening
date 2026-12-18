---- MODULE FalseOperator ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Never(v) == FALSE
Prop == \A q \in {IF FALSE THEN x ELSE 1} \ {1} : FALSE
====
