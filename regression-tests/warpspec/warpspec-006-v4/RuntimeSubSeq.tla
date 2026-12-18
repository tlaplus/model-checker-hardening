---- MODULE RuntimeSubSeq ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = <<1, 2>>
Next == x' = <<1>>
Inv == Len(SubSeq(x, 1, 2)) <= 2
====
