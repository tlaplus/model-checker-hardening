---- MODULE TupleLength ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = <<1, 2>>
Next == x' = <<1, 2, 3>>
Spec == Init /\ [][Next]_x
Inv == x \in Seq(Nat)
====
