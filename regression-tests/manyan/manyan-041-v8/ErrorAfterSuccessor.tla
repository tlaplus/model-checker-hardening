---- MODULE ErrorAfterSuccessor ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x' \in {1, 2 ^ (x - 1)}
Spec == Init /\ [][Next]_x
Prop == <>(x = 1)
====
