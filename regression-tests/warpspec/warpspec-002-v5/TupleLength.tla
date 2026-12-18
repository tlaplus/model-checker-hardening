---- MODULE TupleLength ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = <<1, 2>>
Next == x' = Append(x, 3)
Spec == Init /\ [][Next]_x
Inv == Len(x) <= 3
====
