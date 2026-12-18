---- MODULE TupleLength ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = <<{TRUE}>>
Next == Len(x) < 3 /\ x' = Append(x, {TRUE})
Spec == Init /\ [][Next]_x
Inv == TRUE
====
