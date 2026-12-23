---- MODULE PrimedParameter ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
I(a, b) == b
Init == x = 0
Next == I(1, x)' = x
Spec == Init /\ [][Next]_x
====
