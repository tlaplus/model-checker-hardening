---- MODULE TupleLength ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = <<1>>
Next == Len(x) < 3 /\ x' = x \o <<2>>
Spec == Init /\ [][Next]_x
Inv == TRUE
====
