---- MODULE PropError ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x \in {0, 1}
Next == (x < 2 /\ x' = x + 1) \/ UNCHANGED x
Spec == Init /\ [][Next]_x
Prop == (x = 0) ~> (<<1>>[x + 2] = 1)
Inv == TRUE
====
