---- MODULE TupleLength ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = {1}
Next == x' = {1, 2}
Spec == Init /\ [][Next]_x
Inv == TRUE
====
