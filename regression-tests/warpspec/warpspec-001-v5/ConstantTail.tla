---- MODULE ConstantTail ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == SubSeq(<<1, 2>>, 0, 1) = <<>>
====
