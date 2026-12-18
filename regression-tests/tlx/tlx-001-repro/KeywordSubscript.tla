---- MODULE KeywordSubscript ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x /\ WF_FALSE(x' = x)
Prop == [][x' = x + 1]_TRUE
====
