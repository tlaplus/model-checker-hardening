---- MODULE RuntimeSubSeq ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = <<1>>
Next == UNCHANGED x
Inv == SubSeq(x, 0, 1) = <<>>
====
