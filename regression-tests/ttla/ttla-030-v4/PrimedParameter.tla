---- MODULE PrimedParameter ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x < 2 /\ LET I(a) == a IN I(x)' = x + 1
Spec == Init /\ [][Next]_x
====
