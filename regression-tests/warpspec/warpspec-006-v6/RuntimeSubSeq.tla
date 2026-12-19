---- MODULE RuntimeSubSeq ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = <<1>>
Next == x' = SubSeq(x, 1, 2)
Inv == TRUE
====
