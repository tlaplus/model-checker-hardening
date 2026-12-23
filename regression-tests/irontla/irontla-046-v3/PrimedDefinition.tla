---- MODULE PrimedDefinition ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Y == x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == ENABLED (Y' = x)
====
