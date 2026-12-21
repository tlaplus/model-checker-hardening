---- MODULE Incomparable ----
EXTENDS Integers, FiniteSets
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == Cardinality({1, "a"}) = 2
====
