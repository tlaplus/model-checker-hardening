---- MODULE ConstantTail ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x \in {<<>>, <<1>>}
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == Len(SubSeq(x, 1, 2)) <= 1
====
