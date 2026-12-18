---- MODULE EmptyRange ----
EXTENDS Integers, FiniteSets
VARIABLE x
Init == x = 0
Next == x' = Cardinality([STRING -> {}])
Spec == Init /\ [][Next]_x
====
