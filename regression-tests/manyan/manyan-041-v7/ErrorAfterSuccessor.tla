---- MODULE ErrorAfterSuccessor ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x' = 1 \/ x' = Head(<<>>)
Spec == Init /\ [][Next]_x
Prop == <>(x = 1)
====
