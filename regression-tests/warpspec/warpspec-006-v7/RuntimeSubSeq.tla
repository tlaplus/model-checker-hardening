---- MODULE RuntimeSubSeq ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x \in {<<>>, <<1>>}
Next == UNCHANGED x
Inv == Len(Tail(x)) = 0
====
