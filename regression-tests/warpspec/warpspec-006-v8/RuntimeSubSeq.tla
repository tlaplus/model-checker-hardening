---- MODULE RuntimeSubSeq ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = <<1>>
Next == x' = <<>>
Inv == Len(Tail(x)) = 0
====
