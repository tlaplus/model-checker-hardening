---- MODULE FuzzInput ----
EXTENDS Naturals
F == INSTANCE Functions
VARIABLE x
Init == x = 0
Next == x' = (IF F!IsInjective([b \in {TRUE, FALSE} |-> FALSE]) THEN <<1>> ELSE <<2>>)[1]
Spec == Init /\ [][Next]_x
====
