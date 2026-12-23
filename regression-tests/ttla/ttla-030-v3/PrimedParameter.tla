---- MODULE PrimedParameter ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
I(a) == a
J(b) == I(b)
Init == x = 0
Next == x < 2 /\ J(x)' = x + 1
Spec == Init /\ [][Next]_x
====
