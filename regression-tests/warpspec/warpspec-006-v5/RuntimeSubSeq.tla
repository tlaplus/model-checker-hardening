---- MODULE RuntimeSubSeq ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = <<1>>
Next == UNCHANGED x
Inv == Len(SubSeq(x, 2, 1)) = 0
====
