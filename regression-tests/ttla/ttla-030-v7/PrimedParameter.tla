---- MODULE PrimedParameter ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
I(a) == a
Init == x = 0
Next == UNCHANGED I(x)
Spec == Init /\ [][Next]_x
====
