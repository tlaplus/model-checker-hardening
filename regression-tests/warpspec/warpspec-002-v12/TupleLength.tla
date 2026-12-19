---- MODULE TupleLength ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = <<{TRUE}>>
Next == Len(x) < 3 /\ x' = x \o <<{TRUE}, {FALSE}>>
Spec == Init /\ [][Next]_x
Inv == Len(x) < 3
====
