---- MODULE PrimedParameter ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
I(a) == a + 0
Init == x = 0
Next == x < 2 /\ I(x)' = x + 1
Spec == Init /\ [][Next]_x
====
