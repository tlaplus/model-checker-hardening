---- MODULE PrimedDefinition ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x < 2 /\ (LET y == x IN y)' \in {x + 1}
Spec == Init /\ [][Next]_x
====
