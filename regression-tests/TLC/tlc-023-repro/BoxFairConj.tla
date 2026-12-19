---- MODULE BoxFairConj ----
EXTENDS Integers
VARIABLE x
Next == x' = 1 - x
Spec == x = 0 /\ [][Next]_x /\ WF_x(Next)
Prop == [](WF_x(Next) /\ WF_x(Next))
====
