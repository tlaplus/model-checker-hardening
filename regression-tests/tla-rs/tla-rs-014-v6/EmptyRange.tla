---- MODULE EmptyRange ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x' = Cardinality([STRING -> {}])
Spec == Init /\ [][Next]_x
====
