---- MODULE InvErrorLiveness ----
EXTENDS Integers
VARIABLE x
Init == x = TRUE
Next == x' = FALSE
Spec == Init /\ [][Next]_x
Inv == (CHOOSE b \in {1, 2} : x) = 1
Prop == x ~> FALSE
====
