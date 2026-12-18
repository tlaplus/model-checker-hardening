---- MODULE TupleLength ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = <<>>
Next == x' = <<1>>
Spec == Init /\ [][Next]_x
Inv == TRUE
====
