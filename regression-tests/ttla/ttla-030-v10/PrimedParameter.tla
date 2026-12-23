---- MODULE PrimedParameter ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
I(a) == a
Init == x = 0
Next == x < 2 /\ x' = x + 1 /\ I(x)' = x + 1
Spec == Init /\ [][Next]_x
====
