---- MODULE TupleLength ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = <<1>>
Next == x' = <<>>
Spec == Init /\ [][Next]_x
Inv == TRUE
====
