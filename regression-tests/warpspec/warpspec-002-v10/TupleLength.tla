---- MODULE TupleLength ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = <<{TRUE}>>
Next == Len(x) < 3 /\ x' = x \o <<{FALSE}>>
Spec == Init /\ [][Next]_x
Inv == TRUE
====
