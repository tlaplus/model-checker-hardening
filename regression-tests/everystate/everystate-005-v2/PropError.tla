---- MODULE PropError ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x \in {0, 1}
Next == (x < 2 /\ x' = x + 1) \/ UNCHANGED x
Spec == Init /\ [][Next]_x
Prop == <>(CASE x > 5 -> TRUE)
Inv == TRUE
====
