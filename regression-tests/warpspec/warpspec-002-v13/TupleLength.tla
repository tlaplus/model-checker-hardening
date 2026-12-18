---- MODULE TupleLength ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = <<{TRUE}>>
Next == x' = <<{TRUE}, {FALSE}>>
Spec == Init /\ [][Next]_x
Inv == TRUE
====
