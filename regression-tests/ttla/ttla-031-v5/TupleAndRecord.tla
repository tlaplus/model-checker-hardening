---- MODULE TupleAndRecord ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x < 2 /\ <<1>> # [a |-> 1] /\ x' = x + 1
Spec == Init /\ [][Next]_x
====
