---- MODULE ConstantTail ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = Tail(<<>>)
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == Tail(<<>>) = <<>>
====
