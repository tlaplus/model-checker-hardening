---- MODULE PrimedParameter ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
I(a) == a
Init == x = 0
Next == x < 2 /\ I(x)' \in {x + 1}
Spec == Init /\ [][Next]_x
====
