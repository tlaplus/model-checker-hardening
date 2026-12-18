---- MODULE ConstantTail ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == Len(SubSeq(<<1>>, 1, 3)) = 1
====
